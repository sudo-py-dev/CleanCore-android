package com.cleancore.app.bin

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/** What the last press did. */
data class BinNews(
    val restored: Int = 0,
    val deleted: Int = 0,
    val refused: Int = 0,
)

data class BinState(
    /** Null until the bin was read once. */
    val files: List<BinFile>? = null,
    val ticked: Set<String> = emptySet(),
    val isBusy: Boolean = false,
    val hasFailed: Boolean = false,
    val news: BinNews? = null,
) {
    val chosen get() = files.orEmpty().filter { it.path in ticked }
}

/** Knows what is in the bin, and does one thing with it at a time. It belongs to the app, so its work goes to the end. */
class BinKeeper(
    private val bin: Bin,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onError: (action: String, error: Throwable) -> Unit = { _, _ -> },
    /** The free space is another one now. */
    private val onChange: () -> Unit = {},
) {
    private val now = MutableStateFlow(BinState())
    val state = now.asStateFlow()
    private val one = Mutex()

    /** Reads the bin again, and lets go what waited for 7 days. */
    fun refresh() = work("read bin", null) { bin.removeOld().let { null } }

    fun tick(
        path: String,
        isOn: Boolean,
    ) = now.update { it.copy(ticked = if (isOn) it.ticked + path else it.ticked - path, news = null) }

    fun tickAll(isOn: Boolean) =
        now.update { state ->
            state.copy(
                ticked = if (isOn) state.files.orEmpty().mapTo(HashSet()) { it.path } else emptySet(),
                news = null,
            )
        }

    fun restore() {
        val chosen = now.value.chosen
        work("restore", chosen) { files ->
            val (back, stuck) = files.partition { tried { bin.putBack(it) } }
            BinNews(restored = back.size, refused = stuck.size)
        }
    }

    fun delete() = deleteAll(now.value.chosen)

    /** Only what went there in one run. */
    fun deleteBatch(batch: Long) =
        scope.launch {
            val files = withContext(io) { bin.files().filter { it.batch == batch } }
            deleteAll(files)
        }

    private fun deleteAll(chosen: List<BinFile>) =
        work("empty bin", chosen) { files ->
            val (gone, stuck) = files.partition { tried { bin.delete(it) } }
            BinNews(deleted = gone.size, refused = stuck.size)
        }

    fun forgetNews() = now.update { it.copy(news = null) }

    private fun tried(work: () -> Unit) =
        try {
            work()
            true
        } catch (_: IOException) {
            false
        }

    /** [files] is null when there is nothing to do but look. */
    private fun work(
        action: String,
        files: List<BinFile>?,
        change: (List<BinFile>) -> BinNews?,
    ) = scope.launch {
        if (files?.isEmpty() == true) return@launch
        one.withLock {
            if (files != null) now.update { it.copy(isBusy = true, news = null) }
            try {
                val (news, left) =
                    withContext(io) {
                        val news = change(files.orEmpty())
                        bin.tidy()
                        news to bin.files()
                    }
                val there = left.mapTo(HashSet()) { it.path }
                now.update { BinState(left, it.ticked intersect there, news = news ?: it.news) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // why: whatever it is, an empty bin must not be shown for one that was not read
                onError(action, e)
                now.update { it.copy(isBusy = false, hasFailed = true) }
            }
            onChange()
        }
    }
}
