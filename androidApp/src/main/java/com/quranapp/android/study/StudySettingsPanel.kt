package com.quranapp.android.study

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun StudySettingsPanel(onDone: () -> Unit, modifier: Modifier = Modifier) {
    SecureWindowEffect()
    val context = LocalContext.current
    val preferences = remember(context) { StudySettingsStore(context) }
    val secrets = remember(context) { StudySecretStore(context) }
    var provider by rememberSaveable { mutableStateOf(preferences.provider) }
    var model by rememberSaveable { mutableStateOf(preferences.model) }
    var endpoint by rememberSaveable { mutableStateOf(preferences.endpoint) }
    var apiKey by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var hasKey by remember(provider) { mutableStateOf(secrets.has(provider)) }
    val modelIssue = modelError(provider, model)
    val endpointIssue = if (provider.usesEndpoint) endpointError(endpoint, provider) else null
    val keyIssue = keyError(apiKey)
    val configuredEndpoint = !provider.usesEndpoint || endpoint.isNotBlank() && endpointIssue == null
    val canUseStoredKey = hasKey && (!provider.usesEndpoint || provider == preferences.provider && endpoint.trim() == preferences.endpoint)
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("AI settings", style = typography.headlineSmall)
        Text("Your provider receives the question and verse excerpts when you ask for an AI explanation.")
        ProviderPicker(provider) {
            provider = it
            model = if (it == preferences.provider) preferences.model else it.defaultModel
            endpoint = if (it == preferences.provider) preferences.endpoint else ""
            apiKey = ""
            status = ""
        }
        if (provider == StudyProvider.NANO) Text("Requires a compatible device with Gemini Nano ready. Questions and source excerpts are processed on the device.")
        if (provider == StudyProvider.ZIKRIFY) ZikrifyModelCard(ZikrifyModel.ZIKRIFY)
        if (provider == StudyProvider.LFM3) GgufModelCard(GgufModel.LFM3)
        if (provider == StudyProvider.OCC_RAG) GgufModelCard(GgufModel.OCC_RAG)
        if (provider == StudyProvider.FRECHAT) Text("Experimental guest providers receive your question and source excerpts. They may fail or rate-limit requests.")
        if (provider.usesEndpoint) OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Endpoint URL") }, singleLine = true)
        if (provider.needsKey) {
            OutlinedTextField(apiKey, { apiKey = it }, label = { Text(if (canUseStoredKey) "Replace saved key (optional)" else "API key") },
                singleLine = true, visualTransformation = PasswordVisualTransformation())
            if (hasKey) TextButton(onClick = { secrets.delete(provider); hasKey = false }) { Text("Remove saved key") }
        }
        if (provider.allowModelPicker) androidx.compose.runtime.key(provider, endpoint, apiKey) {
            ModelPicker(configuredEndpoint && (provider == StudyProvider.PUTER || !provider.needsKey || keySaveable(apiKey) || apiKey.isBlank() && canUseStoredKey), {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    StudySources(null).listModels(provider, endpoint, apiKey.ifBlank { secrets.read(provider).orEmpty() })
                }
            }) { model = it }
        }
        if (provider.allowModelPicker) OutlinedTextField(model, { model = it }, label = { Text("Model ID") }, singleLine = true)
        listOfNotNull(modelIssue, endpointIssue, keyIssue).forEach { Text(it, color = colorScheme.error) }
        if (status.isNotBlank()) Text(status, color = colorScheme.error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = configuredEndpoint && modelIssue == null && (model.isNotBlank() || provider.defaultModel.isNotBlank()) && (apiKey.isBlank() || keySaveable(apiKey)),
                onClick = {
                    if (apiKey.isNotBlank() && !secrets.save(provider, apiKey)) {
                        status = "Could not save the API key on this device."
                    } else {
                        if (provider.usesEndpoint && apiKey.isBlank() && !canUseStoredKey) secrets.delete(provider)
                        preferences.provider = provider
                        preferences.model = model.ifBlank { provider.defaultModel }
                        preferences.endpoint = endpoint
                        apiKey = ""
                        onDone()
                    }
                }) { Text("Save") }
            TextButton(onClick = onDone) { Text("Cancel") }
        }
    }
}

@Composable
internal fun ProviderPicker(selected: StudyProvider, select: (StudyProvider) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Box {
        androidx.compose.material3.OutlinedButton(
            onClick = { focus.clearFocus(); expanded = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(selected.label, modifier = Modifier.weight(1f))
            Text("▾")
        }
        DropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            StudyProvider.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label, color = if (option == selected) colorScheme.primary else colorScheme.onSurface) },
                    onClick = { expanded = false; select(option) },
                    trailingIcon = if (option == selected) { { Text("✓") } } else null,
                    modifier = Modifier.semantics { this.selected = option == selected },
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = typography.titleMedium, color = colorScheme.primary, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", style = typography.bodyMedium, color = colorScheme.onSurfaceVariant)
        Text(text, style = typography.bodyMedium, color = colorScheme.onSurfaceVariant)
    }
}

