package com.quranapp.android.study

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

internal object NanoBackend {
    @Volatile private var unavailable = false
    internal fun available(): Boolean = !unavailable && android.os.Build.VERSION.SDK_INT >= 26
    suspend fun complete(system: String, input: String): String {
        if (unavailable || android.os.Build.VERSION.SDK_INT < 26) return ""
        return try {
            generate("$system\n\nINPUT:\n$input")
        } catch (_: LinkageError) {
            unavailable = true
            ""
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            unavailable = true
            ""
        }
    }

    @androidx.annotation.RequiresApi(26)
    private suspend fun generate(prompt: String): String {
        val client = com.google.mlkit.genai.prompt.Generation.getClient()
        try {
            val status = withTimeoutOrNull(1_500) { client.checkStatus() }
            if (status != com.google.mlkit.genai.common.FeatureStatus.AVAILABLE) {
                if (status != null) unavailable = true
                return ""
            }
            return client.generateContent(prompt).candidates.firstOrNull()?.text.orEmpty()
        } finally {
            client.close()
        }
    }
}
