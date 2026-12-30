package com.cleancore.app.storage

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The free space, counted again when something changed. Many changes at once are counted once. */
class SpaceKeeper(
    scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onError: (action: String, error: Throwable) -> Unit,
    private val read: () -> Used,
) {
    private val now = MutableStateFlow<Used?>(null)
    val state = now.asStateFlow()
    private val asked = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch {
            asked.consumeEach { count() }
        }
    }

    fun refresh() {
        asked.trySend(Unit)
    }

    private suspend fun count() =
        try {
            now.value = withContext(io) { read() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // why: whatever Android throws, the last true number stays on the screen
            onError("count space", e)
        }
}
