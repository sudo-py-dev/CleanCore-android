package com.cleancore.app.notes

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.cleancore.app.MainActivity

/** At the first scan, when it is clear what the note is for. After a "no" it does not ask here again. */
@Composable
fun AskForNotes(
    activity: MainActivity,
    isScanning: Boolean,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val note = Manifest.permission.POST_NOTIFICATIONS
    var isAsked by rememberSaveable { mutableStateOf(false) } // why: a turn of the phone must not ask twice
    val asking = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(isScanning) {
        if (!isScanning || isAsked || activity.canNote()) return@LaunchedEffect
        isAsked = true
        if (!activity.shouldShowRequestPermissionRationale(note)) asking.launch(note)
    }
}
