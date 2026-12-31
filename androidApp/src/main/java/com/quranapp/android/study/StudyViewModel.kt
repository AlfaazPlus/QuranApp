package com.quranapp.android.study

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One question and its outcome. Exactly one of [explanation]/[error] is set once [loading] is false. */
data class StudyTurn(
    val id: Int,
    val question: String,
    val loading: Boolean = true,
    val translation: StudyEvidence? = null,
    val commentary: StudyEvidence? = null,
    val explanation: StudyExplanation? = null,
    val error: String? = null,
    val guide: StudyGuide = StudyGuide.QUESTION,
)

data class StudyUiState(
    val chapter: Int = 0,
    val verse: Int = 0,
    val phrase: String = "",
    val provider: StudyProvider = StudyProvider.ANTHROPIC,
    val model: String = "",
    val endpoint: String = "",
    val hasKey: Boolean = false,
    val turns: List<StudyTurn> = emptyList(),
    /** Prompts whose answer is already on this phone for this verse. */
    val savedGuides: Set<StudyGuide> = emptySet(),
    val savedAnswers: Int = 0,
) {
    val verseKey: String get() = "$chapter:$verse"
    val asking: Boolean get() = turns.any { it.loading }
    val configured: Boolean
        get() = (!provider.needsKey || hasKey) && model.isNotBlank() &&
            (!provider.usesEndpoint || (endpoint.isNotBlank() && endpointError(endpoint, provider) == null))
}

/** Outcome of saving AI settings. */
sealed interface StudySaveResult {
    data object Saved : StudySaveResult
    data class Failed(val message: String) : StudySaveResult
}

class StudyViewModel internal constructor(
    application: Application,
    private val cache: StudyCache,
    private val engine: StudyEngine = StudyEngine(cache),
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, StudyCache.open(application))

    private val secrets = StudySecretStore(application)
    private val settings = StudySettingsStore(application)

    private val _state = MutableStateFlow(
        StudyUiState(
            provider = settings.provider,
            model = settings.model,
            endpoint = settings.endpoint,
            hasKey = secrets.has(settings.provider),
        ),
    )
    val state: StateFlow<StudyUiState> = _state.asStateFlow()


    private val _lesson = MutableStateFlow(LessonHelpState())
    val lesson: StateFlow<LessonHelpState> = _lesson.asStateFlow()
    private var lessonJob: Job? = null

    private var job: Job? = null
    private var savedJob: Job? = null
    private var nextTurnId = 0

    /** Points the screen at a verse. A different target starts a fresh conversation; the same one keeps it. */
    fun setTarget(chapter: Int, verse: Int, phrase: String) {
        val cleanPhrase = phrase.trim().take(StudyLimits.MAX_PHRASE_CHARS)
        val current = _state.value
        if (current.chapter == chapter && current.verse == verse && current.phrase == cleanPhrase) return
        job?.cancel()
        _state.update { it.copy(chapter = chapter, verse = verse, phrase = cleanPhrase, turns = emptyList()) }
        refreshSaved()
    }

    /** Settings can be changed from another screen that shares the same stores. */
    fun reloadSettings() {
        _state.update { it.copy(provider = settings.provider, model = settings.model, endpoint = settings.endpoint, hasKey = secrets.has(settings.provider)) }
    }

    fun refreshSaved() {
        val now = _state.value
        savedJob?.cancel()
        savedJob = viewModelScope.launch {
            val (guides, total) = withContext(Dispatchers.IO) {
                val prior = now.turns.filter { it.explanation != null }.map { it.question }
                val config = StudyAiConfig(now.provider, now.model, "", now.endpoint)
                (if (now.chapter > 0) engine.savedGuides(now.chapter, now.verse, now.phrase, config, prior) else emptySet()) to cache.answers()
            }
            _state.update { it.copy(savedGuides = guides, savedAnswers = total) }
        }
    }

    fun clearSaved() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { cache.clear() }
            refreshSaved()
        }
    }

    fun askLesson(ask: LessonAsk, fresh: Boolean = false) {
        lessonJob?.cancel()
        _lesson.value = LessonHelpState(ask, loading = true)
        lessonJob = viewModelScope.launch {
            val done = try {
                val config = StudyAiConfig(settings.provider, settings.model, secrets.read(settings.provider).orEmpty(), settings.endpoint)
                LessonHelpState(ask, answer = engine.explainLesson(ask, config, fresh))
            } catch (e: CancellationException) {
                throw e
            } catch (e: StudyException) {
                LessonHelpState(ask, error = e.message)
            } catch (e: Exception) {
                LessonHelpState(ask, error = "Something went wrong while preparing the explanation.")
            }
            _lesson.value = done
        }
    }

    fun ask(rawQuestion: String, guide: StudyGuide = if (rawQuestion.isBlank()) StudyGuide.WALK else StudyGuide.QUESTION, fresh: Boolean = false) {
        val snapshot = _state.value
        if (snapshot.asking || snapshot.chapter == 0) return
        val question = rawQuestion.trim().ifEmpty { guide.title }.take(StudyLimits.MAX_QUESTION_CHARS)
        val key = secrets.read(snapshot.provider)
        if ((snapshot.provider.needsKey && key.isNullOrBlank()) || snapshot.model.isBlank()) {
            _state.update { it.copy(hasKey = !key.isNullOrBlank()) }
            return
        }
        val turn = StudyTurn(id = nextTurnId++, question = question, guide = guide)
        val prior = snapshot.turns.filter { it.explanation != null }.map { it.question }
        _state.update { it.copy(turns = it.turns + turn) }
        job = viewModelScope.launch {
            val outcome = try {
                Result.success(engine.explain(
                    chapter = snapshot.chapter, verse = snapshot.verse, phrase = snapshot.phrase,
                    question = question,
                    config = StudyAiConfig(snapshot.provider, snapshot.model, key.orEmpty(), snapshot.endpoint),
                    priorQuestions = prior, guide = guide, fresh = fresh,
                    onCommentary = { commentary ->
                        _state.update { state ->
                            state.copy(turns = state.turns.map {
                                if (it.id == turn.id) it.copy(commentary = commentary) else it
                            })
                        }
                    },
                    onTranslation = { translation ->
                        _state.update { state ->
                            state.copy(turns = state.turns.map {
                                if (it.id == turn.id) it.copy(translation = translation) else it
                            })
                        }
                    },
                ))
            } catch (e: CancellationException) {
                throw e
            } catch (e: StudyException) {
                Result.failure(e)
            } catch (e: Exception) {
                Result.failure(StudyException("Something went wrong while preparing the explanation."))
            }
            _state.update { state ->
                state.copy(turns = state.turns.map { current ->
                    if (current.id != turn.id) current else current.copy(
                        loading = false, explanation = outcome.getOrNull(), error = outcome.exceptionOrNull()?.message,
                    )
                })
            }
            refreshSaved()
        }
    }

    fun cancel() {
        job?.cancel()
        _state.update { s -> s.copy(turns = s.turns.filterNot { it.loading }) }
    }

    fun clearConversation() {
        job?.cancel()
        _state.update { it.copy(turns = emptyList()) }
        refreshSaved()
    }

    fun removeTurn(id: Int) {
        _state.update { s -> s.copy(turns = s.turns.filterNot { it.id == id && !it.loading }) }
    }

    fun hasKey(provider: StudyProvider): Boolean = secrets.has(provider)
}
