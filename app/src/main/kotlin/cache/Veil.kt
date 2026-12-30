package com.cleancore.app.cache

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.asAndroidBitmap
import com.cleancore.app.R
import com.cleancore.app.rocks.RockPicture
import com.cleancore.app.scan.Kind

/** What the person sees meanwhile. No Compose, because there is no screen of the app around it. */
@SuppressLint("ViewConstructor") // only code makes it
class VeilView(
    context: Context,
    private val onTouch: () -> Unit,
) : LinearLayout(context) {
    private val name = text(R.style.VeilTitle)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(context.getColor(R.color.veil))
        setOnClickListener { onTouch() } // TalkBack presses it like any button
        val rock = ImageView(context).apply { setImageBitmap(RockPicture.of(Kind.CACHE).asAndroidBitmap()) }
        val side = resources.getDimensionPixelSize(R.dimen.veil_rock)
        addView(rock, LayoutParams(side, side))
        addView(name)
        addView(text(R.style.VeilText).apply { setText(R.string.touch_stops) })
    }

    fun show(app: String) {
        name.text = context.getString(R.string.clearing_cache_of, app)
    }

    /** Already the first touch stops it, not only a whole press. */
    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        onTouch()
        return super.onInterceptTouchEvent(event)
    }

    private fun text(style: Int) = TextView(context, null, 0, style).apply { gravity = Gravity.CENTER }
}

/** Lies over Android's settings while they open and close quickly below. Any touch on it stops the work. */
class Veil(
    private val service: AccessibilityService,
) {
    private val windows get() = service.getSystemService(WindowManager::class.java)
    private var view: VeilView? = null // why: it is there only while the work goes on

    @Volatile
    var isTouched = false // why: the finger sets it, and the work reads it
        private set
    val isShown get() = view != null

    fun show(app: String) {
        val shown =
            view ?: VeilView(service) { isTouched = true }.also {
                isTouched = false
                windows.addView(it, place())
                view = it
            }
        shown.show(app)
    }

    fun hide() {
        view?.let(windows::removeView)
        view = null
    }

    private fun place() =
        WindowManager.LayoutParams(
            MATCH_PARENT,
            MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // Without the focus, so the page below stays the one that is open
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE,
        )
}
