package com.cleancore.app.weekly

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.cleancore.app.CleanCoreApp
import com.cleancore.app.access.readAccess
import com.cleancore.app.notes.NoteKind
import com.cleancore.app.notes.junkNote
import com.cleancore.app.notes.show
import com.cleancore.app.scan.ScanResult
import com.cleancore.app.settings.inLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Less than this is not worth a note. */
internal const val WORTH_A_NOTE = 500_000_000L

/** Looks what could go, and says it once. It has no way to delete anything. */
class WeeklyScan(
    private val scan: suspend (isStopped: () -> Boolean) -> ScanResult,
    private val note: (size: Long) -> Unit,
    private val onError: (Throwable) -> Unit = {},
) {
    suspend fun run(isStopped: () -> Boolean) {
        try {
            val result = scan(isStopped)
            val size = result.found.sumOf { it.size }
            if (result.isWhole && size >= WORTH_A_NOTE) note(size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            onError(e) // why: nobody looks, so nobody needs a crash screen. Next week it tries again
        }
    }
}

internal fun CleanCoreApp.noteJunk(size: Long) =
    show(NoteKind.WEEKLY, inLanguage(settings.state.value.language).junkNote(NoteKind.WEEKLY, size))

/** Android starts it once a week, when the phone is charging and nobody uses it. */
class WeeklyJob : JobService() {
    private var work: Job? = null // why: Android can stop it

    @Volatile
    private var isStopped = false // why: the scan asks for it

    override fun onStartJob(job: JobParameters): Boolean {
        val app = application as CleanCoreApp
        if (!app.settings.state.value.weekly || !app.readAccess().files) return false
        isStopped = false
        work = app.background.launch(app.io) { app.weekly.run { isStopped } }
        work?.invokeOnCompletion { jobFinished(job, false) }
        return true
    }

    /** Somebody uses the phone again. It tries again later. */
    override fun onStopJob(job: JobParameters): Boolean {
        isStopped = true
        work?.cancel()
        return true
    }

    companion object {
        private const val ID = 2

        fun plan(
            context: Context,
            isOn: Boolean,
        ) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            if (!isOn) return jobs.cancel(ID)
            if (jobs.getPendingJob(ID) != null) return // planning again would start the week again
            jobs.schedule(
                JobInfo
                    .Builder(ID, ComponentName(context, WeeklyJob::class.java))
                    .setPeriodic(TimeUnit.DAYS.toMillis(7))
                    .setRequiresCharging(true)
                    .setRequiresDeviceIdle(true)
                    .setPersisted(true)
                    .build(),
            )
        }
    }
}
