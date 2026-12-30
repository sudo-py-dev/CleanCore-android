package com.cleancore.app.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.RemoteException
import com.cleancore.app.BuildConfig
import com.cleancore.app.bin.Mover
import com.cleancore.app.cache.CacheWay
import com.cleancore.app.scan.FolderSeen
import com.cleancore.app.scan.Place
import rikka.shizuku.Shizuku.UserServiceArgs
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import rikka.shizuku.Shizuku as Api

private const val WAIT_SECONDS = 10L

/** An extra that nobody needs. Without it, or when it stops, every answer here is "no" and the rest works. */
class Shizuku(
    private val context: Context,
) : CacheWay {
    enum class State { MISSING, STOPPED, NOT_ALLOWED, READY }

    @Volatile
    private var helper: IHelper? = null // why: Shizuku gives it and takes it away

    val state: State
        get() =
            when {
                !isInstalled() -> State.MISSING
                !Api.pingBinder() || Api.isPreV11() -> State.STOPPED
                Api.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> State.NOT_ALLOWED
                else -> State.READY
            }

    override val isReady get() = state == State.READY

    /** Opens the question of Shizuku. */
    fun ask() = Api.requestPermission(0)

    override suspend fun clear(
        id: String,
        name: String,
    ): Boolean = ask { it.clearCache(id) } ?: false

    /** All folders in `Android/data` and `Android/obb`. Empty when they cannot be seen. */
    fun hidden(roots: List<String>): List<FolderSeen> =
        roots.flatMap { root ->
            ask { it.hiddenFolders(root) }.orEmpty().mapNotNull { text ->
                folderOf(Place(root, text.substringBefore('\n')), text.substringAfter('\n'))
            }
        }

    fun look(place: Place): FolderSeen? = ask { it.look(place.path) }?.let { folderOf(place, it) }

    /** Moves what Android hides, and leaves the rest to [other]. */
    fun mover(other: Mover = Mover()) =
        object : Mover() {
            override fun move(
                from: File,
                to: File,
            ) {
                if (HIDDEN.none { "/$it/" in from.path || "/$it/" in to.path }) return other.move(from, to)
                if (!isReady) throw IOException("Without Shizuku")
                val refused = ask { it.move(from.path, to.path).orEmpty() }
                if (refused != "") throw IOException("Refused")
            }
        }

    /** Null when Shizuku is not there or ends in the middle. */
    private fun <T> ask(question: (IHelper) -> T): T? =
        try {
            if (isReady) connect()?.let(question) else null
        } catch (_: RemoteException) {
            helper = null
            null
        } catch (_: IllegalStateException) {
            null // it stopped just now
        } catch (_: SecurityException) {
            null
        }

    @Synchronized
    private fun connect(): IHelper? {
        helper?.takeIf { it.asBinder().pingBinder() }?.let { return it }
        val isThere = CountDownLatch(1)
        val args =
            UserServiceArgs(ComponentName(context.packageName, Helper::class.java.name))
                .processNameSuffix("helper")
                .version(BuildConfig.VERSION_CODE)
                .daemon(false)
        Api.bindUserService(
            args,
            object : ServiceConnection {
                override fun onServiceConnected(
                    name: ComponentName?,
                    binder: IBinder?,
                ) {
                    helper = binder?.takeIf { it.pingBinder() }?.let { IHelper.Stub.asInterface(it) }
                    isThere.countDown()
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    helper = null
                }
            },
        )
        isThere.await(WAIT_SECONDS, TimeUnit.SECONDS)
        return helper
    }

    private fun isInstalled() =
        try {
            context.packageManager.getApplicationInfo(APP, 0).packageName == APP
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    companion object {
        const val APP = "moe.shizuku.privileged.api"
        const val PAGE = "https://shizuku.rikka.app"
    }
}

/** "files\nsize\nchanged". Null when it is something else. */
internal fun folderOf(
    place: Place,
    text: String,
): FolderSeen? {
    val numbers = text.split('\n').mapNotNull { it.toLongOrNull() }
    return if (numbers.size == 3) FolderSeen(place, numbers[0].toInt(), numbers[1], numbers[2]) else null
}
