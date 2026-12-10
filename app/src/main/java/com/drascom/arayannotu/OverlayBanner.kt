package com.drascom.arayannotu

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Ekranın üstünde gösterilen, sürüklenebilir not banner'ı. Yalnızca ana thread'den çağrılmalı. */
object OverlayBanner {

    private var view: View? = null
    private var params: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoHide = Runnable { hideNow() }
    private var appContext: Context? = null

    val isShowing: Boolean get() = view != null

    fun canShow(context: Context): Boolean = Settings.canDrawOverlays(context)

    /** @param autoHideMs 0 ise otomatik kapanmaz. */
    fun show(context: Context, note: ContactNote, autoHideMs: Long = 0L) {
        if (!canShow(context)) return
        val ctx = context.applicationContext
        appContext = ctx
        handler.removeCallbacks(autoHide)
        hideNow()

        val wm = ctx.getSystemService(WindowManager::class.java)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            y = dp(ctx, 48)
        }
        val v = buildView(ctx, note, wm, lp)
        try {
            wm.addView(v, lp)
            view = v
            params = lp
        } catch (_: Exception) {
            view = null
        }
        if (autoHideMs > 0) handler.postDelayed(autoHide, autoHideMs)
    }

    fun hide() {
        handler.removeCallbacks(autoHide)
        hideNow()
    }

    private fun hideNow() {
        val v = view ?: return
        val ctx = appContext ?: v.context
        try {
            ctx.getSystemService(WindowManager::class.java).removeView(v)
        } catch (_: Exception) {
        }
        view = null
        params = null
    }

    private fun dp(ctx: Context, value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), ctx.resources.displayMetrics).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun buildView(
        ctx: Context,
        note: ContactNote,
        wm: WindowManager,
        lp: WindowManager.LayoutParams,
    ): View {
        val pad = dp(ctx, 12)
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad / 2, pad)
            background = GradientDrawable().apply {
                cornerRadius = dp(ctx, 16).toFloat()
                setColor(Color.parseColor("#F21E2A3A"))
            }
            elevation = dp(ctx, 8).toFloat()
        }

        // Başlık: kişi adı + kapat. Sürükleme tutamağı.
        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(ctx).apply {
            text = note.name.ifBlank { ctx.getString(R.string.unknown_caller) }
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 1
        }
        header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val close = TextView(ctx).apply {
            text = "✕"
            contentDescription = ctx.getString(R.string.close)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            gravity = Gravity.CENTER
            minWidth = dp(ctx, 48)
            minHeight = dp(ctx, 48)
            setOnClickListener { hide() }
        }
        header.addView(close)
        card.addView(header)

        val body = TextView(ctx).apply {
            text = note.note
            setTextColor(Color.parseColor("#FFE8EEF5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, 0, pad / 2, 0)
        }
        val maxH = (ctx.resources.displayMetrics.heightPixels * 0.35f).toInt()
        val scroll = MaxHeightScrollView(ctx, maxH).apply {
            isVerticalScrollBarEnabled = true
            addView(body)
        }
        card.addView(scroll)

        val root = LinearLayout(ctx).apply {
            setPadding(pad, 0, pad, 0)
            addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        // Dikey sürükleme (başlıktan)
        var startY = 0
        var touchY = 0f
        header.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startY = lp.y
                    touchY = e.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val maxY = ctx.resources.displayMetrics.heightPixels - root.height
                    lp.y = (startY + (e.rawY - touchY).toInt()).coerceIn(0, maxOf(0, maxY))
                    try {
                        wm.updateViewLayout(root, lp)
                    } catch (_: Exception) {
                    }
                    true
                }
                else -> true
            }
        }
        return root
    }

    private class MaxHeightScrollView(ctx: Context, private val maxH: Int) : ScrollView(ctx) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST))
        }
    }
}
