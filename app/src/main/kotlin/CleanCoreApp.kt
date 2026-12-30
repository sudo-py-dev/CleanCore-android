package com.cleancore.app

import android.app.Application
import android.util.Log
import androidx.datastore.preferences.preferencesDataStore
import com.cleancore.app.access.readAccess
import com.cleancore.app.bin.Bin
import com.cleancore.app.bin.BinJob
import com.cleancore.app.bin.BinKeeper
import com.cleancore.app.clean.Cleaner
import com.cleancore.app.clean.Cleanup
import com.cleancore.app.crash.CrashActivity
import com.cleancore.app.rocks.RockPicture
import com.cleancore.app.scan.Prints
import com.cleancore.app.scan.ScanWishes
import com.cleancore.app.scan.Scanner
import com.cleancore.app.settings.SettingsStore
import com.cleancore.app.storage.Phone
import com.cleancore.app.storage.SpaceKeeper
import com.cleancore.app.ui.Thumbs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

private val Application.settingsFile by preferencesDataStore("settings")

/** What lives as long as the app. A scan or a cleaning belongs here, so it goes on when its screen is gone. */
class CleanCoreApp : Application() {
    private val scope = MainScope()
    private val io = Dispatchers.IO
    val settings by lazy { SettingsStore(settingsFile, scope) }
    val phone by lazy { Phone(this) }
    val thumbs by lazy { Thumbs(io) }
    val bin by lazy { Bin(phone::roots, System::currentTimeMillis) }
    val space by lazy { SpaceKeeper(scope, io, ::log) { phone.used(readAccess()) } }
    val binKeeper by lazy { BinKeeper(bin, scope, io, ::log, onChange = { space.refresh() }) }
    val cleanup by lazy { Cleanup(scope, scanner::scan, Cleaner(bin, io), ::log) }

    private val scanner by lazy {
        val prints = Prints(noBackupFilesDir.resolve("prints"))
        Scanner(io, prints, System::currentTimeMillis, phone::installer) {
            val chosen = settings.state.value
            ScanWishes(phone.roots(), phone.installed(), chosen.leaveAlone, chosen.oldMonths)
        }
    }

    override fun onCreate() {
        super.onCreate()
        // The crash screen has a process of its own. There is nothing to do in it
        if (getProcessName() != packageName) return
        CrashActivity.watch(this)
        BinJob.plan(this)
    }

    /** Before the result needs them. They are only pictures, so without them it draws them itself. */
    fun makeRocks() {
        scope.launch(Dispatchers.Default) {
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
