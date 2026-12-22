package com.lifesync.ai.ui.assistant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lifesync.ai.data.assistant.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AssistantUiState(
    val loading: Boolean = true,
    val generating: Boolean = false,
    val consent: Boolean = false,
    val shareOutlook: Boolean = false,
    val context: AssistantContext? = null,
    val guidance: String? = null,
    val messages: List<AssistantChatMessage> = emptyList(),
    val error: String? = null
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.applicationContext
    private val builder = AssistantContextBuilder(app)
    private val engine = GeminiCloudEngine()
    private val prefs = app.getSharedPreferences("lifesync_ai_consent", 0)
    private val _ui = MutableStateFlow(AssistantUiState(
        consent = prefs.getBoolean("cloud_enabled", false),
        shareOutlook = prefs.getBoolean("cloud_outlook_opt_in", false)
    ))
    val ui = _ui.asStateFlow()
    private var busy = false

    init { reload() }

    fun reload() = viewModelScope.launch {
        _ui.value = _ui.value.copy(loading = true, error = null)
        try {
            val result = withContext(Dispatchers.IO) {
                val ctx = builder.read(includeOutlook = _ui.value.consent && _ui.value.shareOutlook)
                val history = AssistantConversationStore(app).use { store ->
                    store.messages() to store.guidance(ctx.date.toString())
                }
                Triple(ctx, history.first, history.second)
            }
            _ui.value = _ui.value.copy(loading = false, context = result.first, messages = result.second, guidance = result.third)
            if (_ui.value.consent && result.third == null) generateDaily()
        } catch (t: Exception) { _ui.value = _ui.value.copy(loading = false, error = t.message ?: "Unable to load wellbeing context") }
    }

    fun allowCloud(allow: Boolean) {
        prefs.edit().putBoolean("cloud_enabled", allow).apply()
        if (!allow) prefs.edit().putBoolean("cloud_outlook_opt_in", false).apply()
        _ui.value = _ui.value.copy(
            consent = allow,
            shareOutlook = if (allow) _ui.value.shareOutlook else false,
            error = null
        )
        if (allow && _ui.value.guidance == null) generateDaily()
    }

    /** Separate opt-in: an existing cloud consent does not automatically share ML output. */
    fun setShareOutlook(enable: Boolean) {
        if (!_ui.value.consent) return
        prefs.edit().putBoolean("cloud_outlook_opt_in", enable).apply()
        _ui.value = _ui.value.copy(shareOutlook = enable, error = null)
        reload()
    }

    fun generateDaily(force: Boolean = false) {
        if (!_ui.value.consent || busy) return
        if (!force && _ui.value.guidance != null) return
        viewModelScope.launch {
            busy = true; _ui.value = _ui.value.copy(generating = true, error = null)
            try {
                val ctx = withContext(Dispatchers.IO) {
                    builder.read(includeOutlook = _ui.value.consent && _ui.value.shareOutlook)
                }
                _ui.value = _ui.value.copy(context = ctx)
                val reply = engine.generate(ctx, "Give a concise daily guidance: a short encouraging opening and three actionable tips based ONLY on available data. If no data, explain they are not ready. Do not label items with invented measurements.")
                withContext(Dispatchers.IO) { AssistantConversationStore(app).use { it.saveGuidance(ctx.date.toString(), reply) } }
                _ui.value = _ui.value.copy(guidance = reply)
            } catch (t: Exception) { _ui.value = _ui.value.copy(error = errorText(t)) }
            finally { busy = false; _ui.value = _ui.value.copy(generating = false) }
        }
    }

    fun ask(question: String) {
        val q = question.trim().take(500)
        if (q.isEmpty() || busy || !_ui.value.consent) return
        viewModelScope.launch {
            busy = true
            val prior = _ui.value.messages
            _ui.value = _ui.value.copy(generating = true, error = null,
                messages = prior + AssistantChatMessage("user", q, System.currentTimeMillis()))
            try {
                // Always read newly saved manual questionnaire answers before cloud request.
                val ctx = withContext(Dispatchers.IO) {
                    builder.read(includeOutlook = _ui.value.consent && _ui.value.shareOutlook)
                }
                _ui.value = _ui.value.copy(context = ctx)
                val reply = engine.generate(ctx, q, prior)
                withContext(Dispatchers.IO) {
                    AssistantConversationStore(app).use { it.add("user", q); it.add("assistant", reply) }
                }
                _ui.value = _ui.value.copy(messages = _ui.value.messages + AssistantChatMessage("assistant", reply, System.currentTimeMillis()))
            } catch (t: Exception) {
                _ui.value = _ui.value.copy(error = errorText(t), messages = prior)
            } finally { busy = false; _ui.value = _ui.value.copy(generating = false) }
        }
    }

    fun clearHistory() = viewModelScope.launch {
        withContext(Dispatchers.IO) { AssistantConversationStore(app).use { it.clear() } }
        _ui.value = _ui.value.copy(messages = emptyList(), guidance = null, error = null)
    }

    private fun errorText(t: Throwable): String = when {
        t.message?.contains("FirebaseApp", true) == true -> "Connect the Firebase project (google-services.json) before using the cloud assistant."
        t.message?.contains("403") == true -> "Access denied. Check Firebase App Check registration / debug token."
        else -> "Gemini could not respond: ${t.message ?: "Check internet and Firebase setup"}"
    }
}
