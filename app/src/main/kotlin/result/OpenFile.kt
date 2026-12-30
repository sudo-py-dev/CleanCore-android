package com.cleancore.app.result

import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.cleancore.app.access.tryToOpen
import java.io.File

/** Shows a file in the app that the person uses for it. False when there is none. */
fun Context.openFile(path: String): Boolean {
    val file = File(path)
    val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
    val link = FileProvider.getUriForFile(this, "$packageName.files", file)
    return tryToOpen(
        Intent(Intent.ACTION_VIEW).setDataAndType(link, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
    )
}
