package com.cleancore.app.clean

import android.content.Context
import com.cleancore.app.apps.hasApp
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.isApp
import java.io.File

/** Of a folder nobody can say it here, because Android hides some of them. */
fun Context.isGone(one: Finding): Boolean =
    if (one.place.isApp) !hasApp(one.place.inside) else !one.isFolder && !File(one.place.path).exists()
