package com.example.dopravniprehled

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Filter
import android.widget.Filter.FilterResults
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.TimePicker
import androidx.activity.ComponentActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputLayout

/** Obrazovka Nastavení: adresy s našeptávačem, čas ranní připomínky. */
class SettingsActivity : ComponentActivity() {

    private lateinit var homeField: AddressField
    private lateinit var workField: AddressField
    private lateinit var timePicker: TimePicker
    private lateinit var status: TextView
    private lateinit var saveButton: MaterialButton
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = applicationContext
        val orange = Ui.color(this, R.color.orange_accent)
        val blue = Ui.color(this, R.color.blue_info)
        val green = Ui.color(this, R.color.green_primary)
        val surface = Ui.color(this, R.color.surface)
        val muted = Ui.color(this, R.color.muted)

        val col = Ui.column(this)
        col.addView(Ui.text(this, "Nastavení", 32f, bold = true))
        col.addView(Ui.text(this, "Začni psát adresu, nabídnu ti návrhy.", 15f, color = muted))
        col.addView(Ui.text(this, " ", 8f))

        homeField = AddressField("🏠 Domov", "Adresa domova", Prefs.homeAddress(ctx), blue, surface)
        col.addView(homeField.card())

        workField = AddressField("💼 Práce", "Adresa práce", Prefs.workAddress(ctx), blue, surface)
        col.addView(workField.card())

        timePicker = TimePicker(this).apply {
            setIs24HourView(true)
            hour = Prefs.hour(ctx)
            minute = Prefs.minute(ctx)
        }
        val timeCol = Ui.inner(this)
        timeCol.addView(Ui.text(this, "⏰ Kdy připomenout", 13f, bold = true, color = orange))
        timeCol.addView(timePicker)
        col.addView(Ui.card(this, surface).apply { addView(timeCol) })

        saveButton = Ui.pill(
            this, "Uložit", fill = orange, accent = orange,
            textOnFill = Ui.color(this, R.color.white)
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { save() }
        }
        col.addView(saveButton)

        status = Ui.text(this, "", 14f, color = muted)
        col.addView(status)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Ui.color(this@SettingsActivity, R.color.page))
            addView(col)
        })
    }

    /** Pole adresy s našeptávačem. */
    private inner class AddressField(
        private val title: String,
        private val hint: String,
        initial: String,
        private val accent: Int,
        private val bg: Int
    ) {
        val auto = AutoCompleteTextView(this@SettingsActivity)
        private val adapter = SuggestAdapter(this@SettingsActivity)
        private var suggestions: List<Api.Suggestion> = emptyList()
        var selected: Api.Suggestion? = null
            private set
        private var pending: Runnable? = null
        private var seq = 0
        private val handler = Handler(Looper.getMainLooper())

        init {
            auto.setText(initial)
            auto.setAdapter(adapter)
            auto.threshold = 3
            auto.setOnItemClickListener { _, _, position, _ ->
                val s = suggestions.getOrNull(position) ?: return@setOnItemClickListener
                selected = s
                auto.setText(s.label, false)
                auto.setSelection(s.label.length)
            }
            auto.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                    val text = s?.toString().orEmpty()
                    if (selected != null && selected?.label != text) selected = null
                    pending?.let { handler.removeCallbacks(it) }
                    val q = text.trim()
                    if (q.length >= 3) {
                        val r = Runnable { fetch(q) }
                        pending = r
                        handler.postDelayed(r, 400)
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        fun text(): String = auto.text.toString().trim()

        fun card(): MaterialCardView {
            val col = Ui.inner(this@SettingsActivity)
            col.addView(Ui.text(this@SettingsActivity, title, 13f, bold = true, color = accent))
            val layout = TextInputLayout(this@SettingsActivity).apply {
                this.hint = this@AddressField.hint
                addView(auto)
            }
            col.addView(layout)
            return Ui.card(this@SettingsActivity, bg).apply { addView(col) }
        }

        private fun fetch(q: String) {
            val mine = ++seq
            Thread {
                val list = try {
                    Api.suggest(q, BuildConfig.TOMTOM_KEY)
                } catch (e: Exception) {
                    emptyList()
                }
                mainHandler.post {
                    if (mine != seq) return@post
                    suggestions = list
                    adapter.setItems(list.map { it.label })
                    if (list.isNotEmpty() && auto.hasFocus()) auto.showDropDown()
                }
            }.start()
        }
    }

    private fun save() {
        val homeText = homeField.text()
        val workText = workField.text()
        if (homeText.isEmpty() || workText.isEmpty()) {
            status.text = "Vyplň obě adresy, ať to můžu spočítat."
            return
        }
        val homeSel = homeField.selected?.takeIf { it.label == homeText }
        val workSel = workField.selected?.takeIf { it.label == workText }
        val hour = timePicker.hour
        val minute = timePicker.minute
        val appCtx = applicationContext

        status.text = "Hledám adresy…"
        saveButton.isEnabled = false

        Thread {
            try {
                // Vybraný návrh už má souřadnice, jinak adresu převedeme přes geocode.
                val hp = homeSel?.point ?: Api.geocode(homeText, BuildConfig.TOMTOM_KEY)
                val wp = workSel?.point ?: Api.geocode(workText, BuildConfig.TOMTOM_KEY)
                Prefs.save(appCtx, homeText, hp, workText, wp, hour, minute)
                TrafficWorker.schedule(appCtx)
                mainHandler.post {
                    status.text = "Uloženo."
                    saveButton.isEnabled = true
                    finish()
                }
            } catch (e: Exception) {
                mainHandler.post {
                    status.text = "Chyba: ${e.message}"
                    saveButton.isEnabled = true
                }
            }
        }.start()
    }
}

/** Adaptér pro návrhy, který nefiltruje sám: návrhy přichází z API. */
private class SuggestAdapter(ctx: Context) :
    ArrayAdapter<String>(ctx, android.R.layout.simple_list_item_1, ArrayList()) {

    private val items = ArrayList<String>()

    fun setItems(list: List<String>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): String? = items[position]

    override fun getFilter(): Filter = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults =
            FilterResults().apply {
                values = ArrayList(items)
                count = items.size
            }

        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            notifyDataSetChanged()
        }
    }
}
