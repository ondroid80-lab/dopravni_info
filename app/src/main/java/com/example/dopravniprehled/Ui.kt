package com.example.dopravniprehled

import android.content.Context
import android.graphics.Typeface
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView

/** Sdílené pomocné funkce pro vzhled (karty, texty, rozložení). */
object Ui {

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun color(ctx: Context, id: Int): Int = ContextCompat.getColor(ctx, id)

    /** Hlavní svislý kontejner obrazovky. */
    fun column(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(ctx, 20), dp(ctx, 28), dp(ctx, 20), dp(ctx, 28))
    }

    /** Karta s volitelným barevným okrajem. */
    fun card(ctx: Context, stroke: Int? = null): MaterialCardView = MaterialCardView(ctx).apply {
        radius = dp(ctx, 20).toFloat()
        cardElevation = dp(ctx, 2).toFloat()
        if (stroke != null) {
            strokeWidth = dp(ctx, 2)
            strokeColor = stroke
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(ctx, 14) }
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
        setPadding(0, dp(ctx, 3), 0, dp(ctx, 3))
    }

    /** Jednoduchá karta: nadpis barvou a text pod ním. */
    fun infoCard(ctx: Context, title: String, body: String, color: Int): MaterialCardView {
        val col = inner(ctx)
        col.addView(text(ctx, title, 13f, bold = true, color = color))
        col.addView(text(ctx, body, 15f))
        return card(ctx, color).apply { addView(col) }
    }
}
