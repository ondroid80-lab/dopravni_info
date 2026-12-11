package com.example.dopravniprehled

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

/** Sdílené pomocné funkce pro vzhled (karty, dlaždice, tlačítka). */
object Ui {

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun color(ctx: Context, id: Int): Int = ContextCompat.getColor(ctx, id)

    /** Hlavní svislý kontejner obrazovky. */
    fun column(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(ctx, 20), dp(ctx, 48), dp(ctx, 20), dp(ctx, 32))
    }

    /** Plochá karta se zaoblenými rohy a jemným pozadím. */
    fun card(ctx: Context, bg: Int): MaterialCardView = MaterialCardView(ctx).apply {
        radius = dp(ctx, 24).toFloat()
        cardElevation = 0f
        strokeWidth = 0
        setCardBackgroundColor(bg)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(ctx, 12) }
    }

    /** Vnitřní rozložení karty. */
    fun inner(ctx: Context, vertical: Boolean = true): LinearLayout = LinearLayout(ctx).apply {
        orientation = if (vertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        setPadding(dp(ctx, 20), dp(ctx, 18), dp(ctx, 20), dp(ctx, 18))
    }

    fun text(
        ctx: Context,
        value: String,
        size: Float,
        bold: Boolean = false,
        color: Int? = null
    ): TextView = TextView(ctx).apply {
        text = value
        textSize = size
        if (bold) typeface = Typeface.DEFAULT_BOLD
        if (color != null) setTextColor(color)
        setPadding(0, dp(ctx, 2), 0, dp(ctx, 2))
    }

    /** Karta s nadpisem a textem (pro upozornění a info). */
    fun infoCard(ctx: Context, title: String, body: String, color: Int, bg: Int): MaterialCardView {
        val col = inner(ctx)
        col.addView(text(ctx, title, 13f, bold = true, color = color))
        col.addView(text(ctx, body, 15f))
        return card(ctx, bg).apply { addView(col) }
    }

    /** Dlaždice: malý popisek, velké číslo a volitelný podpis. */
    fun tile(
        ctx: Context,
        label: String,
        value: String,
        sub: String?,
        valueColor: Int,
        bg: Int,
        muted: Int
    ): MaterialCardView {
        val col = inner(ctx)
        col.addView(text(ctx, label, 13f, color = muted))
        col.addView(text(ctx, value, 30f, bold = true, color = valueColor))
        if (sub != null) col.addView(text(ctx, sub, 13f, color = muted))
        return card(ctx, bg).apply { addView(col) }
    }

    /** Tlačítko ve tvaru pilulky: plné (fill) nebo jen s okrajem. */
    fun pill(ctx: Context, label: String, fill: Int?, accent: Int, textOnFill: Int): MaterialButton =
        MaterialButton(ctx).apply {
            text = label
            isAllCaps = false
            cornerRadius = dp(ctx, 28)
            if (fill != null) {
                backgroundTintList = ColorStateList.valueOf(fill)
                setTextColor(textOnFill)
            } else {
                backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
                setTextColor(accent)
                strokeWidth = dp(ctx, 1)
                strokeColor = ColorStateList.valueOf(accent)
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
}
