package com.cleancore.app.bin

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.cleancore.app.CleanCoreApp
import java.util.concurrent.TimeUnit

/** Once a day it lets go what waited in the bin for 7 days, also when nobody opens the app. */
class BinJob : JobService() {
    override fun onStartJob(job: JobParameters): Boolean {
        (application as CleanCoreApp).binKeeper.refresh().invokeOnCompletion { jobFinished(job, false) }
        return true
    }

    /** Android needs the phone for something else. What is left goes the next day. */
    override fun onStopJob(job: JobParameters) = false

    companion object {
        private const val ID = 1

        fun plan(context: Context) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            if (jobs.getPendingJob(ID) != null) return // planning again would start the day again
            jobs.schedule(
                JobInfo
                    .Builder(ID, ComponentName(context, BinJob::class.java))
                    .setPeriodic(TimeUnit.DAYS.toMillis(1))
                    .setPersisted(true)
                    .build(),
            )
        }
    }
}
