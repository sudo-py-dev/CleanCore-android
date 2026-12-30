package com.cleancore.app

import android.app.Application
import android.media.MediaScannerConnection
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.datastore.preferences.preferencesDataStore
import com.cleancore.app.access.readAccess
import com.cleancore.app.apps.InstalledApps
import com.cleancore.app.apps.Removed
import com.cleancore.app.apps.Remover
import com.cleancore.app.apps.UnusedFinder
import com.cleancore.app.apps.neededApps
import com.cleancore.app.bin.Bin
import com.cleancore.app.bin.BinJob
import com.cleancore.app.bin.BinKeeper
import com.cleancore.app.cache.CacheCleaner
import com.cleancore.app.cache.CacheFinder
import com.cleancore.app.cache.CacheService
import com.cleancore.app.clean.Cleaner
import com.cleancore.app.clean.Cleanup
import com.cleancore.app.clean.PhoneAppWork
import com.cleancore.app.clean.isGone
import com.cleancore.app.clean.seenNow
import com.cleancore.app.crash.CrashActivity
import com.cleancore.app.photos.PhoneEye
import com.cleancore.app.photos.PhotoLook
import com.cleancore.app.rocks.RockPicture
import com.cleancore.app.scan.Age
import com.cleancore.app.scan.Finder
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Prints
import com.cleancore.app.scan.Remembered
import com.cleancore.app.scan.ScanWishes
import com.cleancore.app.scan.Scanner
import com.cleancore.app.scan.isIn
import com.cleancore.app.settings.SettingsStore
import com.cleancore.app.settings.inLanguage
import com.cleancore.app.shizuku.HIDDEN
import com.cleancore.app.shizuku.HiddenFinder
import com.cleancore.app.shizuku.Shizuku
import com.cleancore.app.shrink.Media3Maker
import com.cleancore.app.shrink.Shrinker
import com.cleancore.app.storage.Phone
import com.cleancore.app.storage.SpaceKeeper
import com.cleancore.app.ui.Thumbs
import com.cleancore.app.update.LATEST
import com.cleancore.app.update.RuleBook
import com.cleancore.app.update.UpdateInstaller
import com.cleancore.app.update.Updates
import com.cleancore.app.update.askGitHub
import com.cleancore.app.weekly.WeeklyJob
import com.cleancore.app.weekly.WeeklyScan
import com.cleancore.app.weekly.noteJunk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Application.settingsFile by preferencesDataStore("settings")

/** What lives as long as the app. A scan or a cleaning belongs here, so it goes on when its screen is gone. */
class CleanCoreApp : Application() {
    val background = MainScope()
    val io = Dispatchers.IO
    val settings by lazy { SettingsStore(settingsFile, background) }
    val phone by lazy { Phone(this) }
    val thumbs by lazy { Thumbs(io, apps::icon) }
    val bin by lazy { Bin(phone::roots, System::currentTimeMillis, shizuku.mover()) }
    val space by lazy { SpaceKeeper(background, io, ::log) { phone.used(readAccess()) } }
    val binKeeper by lazy { BinKeeper(bin, background, io, ::log, onChange = { space.refresh() }) }
    val cleanup by lazy {
        val isReady = { group: Group -> group != Group.CACHE || caches.isReady }
        Cleanup(background, scanner::scan, cleaner, isReady, photoLook::look, { binKeeper.refresh() }, ::log)
    }
    val shizuku by lazy { Shizuku(this) }
    val remover by lazy { Remover(this) }
    private val apps by lazy { InstalledApps(this, { readAccess().usage }, System::currentTimeMillis) }
    val caches by lazy { CacheCleaner(listOf(shizuku, CacheService.Way), apps::cacheOf) }
    private val cleaner by lazy {
        Cleaner(bin, io, PhoneAppWork(caches, remover)) { place ->
            if (HIDDEN.any { place.inside.startsWith("$it/") }) shizuku.look(place) else seenNow(place)
        }
    }

    private val photoLook by lazy { PhotoLook(io, Remembered(noBackupFilesDir.resolve("photos"))) { PhoneEye(assets) } }

    val shrinker by lazy {
        Shrinker(background, io, bin, Media3Maker(this), onDone = ::smaller) { log("shrink", it) }
    }
    val weekly by lazy {
        WeeklyScan(
            { isStopped -> scanner.scan(isStopped) {} },
            { inLanguage(settings.state.value.language).noteJunk(it) },
        ) {
            log("weekly", it)
        }
    }

    val updates by lazy {
        Updates(getSharedPreferences("updates", MODE_PRIVATE), BuildConfig.VERSION_NAME, background) {
            withContext(io) { askGitHub(LATEST) }
        }
    }
    val updateInstaller by lazy { UpdateInstaller(this, background) }
    private val ruleBook by lazy {
        val inside = { assets.open("rules.json").use { it.reader().readText() } }
        RuleBook(inside, noBackupFilesDir.resolve("rules.json"), System::currentTimeMillis)
    }

    private val scanner by lazy {
        val prints = Prints(noBackupFilesDir.resolve("prints"))
        Scanner(io, prints, System::currentTimeMillis, phone::installer, ::appFinders) {
            val chosen = settings.state.value
            ScanWishes(phone.roots(), phone.installed(), chosen.leaveAlone, chosen.oldMonths, ruleBook.rules())
        }
    }

    private fun appFinders(
        asked: ScanWishes,
        age: Age,
    ): List<Finder> {
        val all by lazy { apps.all() }
        return listOf(
            CacheFinder { all },
            UnusedFinder({ all }, age, neededApps()),
            HiddenFinder(asked.installed) {
                shizuku.hidden(asked.roots).filterNot { it.place.isIn(asked.leaveAlone) }
            },
        )
    }

    override fun onCreate() {
        super.onCreate()
        // The crash screen has a process of its own. There is nothing to do in it
        if (getProcessName() != packageName) return
        CrashActivity.watch(this)
        BinJob.plan(this)
        WeeklyJob.plan(this, settings.state.value.weekly)
    }

    /** With the same switch as the updates. A scan never waits for it. */
    fun renewRules() {
        if (updates.state.value.isOn) background.launch(io) { ruleBook.renewIfDue() }
    }

    fun setWeekly(isOn: Boolean) {
        settings.setWeekly(isOn)
        WeeklyJob.plan(this, isOn)
    }

    /** The gallery hears about it, and the big one is not offered any more. */
    private fun smaller(
        old: Place,
        new: Place,
    ) {
        MediaScannerConnection.scanFile(this, arrayOf(old.path, new.path), null, null)
        cleanup.leaveOut { it.place == old }
        binKeeper.refresh()
    }

    /** Asked when the person comes back, because they may have removed something in another app. */
    fun forgetGone() {
        background.launch(io) { cleanup.forgetGone(::isGone) }
    }

    /** The app goes, and its data and its place stay. */
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    fun archive(one: Finding) {
        background.launch {
            if (remover.archive(one.place.inside) == Removed.GONE) cleanup.leaveOut { it.id == one.id }
        }
    }

    /** Before the result needs them. They are only pictures, so without them it draws them itself. */
    fun makeRocks() {
        background.launch(Dispatchers.Default) {
            try {
                RockPicture.makeAll()
            } catch (e: OutOfMemoryError) {
                log("rocks", e)
            }
        }
    }

    /** Only the kind of the error. Its text can hold the name of a file. */
    private fun log(
        action: String,
        error: Throwable,
    ) {
        Log.w("CleanCore", "$action: ${error.javaClass.name} at ${error.stackTrace.firstOrNull()}")
    }
}
