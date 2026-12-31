#include <android/log.h>
#include <jni.h>
#include <atomic>
#include <mutex>
#include <string>
#include <unistd.h>
#include <vector>

#include "chat.h"
#include "common.h"
#include "json-schema-to-grammar.h"
#include "llama.h"
#include "sampling.h"

#define TAG "QuranLocalLlm"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static std::mutex g_lock;
static std::atomic<bool> g_abort{false};
static bool g_backend = false;
static std::string g_path;
static llama_model *g_model = nullptr;
static common_chat_templates_ptr g_templates;
static llama_context *g_ctx = nullptr;
static std::vector<llama_token> g_seen;

static void free_ctx_locked() {
    if (g_ctx) llama_free(g_ctx);
    g_ctx = nullptr;
    g_seen.clear();
}

static void unload_locked() {
    free_ctx_locked();
    g_templates.reset();
    if (g_model) llama_model_free(g_model);
    g_model = nullptr;
    g_path.clear();
}

static std::string jstr(JNIEnv *env, jstring s) {
    if (!s) return {};
    const char *c = env->GetStringUTFChars(s, nullptr);
    std::string out(c);
    env->ReleaseStringUTFChars(s, c);
    return out;
}

static bool valid_utf8_prefix(const std::string &s, size_t &valid) {
    size_t i = 0;
    while (i < s.size()) {
        auto c = (unsigned char) s[i];
        size_t n = c < 0x80 ? 1 : (c >> 5) == 0x6 ? 2 : (c >> 4) == 0xE ? 3 : (c >> 3) == 0x1E ? 4 : 0;
        if (n == 0) return false;
        if (i + n > s.size()) break;
        i += n;
    }
    valid = i;
    return true;
}

extern "C" JNIEXPORT void JNICALL
Java_com_quranapp_android_study_LocalLlm_nativeInit(JNIEnv *env, jobject, jstring libDir) {
    std::lock_guard<std::mutex> guard(g_lock);
    if (g_backend) return;
    ggml_backend_load_all_from_path(jstr(env, libDir).c_str());
    llama_backend_init();
    g_backend = true;
}

extern "C" JNIEXPORT void JNICALL
Java_com_quranapp_android_study_LocalLlm_nativeAbort(JNIEnv *, jobject) { g_abort = true; }

extern "C" JNIEXPORT void JNICALL
Java_com_quranapp_android_study_LocalLlm_nativeUnload(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> guard(g_lock);
    unload_locked();
}

