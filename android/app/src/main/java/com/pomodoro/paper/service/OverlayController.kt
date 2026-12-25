package com.pomodoro.paper.service

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.pomodoro.paper.R
import com.pomodoro.paper.domain.formatClock

/** 应用封锁遮罩：TYPE_APPLICATION_OVERLAY 全屏暖黑风格（原生 View 实现）。 */
class OverlayController(
    private val context: Context,
    private val onReturn: () -> Unit,
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var root: FrameLayout? = null
    private var timeView: TextView? = null
    private var leaveView: TextView? = null

    val isShowing: Boolean get() = root != null

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun show(
        taskName: String,
        roundPos: Int,
        roundTotal: Int,
        remainSec: Int,
        leaveCount: Int,
        accentHex: String,
    ) {
        main.post {
            if (root != null) {
                updateInternal(remainSec, leaveCount)
                return@post
            }
            val accent = runCatching { Color.parseColor(accentHex) }.getOrDefault(0xFFE5484D.toInt())
            val density = context.resources.displayMetrics.density
            fun dp(v: Float) = (v * density).toInt()
            fun sp(v: Float) = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, v, context.resources.displayMetrics,
            )

            val container = FrameLayout(context)
            val bg = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF231E18.toInt(), 0xFF14110E.toInt()),
            )
            container.background = bg

            val column = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            container.addView(
                column,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ).apply {
                    topMargin = dp(72f)
                    bottomMargin = dp(40f)
                    leftMargin = dp(28f)
                    rightMargin = dp(28f)
                },
            )

            val lock = ImageView(context).apply {
                setImageResource(R.drawable.ic_lock)
                imageTintList = ColorStateList.valueOf(accent)
                layoutParams = LinearLayout.LayoutParams(dp(34f), dp(34f))
            }
            column.addView(lock)

            column.addView(TextView(context).apply {
                text = "FOCUS LOCK · 已离开专注"
                setTextColor(0x99F3EDE1.toInt())
                textSize = 11f
                letterSpacing = 0.16f
                typeface = Typeface.SANS_SERIF
                gravity = Gravity.CENTER
                setPadding(0, dp(18f), 0, dp(6f))
            })

            column.addView(TextView(context).apply {
                text = "专注中"
                setTextColor(0xFFF3EDE1.toInt())
                textSize = 34f
                letterSpacing = 0.12f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                gravity = Gravity.CENTER
            })

            val timeTv = TextView(context).apply {
                text = formatClock(remainSec)
                setTextColor(0xFFF3EDE1.toInt())
                textSize = 78f
                typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                fontFeatureSettings = "tnum"
                gravity = Gravity.CENTER
                setPadding(0, dp(14f), 0, dp(10f))
            }
            column.addView(timeTv)
            timeView = timeTv

            column.addView(TextView(context).apply {
                text = taskName
                setTextColor(0xFFF3EDE1.toInt())
                textSize = 16f
                typeface = Typeface.SANS_SERIF
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
            })

            column.addView(TextView(context).apply {
                text = "第 $roundPos/$roundTotal 个番茄"
                setTextColor(0x99F3EDE1.toInt())
                textSize = 11f
                letterSpacing = 0.16f
                gravity = Gravity.CENTER
                setPadding(0, dp(10f), 0, dp(18f))
            })

            val leaveTv = TextView(context).apply {
                text = "本次已离开 $leaveCount 次"
                setTextColor(0xCCF3EDE1.toInt())
                textSize = 12f
                letterSpacing = 0.06f
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = dp(999f).toFloat()
                    setColor(0x1FFFFFFF)
                }
                setPadding(dp(16f), dp(8f), dp(16f), dp(8f))
            }
            column.addView(leaveTv)
            leaveView = leaveTv

            val spacer = View(context)
            column.addView(spacer, LinearLayout.LayoutParams(1, 0, 1f))

            val returnBtn = TextView(context).apply {
                text = "返回专注"
                setTextColor(0xFF14110E.toInt())
                textSize = 17f
                letterSpacing = 0.1f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = dp(18f).toFloat()
                    setColor(0xFFF3EDE1.toInt())
                }
                isClickable = true
                isFocusable = true
                setOnClickListener { onReturn() }
            }
            column.addView(
                returnBtn,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56f)),
            )

            column.addView(TextView(context).apply {
                text = "返回后计时继续"
                setTextColor(0x80F3EDE1.toInt())
                textSize = 11f
                letterSpacing = 0.1f
                gravity = Gravity.CENTER
                setPadding(0, dp(14f), 0, 0)
            })

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                android.graphics.PixelFormat.OPAQUE,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    fitInsetsTypes = 0
                }
            }

            try {
                wm.addView(container, params)
                root = container
                android.util.Log.i("OverlayController", "OVERLAY_ADDED ok")
            } catch (e: Exception) {
                root = null
                android.util.Log.w("OverlayController", "OVERLAY_ADD_FAILED", e)
            }
        }
    }

    fun update(remainSec: Int, leaveCount: Int, leaveSec: Int = 0) {
        main.post { updateInternal(remainSec, leaveCount) }
    }

    private fun updateInternal(remainSec: Int, leaveCount: Int) {
        timeView?.text = formatClock(remainSec)
        leaveView?.text = "本次已离开 $leaveCount 次"
    }

    fun hide() {
        main.post {
            val v = root ?: return@post
            root = null
            timeView = null
            leaveView = null
            try {
                wm.removeViewImmediate(v)
            } catch (_: Exception) {
            }
        }
    }
}
