package com.mbaquero.claudecert.data

import android.content.Context
import com.mbaquero.claudecert.parser.ContentBank
import com.mbaquero.claudecert.parser.ContentBankParser
import com.mbaquero.claudecert.parser.TextNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface ContentState {
    data class Preparing(val message: String, val fraction: Float) : ContentState
    data object Ready : ContentState
    data class Failed(val message: String) : ContentState
}

/**
 * The study material is built into the app (assets/content.json). On first launch, or when an app
 * update ships different content, it is parsed and stored. User history is never touched.
 */
class BundledContentLoader(private val context: Context, private val content: ContentRepository) {
    private val _state = MutableStateFlow<ContentState>(ContentState.Preparing("Preparing the study material…", 0f))
    val state: StateFlow<ContentState> = _state.asStateFlow()
    private val mutex = Mutex()

    suspend fun ensureLoaded() = mutex.withLock {
        withContext(Dispatchers.Default) {
            try {
                val text = context.assets.open(CONTENT_ASSET).use { it.readBytes() }.decodeToString()
                val hash = TextNormalizer.sha256(text)
                val active = content.activeDocument.first()
                if (active?.fileHash != hash) {
                    _state.value = ContentState.Preparing("Organizing topics and questions…", 0.5f)
                    val parsed = ContentBankParser(ContentBank.decode(text)).parse()
                    content.commit(ImportPreview(CONTENT_ASSET, hash, parsed), parsed.questions.map { ReviewedQuestion(it) })
                }
                _state.value = ContentState.Ready
            } catch (e: Exception) {
                _state.value = ContentState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    companion object {
        const val CONTENT_ASSET = "content.json"
    }
}
