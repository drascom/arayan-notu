package com.natchatt.callerinfo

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
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Arama ekranının üzerinde gösterilen, sürüklenebilir not banner'ı. Yalnızca ana thread'den çağrılmalı. */
object OverlayBanner {

    // Sistem arama ekranında ad/numara ~%32'de biter, düğmeler ~%58'de başlar; banner araya sığar.
    private const val DEFAULT_TOP = 0.34f
    private const val MAX_HEIGHT = 0.22f
    private const val MAX_HEIGHT_LANDSCAPE = 0.6f

    private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var view: View? = null
    private var params: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoHide = Runnable { hideNow() }
    private var appContext: Context? = null

    val isShowing: Boolean get() = view != null

    fun canShow(context: Context): Boolean = Settings.canDrawOverlays(context)

    /**
     * @param savedTop kullanıcının seçtiği üst kenar oranı (dikey ekran); null ise varsayılan.
     * @param autoHideMs 0 ise otomatik kapanmaz.
     * @param showWhenLocked telefon kilitliyken, kilit ekranını örten arama ekranının üstünde de görünür.
     *   Ekranı açmaz, kilidi kaldırmaz.
     */
    @Suppress("DEPRECATION") // FLAG_SHOW_WHEN_LOCKED: yerine gelen API yalnızca Activity içindir
    fun show(
        context: Context,
        content: BannerContent,
        savedTop: Float?,
        autoHideMs: Long = 0L,
        showWhenLocked: Boolean = false,
    ) {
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
            if (showWhenLocked) flags = flags or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        }
        val v = buildView(ctx, content, wm, lp)
        val dm = ctx.resources.displayMetrics
        v.measure(
            View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.AT_MOST),
        )
        val top = if (isPortrait(ctx)) ((savedTop ?: DEFAULT_TOP) * dm.heightPixels).toInt() else dp(ctx, 8)
        lp.y = top.coerceIn(0, maxOf(0, dm.heightPixels - v.measuredHeight))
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

    private fun isPortrait(ctx: Context): Boolean =
        ctx.resources.displayMetrics.run { heightPixels >= widthPixels }

    private fun dp(ctx: Context, value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), ctx.resources.displayMetrics).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun buildView(
        ctx: Context,
        content: BannerContent,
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
        content.photo?.let { bmp ->
            val size = dp(ctx, 40)
            val img = ImageView(ctx).apply {
                setImageDrawable(RoundedBitmapDrawableFactory.create(ctx.resources, bmp).apply { isCircular = true })
                scaleType = ImageView.ScaleType.CENTER_CROP
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            header.addView(img, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(ctx, 10) })
        }
        val title = TextView(ctx).apply {
            text = content.name.orEmpty()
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

        val body = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, pad / 2, 0)
        }
        content.rows.forEachIndexed { i, (field, value) ->
            val isNote = field == BannerField.NOTE
            val label = TextView(ctx).apply {
                text = ctx.getString(R.string.banner_label, ctx.getString(field.labelRes))
                setTextColor(Color.parseColor("#FF9FB0C3"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(0, if (i == 0) 0 else dp(ctx, 6), 0, 0)
            }
            val valueView = TextView(ctx).apply {
                text = value
                setTextColor(if (isNote) Color.WHITE else Color.parseColor("#FFE8EEF5"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isNote) 18f else 14f)
                if (isNote) setTypeface(typeface, Typeface.BOLD)
            }
            body.addView(label)
            body.addView(valueView)
        }
        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = true
            addView(body)
        }
        card.addView(scroll)

        // Sınır başlık dahil tüm banner içindir; sığmayan içerik kaydırılır.
        val maxH = (ctx.resources.displayMetrics.heightPixels *
            if (isPortrait(ctx)) MAX_HEIGHT else MAX_HEIGHT_LANDSCAPE).toInt()
        val root = MaxHeightLayout(ctx, maxH).apply {
            setPadding(pad, 0, pad, 0)
            addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        // Dikey sürükleme (başlıktan)
        var startY = 0
        var touchY = 0f
        var dragging = false
        val touchSlop = ViewConfiguration.get(ctx).scaledTouchSlop
        header.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startY = lp.y
                    touchY = e.rawY
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!dragging && abs(e.rawY - touchY) < touchSlop) return@setOnTouchListener true
                    dragging = true
                    val maxY = ctx.resources.displayMetrics.heightPixels - root.height
                    lp.y = (startY + (e.rawY - touchY).toInt()).coerceIn(0, maxOf(0, maxY))
                    try {
                        wm.updateViewLayout(root, lp)
                    } catch (_: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // Yalnızca dikey ekrandaki konum hatırlanır
                    if (dragging && isPortrait(ctx)) {
                        val top = lp.y.toFloat() / ctx.resources.displayMetrics.heightPixels
                        saveScope.launch { AppSettings.setBannerTop(ctx, top) }
                    }
                    true
                }
                else -> true
            }
        }
        return root
    }

    private class MaxHeightLayout(ctx: Context, private val maxH: Int) : LinearLayout(ctx) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST))
        }
    }
}
