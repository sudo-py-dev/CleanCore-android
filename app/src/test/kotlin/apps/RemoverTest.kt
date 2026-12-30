package com.cleancore.app.apps

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper

private const val COMPASS = "com.miui.compass"

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class RemoverTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val packages = shadowOf(app.packageManager)

    private fun CoroutineScope.remove(): Deferred<Removed> {
        packages.installPackage(PackageInfo().apply { packageName = COMPASS })
        return async { Remover(app).remove(COMPASS) }
    }

    private fun androidSays(status: Int) {
        val answer = Intent().putExtra(PackageInstaller.EXTRA_STATUS, status)
        shadowOf(app.packageManager.packageInstaller)
            .getLastUninstalledStatusReceiver(COMPASS)
            .sendIntent(app, 0, answer, null, null)
        ShadowLooper.idleMainLooper()
    }

    /** The question of Android is over, and the app is on top again. */
    private fun comeBack() = Robolectric.buildActivity(Activity::class.java).setup()

    @Test
    fun `when Android refuses, it asks once more as the settings do`() =
        runTest {
            val end = remove()
            runCurrent()
            androidSays(PackageInstaller.STATUS_FAILURE)
            runCurrent()
            val question = shadowOf(app).nextStartedActivity
            assertEquals(Intent.ACTION_DELETE, question.action)
            assertEquals("package:$COMPASS", question.dataString)
            packages.deletePackage(COMPASS)
            comeBack()
            advanceUntilIdle()
            assertEquals(Removed.GONE, end.await())
        }

    @Test
    fun `an app that is still there after both was refused`() =
        runTest {
            val end = remove()
            runCurrent()
            androidSays(PackageInstaller.STATUS_FAILURE_BLOCKED)
            runCurrent()
            comeBack()
            advanceUntilIdle()
            assertEquals(Removed.REFUSED, end.await())
        }

    @Test
    fun `a no is not asked again`() =
        runTest {
            val end = remove()
            runCurrent()
            androidSays(PackageInstaller.STATUS_FAILURE_ABORTED)
            advanceUntilIdle()
            assertEquals(Removed.KEPT, end.await())
            assertNull(shadowOf(app).nextStartedActivity)
        }

    @Test
    fun `an app that went is gone, whatever Android said`() =
        runTest {
            val end = remove()
            runCurrent()
            packages.deletePackage(COMPASS)
            androidSays(PackageInstaller.STATUS_FAILURE_ABORTED)
            advanceUntilIdle()
            assertEquals(Removed.GONE, end.await())
        }
}