/** Marks the host window FLAG_SECURE while the key form is on screen. */
@Composable
private fun SecureWindowEffect() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        val wasSecure = window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_SECURE) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { if (!wasSecure) window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
internal fun ModelPicker(enabled: Boolean, load: suspend () -> List<String>, select: (String) -> Unit) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    var models by remember { mutableStateOf(emptyList<String>()) }
    var loading by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    if (loading) LaunchedEffect(Unit) {
        error = null
        try {
            models = load()
            if (models.isEmpty()) {
                expanded = false
                error = "No models available. Enter an ID below."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            expanded = false
            error = (e as? StudyException)?.message ?: "Could not load models. Retry or enter an ID below."
        } finally {
            loading = false
        }
    }
    fun open(refresh: Boolean = false) {
        focus.clearFocus()
        expanded = true
        if (refresh || models.isEmpty()) loading = true
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            TextButton(enabled = enabled, onClick = { open() }) { Text("Choose model ▾") }
            DropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 320.dp)) {
                if (loading) {
                    DropdownMenuItem(text = { Text("Loading models…") }, enabled = false, onClick = {})
                } else models.forEach { id ->
                    DropdownMenuItem(text = { Text(id) }, onClick = { select(id); expanded = false })
                }
            }
        }
        if (models.isNotEmpty()) TextButton(enabled = enabled && !loading, onClick = { open(refresh = true) }) { Text("Refresh") }
    }
    error?.let { Text(it, color = colorScheme.error) }
}


@Composable
private fun ZikrifyModelCard(model: ZikrifyModel) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var downloaded by remember(model) { mutableStateOf(ZikrifyRuntime.isDownloaded(model)) }
    var progress by remember(model) { mutableStateOf<Float?>(null) }
    var error by remember(model) { mutableStateOf<String?>(null) }
    var job by remember(model) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val unsupported = remember(model) { ZikrifyRuntime.unsupportedReason(model) }
    Text(
        "Runs entirely on this phone with ${model.runtime}. No key, no account and no internet after the one-time ${model.sizeLabel} download from Hugging Face.",
        style = typography.bodyMedium, color = colorScheme.onSurfaceVariant,
    )
    if (unsupported != null) { Text(unsupported, color = colorScheme.error); return }
    remember(model) { ZikrifyRuntime.lowMemoryWarning(model) }?.let { Text(it, color = colorScheme.error) }
    val p = progress
    when {
        p != null -> {
            androidx.compose.material3.LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Downloading… ${(p * 100).toInt()}%", Modifier.weight(1f))
                TextButton(onClick = { job?.cancel(); progress = null }) { Text("Pause") }
            }
        }
        downloaded -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Model ready on this phone.", Modifier.weight(1f))
            TextButton(onClick = { ZikrifyRuntime.delete(model); downloaded = false }) { Text("Delete model", color = colorScheme.error) }
        }
        else -> Button(onClick = {
            error = null
            progress = 0f
            job = scope.launch {
                try {
                    ZikrifyRuntime.download(model) { progress = it }
                    downloaded = true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = (e as? StudyException)?.message ?: "Download failed. Tap Download to resume."
                } finally {
                    progress = null
                }
            }
        }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Download (${model.sizeLabel})") }
    }
    error?.let { Text(it, color = colorScheme.error) }
}

@Composable
private fun GgufModelCard(model: GgufModel) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var downloaded by remember(model) { mutableStateOf(LocalLlm.isDownloaded(model)) }
    var progress by remember(model) { mutableStateOf<Float?>(null) }
    var error by remember(model) { mutableStateOf<String?>(null) }
    var job by remember(model) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val unsupported = remember(model) { LocalLlm.unsupportedReason(model) }
    Text(
        "Runs entirely on this phone with ${model.runtime}. No key, no account and no internet after the one-time ${model.sizeLabel} download from Hugging Face.",
        style = typography.bodyMedium, color = colorScheme.onSurfaceVariant,
    )
    if (unsupported != null) { Text(unsupported, color = colorScheme.error); return }
    remember(model) { LocalLlm.lowMemoryWarning(model) }?.let { Text(it, color = colorScheme.error) }
    val p = progress
    when {
        p != null -> {
            androidx.compose.material3.LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Downloading… ${(p * 100).toInt()}%", Modifier.weight(1f))
                TextButton(onClick = { job?.cancel(); progress = null }) { Text("Pause") }
            }
        }
        downloaded -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Model ready on this phone.", Modifier.weight(1f))
            TextButton(onClick = { LocalLlm.delete(model); downloaded = false }) { Text("Delete model", color = colorScheme.error) }
        }
        else -> Button(onClick = {
            error = null
            progress = 0f
            job = scope.launch {
                try {
                    LocalLlm.download(model) { progress = it }
                    downloaded = true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = (e as? StudyException)?.message ?: "Download failed. Tap Download to resume."
                } finally {
                    progress = null
                }
            }
        }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Download (${model.sizeLabel})") }
    }
    error?.let { Text(it, color = colorScheme.error) }
}