// Returns the completion ("\u0002" first if cut off at maxTokens), or "\u0001" plus a failure message.
extern "C" JNIEXPORT jstring JNICALL
Java_com_quranapp_android_study_LocalLlm_nativeGenerate(
        JNIEnv *env, jobject, jstring jpath, jstring jsystem, jstring juser, jstring jschema,
        jint maxTokens, jint nCtx, jfloat temp) {
    std::lock_guard<std::mutex> guard(g_lock);
    g_abort = false;
    const std::string path = jstr(env, jpath);
    if (g_path != path) {
        unload_locked();
        auto mparams = llama_model_default_params();
        g_model = llama_model_load_from_file(path.c_str(), mparams);
        if (!g_model) return env->NewStringUTF("\u0001The local model file could not be loaded.");
        g_templates = common_chat_templates_init(g_model, "");
        g_path = path;
    }

    common_chat_templates_inputs inputs;
    common_chat_msg sys; sys.role = "system"; sys.content = jstr(env, jsystem);
    common_chat_msg usr; usr.role = "user"; usr.content = jstr(env, juser);
    if (sys.content.empty()) inputs.messages = {usr}; else inputs.messages = {sys, usr};
    inputs.add_generation_prompt = true;
    inputs.use_jinja = true;
    inputs.enable_thinking = false;
    inputs.chat_template_kwargs["enable_thinking"] = "false";

    common_chat_params chat;
    try {
        chat = common_chat_templates_apply(g_templates.get(), inputs);
    } catch (const std::exception &e) {
        LOGE("template: %s", e.what());
        inputs.json_schema.clear();
        try { chat = common_chat_templates_apply(g_templates.get(), inputs); }
        catch (const std::exception &e2) { return env->NewStringUTF("\u0001The local model's chat template failed."); }
    }

    const llama_vocab *vocab = llama_model_get_vocab(g_model);
    auto tokens = common_tokenize(vocab, chat.prompt.str(), false, true);
    const int need = (int) tokens.size() + maxTokens + 64;
    if (need >= nCtx) return env->NewStringUTF("\u0001The sources are too long for the local model.");

    // Reuse the context when the new prompt starts the same way (same sources, next section).
    size_t keep = 0;
    if (g_ctx && (int) llama_n_ctx(g_ctx) >= need) {
        while (keep < g_seen.size() && keep + 1 < tokens.size() && g_seen[keep] == tokens[keep]) keep++;
        if (!llama_memory_seq_rm(llama_get_memory(g_ctx), 0, (llama_pos) keep, -1)) free_ctx_locked();
    } else {
        free_ctx_locked();
    }
    if (!g_ctx) {
        keep = 0;
        const int threads = std::max(2, std::min(6, (int) sysconf(_SC_NPROCESSORS_ONLN) - 1));
        auto cparams = llama_context_default_params();
        cparams.n_ctx = std::min((int) nCtx, (need + 256 + 255) / 256 * 256);
        cparams.n_batch = 512;
        cparams.n_ubatch = 512;
        cparams.n_threads = threads;
        cparams.n_threads_batch = threads;
        cparams.flash_attn_type = LLAMA_FLASH_ATTN_TYPE_ENABLED;
        cparams.type_k = GGML_TYPE_Q8_0;
        cparams.type_v = GGML_TYPE_Q8_0;
        g_ctx = llama_init_from_model(g_model, cparams);
        if (!g_ctx) {
            cparams.flash_attn_type = LLAMA_FLASH_ATTN_TYPE_AUTO;
            cparams.type_k = cparams.type_v = GGML_TYPE_F16;
            g_ctx = llama_init_from_model(g_model, cparams);
        }
        if (!g_ctx) return env->NewStringUTF("\u0001Not enough memory to run the local model.");
    }
    llama_context *ctx = g_ctx;
    g_seen.assign(tokens.begin(), tokens.begin() + keep);

    common_params_sampling sparams;
    sparams.temp = temp;
    sparams.top_k = 40;
    sparams.penalty_repeat = 1.1f;
    sparams.penalty_last_n = 256;
    const std::string schema = jstr(env, jschema);
    if (!schema.empty()) {
        // Built here rather than taken from the chat layer, which returns no grammar for some templates.
        try {
            sparams.grammar = common_grammar(COMMON_GRAMMAR_TYPE_USER, json_schema_to_grammar(common_json::parse(schema)));
        } catch (const std::exception &e) { LOGE("grammar: %s", e.what()); }
    }
    common_sampler *sampler = nullptr;
    try { sampler = common_sampler_init(g_model, sparams); } catch (const std::exception &e) { LOGE("sampler: %s", e.what()); }
    if (!sampler) return env->NewStringUTF("\u0001The local model could not start.");

    std::string out, pending;
    common_batch batch(ctx);
    bool failed = false;
    for (size_t i = keep; i < tokens.size() && !failed; i += 512) {
        batch.clear();
        size_t end = std::min(tokens.size(), i + 512);
        for (size_t j = i; j < end; j++) batch.add(tokens[j], (llama_pos) j, 0, j == tokens.size() - 1);
        if (g_abort || llama_process(ctx, LLAMA_PROCESS_TYPE_DECODE, batch.get()) != 0) failed = true;
        else g_seen.insert(g_seen.end(), tokens.begin() + i, tokens.begin() + end);
    }
    llama_pos pos = (llama_pos) tokens.size();
    bool finished = false;
    for (int n = 0; n < maxTokens && !failed && !g_abort; n++) {
        llama_token id = common_sampler_sample(sampler, ctx, -1);
        common_sampler_accept(sampler, id, true);
        if (llama_vocab_is_eog(vocab, id)) { finished = true; break; }
        pending += common_token_to_piece(ctx, id, true);
        size_t valid = 0;
        if (valid_utf8_prefix(pending, valid) && valid > 0) { out += pending.substr(0, valid); pending.erase(0, valid); }
        batch.clear();
        batch.add(id, pos++, 0, true);
        if (llama_process(ctx, LLAMA_PROCESS_TYPE_DECODE, batch.get()) != 0) failed = true;
        else g_seen.push_back(id);
    }
    common_sampler_free(sampler);
    if (failed) free_ctx_locked();
    if (g_abort) return env->NewStringUTF("\u0001Cancelled.");
    if (failed) return env->NewStringUTF("\u0001The local model failed while generating.");
    if (!finished) out.insert(0, "\u0002");
    return env->NewStringUTF(out.c_str());
}