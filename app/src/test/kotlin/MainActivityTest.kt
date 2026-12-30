package com.cleancore.app

import android.app.AppOpsManager
import android.os.Process
import android.os.storage.StorageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Stage
import com.cleancore.app.rocks.ROCK_TAG
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowEnvironment
import org.robolectric.shadows.StorageVolumeBuilder

/** The real app, from its start. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 34])
class MainActivityTest {
    /** Robolectric's phone has no storage of its own. */
    @get:Rule(order = 0)
    val storage =
        object : ExternalResource() {
            override fun before() {
                val app = RuntimeEnvironment.getApplication()
                // Android gives it to each app by itself. Robolectric does not
                shadowOf(app).grantPermissions("${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
                val folder = ShadowEnvironment.addExternalDir("main")
                folder.resolve("Music").mkdirs()
                folder.resolve("Music/old.tmp").run {
                    writeText("junk")
                    setLastModified(1_600_000_000_000)
                }
                val volume = StorageVolumeBuilder("main", folder, "Phone", Process.myUserHandle(), "mounted")
                shadowOf(app.getSystemService(StorageManager::class.java))
                    .addStorageVolume(volume.setIsPrimary(true).build())
            }
        }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int) = compose.activity.getString(id)

    private fun giveAccess(mode: Int) {
        val app = compose.activity.application
        shadowOf(app.getSystemService(AppOpsManager::class.java))
            .setMode("android:manage_external_storage", Process.myUid(), app.packageName, mode)
        compose.activityRule.scenario.recreate()
    }

    @Test
    fun `without access it says why, with one button`() {
        giveAccess(AppOpsManager.MODE_ERRORED)
        compose.onNodeWithText(text(R.string.access_needed)).assertExists()
        compose.onNodeWithText(text(R.string.give_access)).assertIsDisplayed()
    }

    @Test
    fun `a turn of the phone stays on the open screen`() {
        compose.onNodeWithContentDescription(text(R.string.settings)).performClick()
        compose.onNodeWithText(text(R.string.about)).performScrollTo().performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(text(R.string.source_code)).assertExists()
    }

    private fun scan() {
        giveAccess(AppOpsManager.MODE_ALLOWED)
        compose.onNodeWithText(text(R.string.find_junk)).performClick()
        waitForFound { true }
    }

    private fun waitForFound(test: (CleanupState) -> Boolean) =
        compose.waitUntil(20_000) {
            val state = (compose.activity.application as CleanCoreApp).cleanup.state.value
            state.stage is Stage.Found && test(state)
        }

    @Test
    fun `a scan ends with a result, and a rock opens into its files`() {
        scan()
        compose.onNodeWithTag(ROCK_TAG).performClick()
        compose.onNodeWithText(text(R.string.goes_now)).assertExists()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithTag(ROCK_TAG).assertExists()
    }

    @Test
    fun `a type that is empty closes`() {
        scan()
        compose.onNodeWithTag(ROCK_TAG).performClick()
        compose.onNodeWithText(text(R.string.delete_now).substringBefore(" "), substring = true).performClick()
        waitForFound { it.found.isEmpty() }
        compose.onNodeWithText(text(R.string.nothing_found)).assertExists()
    }
}
