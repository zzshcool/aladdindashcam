package com.aladdin.dashcam.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.aladdin.dashcam.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

/** Shared UI kit and riding UX preferences for consistent styling across activities and sheets. */
object UiKit {
    private const val UX_PREFS = "dashcam_ux_prefs"
    private const val KEY_AUTO_OPEN_COCKPIT = "auto_open_cockpit"
    private const val KEY_LAST_LIVE_MODE = "last_live_mode"
    private const val KEY_MAP_STYLE = "map_style_mode" // 0=dark, 1=day, 2=satellite
    private const val KEY_MAP_HEADING_UP = "map_heading_up"
    private const val KEY_MAP_TRAFFIC = "map_traffic"
    private const val KEY_SPLIT_RATIO = "split_ratio_preset" // 0=16:9, 1=map-focus, 2=video-focus

    fun mapStyleMode(context: Context): Int =
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE).getInt(KEY_MAP_STYLE, 0).coerceIn(0, 2)

    fun setMapStyleMode(context: Context, mode: Int) {
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_MAP_STYLE, mode.coerceIn(0, 2)).apply()
    }

    fun mapHeadingUp(context: Context): Boolean =
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE).getBoolean(KEY_MAP_HEADING_UP, true)

    fun setMapHeadingUp(context: Context, enabled: Boolean) {
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_MAP_HEADING_UP, enabled).apply()
    }

    fun mapTrafficEnabled(context: Context): Boolean =
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE).getBoolean(KEY_MAP_TRAFFIC, true)

    fun setMapTrafficEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_MAP_TRAFFIC, enabled).apply()
    }

    fun splitRatioPreset(context: Context): Int =
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE).getInt(KEY_SPLIT_RATIO, 0).coerceIn(0, 2)

    fun setSplitRatioPreset(context: Context, preset: Int) {
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_SPLIT_RATIO, preset.coerceIn(0, 2)).apply()
    }

    fun autoOpenCockpit(context: Context): Boolean =
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_OPEN_COCKPIT, true)

    fun setAutoOpenCockpit(context: Context, enabled: Boolean) {
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AUTO_OPEN_COCKPIT, enabled).apply()
    }

    fun lastLiveModeId(context: Context): Int {
        val saved = context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_LIVE_MODE, "split")
        return when (saved) {
            "normal" -> R.id.btn_mode_normal
            "map" -> R.id.btn_mode_map
            "ride" -> R.id.btn_mode_ride
            else -> R.id.btn_mode_split
        }
    }

    fun saveLastLiveModeId(context: Context, modeId: Int) {
        val key = when (modeId) {
            R.id.btn_mode_normal -> "normal"
            R.id.btn_mode_map -> "map"
            R.id.btn_mode_ride -> "ride"
            else -> "split"
        }
        context.getSharedPreferences(UX_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LAST_LIVE_MODE, key).apply()
    }

    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    fun topBar(context: Context, title: String, subtitle: String? = null, onBack: () -> Unit): LinearLayout {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(context, 4), 0, dp(context, 8))
        }
        val back = ImageButton(context).apply {
            setImageResource(R.drawable.ic_live_back)
            imageTintList = ContextCompat.getColorStateList(context, R.color.text_primary)
            background = ContextCompat.getDrawable(context, android.R.drawable.list_selector_background)
            contentDescription = title
            setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10))
            setOnClickListener { onBack() }
        }
        bar.addView(back, LinearLayout.LayoutParams(dp(context, 48), dp(context, 48)))
        val titles = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 4), 0, 0, 0)
        }
        titles.addView(TextView(context).apply {
            text = title
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        if (!subtitle.isNullOrBlank()) {
            titles.addView(TextView(context).apply {
                text = subtitle
                textSize = 12f
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
        }
        bar.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return bar
    }

    fun card(context: Context, paddingDp: Int = 16, topMarginDp: Int = 12, highlighted: Boolean = false): Pair<MaterialCardView, LinearLayout> {
        val card = MaterialCardView(context).apply {
            radius = dp(context, 14).toFloat()
            cardElevation = 0f
            strokeWidth = dp(context, 1)
            strokeColor = ContextCompat.getColor(
                context,
                if (highlighted) R.color.card_stroke_focused else R.color.border_subtle
            )
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.surface_dark))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, topMarginDp)
            }
        }
        val inner = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(context, paddingDp)
            setPadding(pad, pad, pad, pad)
        }
        card.addView(inner)
        return card to inner
    }

    fun sectionTitle(context: Context, text: String, topMarginDp: Int = 16): TextView =
        TextView(context).apply {
            this.text = text
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            setPadding(dp(context, 2), dp(context, topMarginDp), 0, dp(context, 4))
        }

    fun bodyText(context: Context, text: String, secondary: Boolean = false, sizeSp: Float = 14f): TextView =
        TextView(context).apply {
            this.text = text
            textSize = sizeSp
            setLineSpacing(dp(context, 2).toFloat(), 1f)
            setTextColor(
                ContextCompat.getColor(
                    context,
                    if (secondary) R.color.text_secondary else R.color.text_primary
                )
            )
        }

    fun pill(context: Context, text: String, bgColorRes: Int, textColorRes: Int): TextView =
        TextView(context).apply {
            this.text = text
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, textColorRes))
            setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4))
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(context, bgColorRes))
                cornerRadius = dp(context, 999).toFloat()
            }
        }

    fun primaryButton(context: Context, label: String, minHeightDp: Int = 52, onClick: () -> Unit): MaterialButton =
        MaterialButton(context).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            minHeight = dp(context, minHeightDp)
            cornerRadius = dp(context, 12)
            insetTop = 0
            insetBottom = 0
            elevation = 0f
            stateListAnimator = null
            backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.accent_blue))
            setTextColor(ContextCompat.getColor(context, R.color.accent_blue_dark))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(context, 10) }
            setOnClickListener { onClick() }
        }

    fun secondaryButton(context: Context, label: String, minHeightDp: Int = 48, onClick: () -> Unit): MaterialButton =
        MaterialButton(context).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            minHeight = dp(context, minHeightDp)
            cornerRadius = dp(context, 12)
            insetTop = 0
            insetBottom = 0
            elevation = 0f
            stateListAnimator = null
            backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.surface_elevated))
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            strokeWidth = dp(context, 1)
            strokeColor = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.border_subtle))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(context, 8) }
            setOnClickListener { onClick() }
        }

    fun textButton(context: Context, label: String, colorRes: Int = R.color.accent_blue, onClick: () -> Unit): MaterialButton =
        MaterialButton(context).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            minHeight = dp(context, 48)
            cornerRadius = dp(context, 10)
            insetTop = 0
            insetBottom = 0
            elevation = 0f
            stateListAnimator = null
            backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.transparent))
            setTextColor(ContextCompat.getColor(context, colorRes))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(context, 4) }
            setOnClickListener { onClick() }
        }

    fun dangerButton(context: Context, label: String, minHeightDp: Int = 52, onClick: () -> Unit): MaterialButton =
        MaterialButton(context).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            minHeight = dp(context, minHeightDp)
            cornerRadius = dp(context, 12)
            insetTop = 0
            insetBottom = 0
            elevation = 0f
            stateListAnimator = null
            backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.cockpit_rec_bg))
            setTextColor(ContextCompat.getColor(context, R.color.white))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(context, 10) }
            setOnClickListener { onClick() }
        }

    fun divider(context: Context, verticalMarginDp: Int = 8): View =
        View(context).apply {
            setBackgroundColor(ContextCompat.getColor(context, R.color.border_subtle))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 1)
            ).apply {
                topMargin = dp(context, verticalMarginDp)
                bottomMargin = dp(context, verticalMarginDp)
            }
        }
}
