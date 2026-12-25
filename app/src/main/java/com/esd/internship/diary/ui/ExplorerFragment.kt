package com.esd.internship.diary.ui

import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.esd.internship.diary.R
import com.esd.internship.diary.databinding.FragmentExplorerBinding
import org.json.JSONObject

/**
 * Engg Explore — renders assets/explorer.json (Electrical & Electronics
 * Engineering Explorer) with the section block types:
 * paragraph / list / table / heading / concept_card / chain / tiles /
 * callout / legend / viva_question / footer.
 */
class ExplorerFragment : Fragment() {

    private var _binding: FragmentExplorerBinding? = null
    private val binding get() = _binding!!

    private lateinit var doc: JSONObject

    private val primary by lazy { color(R.color.primary) }
    private val textPrimary by lazy { color(R.color.text_primary) }
    private val textSecondary by lazy { color(R.color.text_secondary) }
    private val accentDark by lazy { color(R.color.accent_dark) }
    private val verifyAmber by lazy { color(R.color.accent) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExplorerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        doc = loadJson()
        renderCover()
        renderSections()
    }

    private fun loadJson(): JSONObject = try {
        requireContext().assets.open("explorer.json").bufferedReader().use {
            JSONObject(it.readText())
        }
    } catch (e: Exception) {
        JSONObject()
    }

    private fun color(res: Int): Int = ContextCompat.getColor(requireContext(), res)

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density + 0.5f).toInt()

    // ---------- Cover ----------

    private fun renderCover() {
        val root = binding.explorerContent
        doc.optString("kicker").takeIf { it.isNotBlank() }?.let {
            root.addView(txt(it, 12f, textSecondary, bold = true, mt = 4, ls = 0.08f))
        }
        doc.optString("title").takeIf { it.isNotBlank() }?.let {
            root.addView(txt(it, 26f, primary, bold = true, mt = 6))
        }
        doc.optString("subtitle").takeIf { it.isNotBlank() }?.let {
            root.addView(txt(it, 14f, textSecondary, mt = 4))
        }
        // facts chips (2 columns)
        val facts = doc.optJSONArray("facts")
        if (facts != null && facts.length() > 0) {
            val grid = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = lp()
            }
            var row: LinearLayout? = null
            for (i in 0 until facts.length()) {
                if (i % 2 == 0) {
                    row = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = lp().apply { topMargin = dp(8) }
                    }
                    grid.addView(row)
                }
                val fact = facts.optString(i)
                row!!.addView(chip(fact))
            }
            root.addView(grid)
        }
        doc.optString("scope_note").takeIf { it.isNotBlank() }?.let {
            root.addView(txt(it, 13f, textSecondary, mt = 12, ls = 1.2f))
        }
    }

    private fun chip(text: String): View {
        val tv = TextView(requireContext()).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(textPrimary)
            setBackgroundResource(R.drawable.bg_callout_context)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                .apply { setMargins(0, 0, dp(6), 0) }
        }
        return tv
    }

    // ---------- Sections ----------

    private fun renderSections() {
        val root = binding.explorerContent
        val sections = doc.optJSONArray("sections") ?: return
        for (i in 0 until sections.length()) {
            val section = sections.optJSONObject(i) ?: continue
            val title = section.optString("title")
            root.addView(txt(title, 18f, textPrimary, bold = true, mt = 24))
            root.addView(rule())
            renderBlocks(root, section.optJSONArray("blocks"))
        }
    }

    private fun renderBlocks(root: LinearLayout, blocks: org.json.JSONArray?) {
        if (blocks == null) return
        for (i in 0 until blocks.length()) {
            val block = blocks.optJSONObject(i) ?: continue
            renderBlock(root, block)
        }
    }

    private fun renderBlock(root: LinearLayout, block: JSONObject) {
        when (block.optString("type")) {
            "heading" -> renderHeading(root, block)
            "paragraph" -> renderParagraph(root, block)
            "list" -> renderList(root, block)
            "table" -> renderTable(root, block)
            "concept_card" -> renderConceptCard(root, block)
            "chain" -> renderChain(root, block)
            "tiles" -> renderTiles(root, block)
            "callout" -> renderCallout(root, block)
            "legend" -> renderLegend(root, block)
            "viva_question" -> renderViva(root, block)
            "footer" -> renderFooter(root, block)
        }
    }

    private fun renderHeading(root: LinearLayout, block: JSONObject) {
        val level = block.optInt("level", 3)
        val text = block.optString("text")
        if (level <= 3) root.addView(txt(text, 16f, textPrimary, bold = true, mt = 18))
        else root.addView(txt(text, 13f, textSecondary, bold = true, mt = 14, ls = 0.03f))
    }

    private fun renderParagraph(root: LinearLayout, block: JSONObject) {
        val kind = block.optString("kind", "body")
        val text = block.optString("text")
        when (kind) {
            "lead" -> root.addView(txt(text, 16f, textPrimary, mt = 12, ls = 1.3f))
            "note" -> root.addView(txt(text, 13f, textSecondary, mt = 8, ls = 1.25f))
            else -> root.addView(txt(text, 14f, textPrimary, mt = 8, ls = 1.25f))
        }
    }

    private fun renderList(root: LinearLayout, block: JSONObject) {
        val items = block.optJSONArray("items") ?: return
        val ordered = block.optBoolean("ordered", false)
        for (i in 0 until items.length()) {
            val prefix = if (ordered) "${i + 1}. " else "• "
            root.addView(txt(prefix + items.optString(i), 14f, textPrimary, mt = 4, ls = 1.25f))
        }
    }

    private fun renderTable(root: LinearLayout, block: JSONObject) {
        val headers = block.optJSONArray("headers")
        val rows = block.optJSONArray("rows") ?: return
        val cols = headers?.length() ?: (if (rows.length() > 0) rows.optJSONArray(0)?.length() ?: 0 else 0)
        if (cols == 0) return

        val scroller = HorizontalScrollViewCompat(requireContext())
        val table = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        val cellPadH = dp(8)
        val cellPadV = dp(6)

        fun cell(text: String, isHeader: Boolean, weight: Float): TextView =
            TextView(requireContext()).apply {
                this.text = text
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isHeader) 13f else 12f)
                setTextColor(if (isHeader) primary else textPrimary)
                typeface = if (isHeader) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setPadding(cellPadH, cellPadV, cellPadH, cellPadV)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
            }

        if (headers != null && headers.length() > 0) {
            val hRow = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0 until cols) hRow.addView(cell(headers.optString(c), true, 1f))
            table.addView(hRow)
            table.addView(rule())
        }
        for (r in 0 until rows.length()) {
            val rowData = rows.optJSONArray(r) ?: continue
            val row = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0 until cols) row.addView(cell(rowData.optString(c), false, 1f))
            table.addView(row)
            if (r < rows.length() - 1) table.addView(faintRule())
        }

        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_stat)
            setPadding(dp(6), dp(4), dp(6), dp(4))
            layoutParams = lp().apply { topMargin = dp(8) }
        }
        box.addView(table)
        scroller.addView(box)
        root.addView(scroller)
    }

    private fun renderConceptCard(root: LinearLayout, block: JSONObject) {
        val card = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_stat)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = lp().apply { topMargin = dp(10) }
        }
        // header row: id pill + title
        val id = block.optString("id")
        val title = block.optString("title")
        val head = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
        if (id.isNotBlank()) {
            head.addView(TextView(requireContext()).apply {
                text = id
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(primary)
                setBackgroundResource(R.drawable.bg_callout_context)
                setPadding(dp(8), dp(4), dp(8), dp(4))
            })
        }
        head.addView(TextView(requireContext()).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(textPrimary)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(8) }
        })
        card.addView(head)

        // rows
        val rows = block.optJSONArray("rows")
        if (rows != null) {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val label = row.optString("label")
                val text = row.optString("text")
                card.addView(txt(label, 12f, primary, bold = true, mt = 10))
                card.addView(txt(text, 14f, textPrimary, mt = 2, ls = 1.25f))
            }
        }
        root.addView(card)
    }

    private fun renderChain(root: LinearLayout, block: JSONObject) {
        val steps = block.optJSONArray("steps") ?: return
        for (i in 0 until steps.length()) {
            val step = steps.optJSONObject(i) ?: continue
            val label = step.optString("label")
            val text = step.optString("text")
            val box = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_stat)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = lp().apply { topMargin = dp(6) }
            }
            if (label.isNotBlank()) box.addView(txt(label, 13f, primary, bold = true))
            box.addView(txt(text, 14f, textPrimary, mt = if (label.isNotBlank()) 2 else 0, ls = 1.25f))
            root.addView(box)
            if (i < steps.length() - 1) {
                root.addView(txt("↓", 16f, textSecondary, gravity = Gravity.CENTER, mt = 2, mb = 2))
            }
        }
    }

    private fun renderTiles(root: LinearLayout, block: JSONObject) {
        val items = block.optJSONArray("items") ?: return
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val tile = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_stat)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = lp().apply { topMargin = dp(6) }
            }
            tile.addView(txt(item.optString("title"), 13f, textPrimary, bold = true, ls = 0.03f))
            val blocks = item.optJSONArray("blocks")
            if (blocks != null) {
                for (b in 0 until blocks.length()) {
                    val blk = blocks.optJSONObject(b) ?: continue
                    when (blk.optString("type")) {
                        "paragraph" -> tile.addView(
                            txt(blk.optString("text"), 13f, textSecondary, mt = 4, ls = 1.2f)
                        )
                        "list" -> {
                            val li = blk.optJSONArray("items") ?: continue
                            for (k in 0 until li.length()) {
                                tile.addView(txt("• " + li.optString(k), 13f, textPrimary, mt = 2, ls = 1.2f))
                            }
                        }
                    }
                }
            }
            root.addView(tile)
        }
    }

    private fun renderCallout(root: LinearLayout, block: JSONObject) {
        val kind = block.optString("kind", "note")
        val drawable = when (kind) {
            "forbidden" -> R.drawable.bg_callout_forbidden
            "positive" -> R.drawable.bg_callout_positive
            "ask-first", "ask" -> R.drawable.bg_callout_ask
            "context" -> R.drawable.bg_callout_context
            else -> R.drawable.bg_callout_note
        }
        val titleColor = when (kind) {
            "forbidden" -> color(R.color.red)
            "positive" -> color(R.color.green)
            "ask-first", "ask" -> accentDark
            "context" -> primary
            else -> textSecondary
        }
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(drawable)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = lp().apply { topMargin = dp(10) }
        }
        block.optString("title").takeIf { it.isNotBlank() }?.let {
            box.addView(txt(it, 13f, titleColor, bold = true))
        }
        block.optString("text").takeIf { it.isNotBlank() }?.let {
            box.addView(txt(it, 14f, textPrimary, mt = 4, ls = 1.25f))
        }
        root.addView(box)
    }

    private fun renderLegend(root: LinearLayout, block: JSONObject) {
        val items = block.optJSONArray("items") ?: return
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_stat)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = lp().apply { topMargin = dp(10) }
        }
        block.optString("title").takeIf { it.isNotBlank() }?.let {
            box.addView(txt(it, 13f, textPrimary, bold = true))
        }
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = lp().apply { topMargin = dp(6) }
            }
            val dotColor = when (item.optString("kind")) {
                "textbook" -> primary
                "observe" -> color(R.color.sky)
                "ask" -> color(R.color.green)
                else -> accentDark
            }
            row.addView(View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply { rightMargin = dp(8) }
                setBackgroundResource(R.drawable.bg_stat)
                background.setTint(dotColor)
            })
            row.addView(txt(item.optString("text"), 13f, textPrimary, weight = 1f, ls = 1.2f))
            box.addView(row)
        }
        root.addView(box)
    }

    private fun renderViva(root: LinearLayout, block: JSONObject) {
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_stat)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = lp().apply { topMargin = dp(8) }
        }
        val num = block.optInt("number", 0)
        val head = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
        if (num > 0) {
            head.addView(TextView(requireContext()).apply {
                text = num.toString()
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(primary)
                setBackgroundResource(R.drawable.bg_callout_context)
                setPadding(dp(8), dp(4), dp(8), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = dp(8) }
            })
        }
        head.addView(txt(block.optString("question"), 14f, textPrimary, bold = true, weight = 1f, ls = 1.2f))
        box.addView(head)
        block.optString("answer").takeIf { it.isNotBlank() }?.let {
            box.addView(txt(it, 13f, textSecondary, mt = 4, ls = 1.25f))
        }
        root.addView(box)
    }

    private fun renderFooter(root: LinearLayout, block: JSONObject) {
        root.addView(rule())
        root.addView(
            txt(block.optString("text"), 12f, textSecondary, gravity = Gravity.CENTER, mt = 8, mb = 24, ls = 1.2f)
        )
    }

    // ---------- Helpers ----------

    private fun txt(
        text: String,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false,
        mt: Int = 0,
        mb: Int = 0,
        ls: Float = 0f,
        gravity: Int = Gravity.START,
        weight: Float = 0f
    ): TextView = TextView(requireContext()).apply {
        this.text = inline(text, color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        if (ls > 0f) {
            if (ls >= 1f) lineSpacingMultiplier = ls else letterSpacing = ls
        }
        this.gravity = gravity
        layoutParams = LinearLayout.LayoutParams(
            if (weight > 0f) 0 else ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            weight
        ).apply { topMargin = dp(mt); bottomMargin = dp(mb) }
    }

    /** **bold** _italic_ ~sub~ ^sup^ [VERIFY] inline markup */
    private fun inline(raw: String, baseColor: Int): CharSequence {
        if (raw.isEmpty()) return raw
        val sb = SpannableStringBuilder(raw)
        // **bold**
        var i = raw.indexOf("**")
        while (i >= 0) {
            val j = raw.indexOf("**", i + 2)
            if (j < 0) break
            sb.setSpan(StyleSpan(Typeface.BOLD), i, j + 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            i = raw.indexOf("**", j + 2)
        }
        // _italic_
        i = raw.indexOf('_')
        while (i >= 0) {
            val j = raw.indexOf('_', i + 1)
            if (j < 0) break
            sb.setSpan(StyleSpan(Typeface.ITALIC), i, j + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            i = raw.indexOf('_', j + 1)
        }
        // ~sub~ ^sup^
        i = raw.indexOf('~')
        while (i >= 0) {
            val j = raw.indexOf('~', i + 1)
            if (j < 0) break
            sb.setSpan(SubscriptSpan(), i, j + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(0.8f), i, j + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            i = raw.indexOf('~', j + 1)
        }
        i = raw.indexOf('^')
        while (i >= 0) {
            val j = raw.indexOf('^', i + 1)
            if (j < 0) break
            sb.setSpan(SuperscriptSpan(), i, j + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(0.8f), i, j + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            i = raw.indexOf('^', j + 1)
        }
        // [VERIFY]
        i = raw.indexOf("[VERIFY]")
        while (i >= 0) {
            sb.setSpan(ForegroundColorSpan(verifyAmber), i, i + 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.BOLD), i, i + 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            i = raw.indexOf("[VERIFY]", i + 8)
        }
        return sb
    }

    private fun rule(): View = View(requireContext()).apply {
        layoutParams = lp().apply { topMargin = dp(8); bottomMargin = dp(2) }
        setBackgroundColor(color(R.color.divider))
        minimumHeight = dp(1)
    }

    private fun faintRule(): View = View(requireContext()).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        )
        setBackgroundColor(color(R.color.divider))
    }

    private fun lp(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    /** Minimal HorizontalScrollView to avoid an extra binding class. */
    private class HorizontalScrollViewCompat(context: Context) : android.widget.HorizontalScrollView(context) {
        init {
            isHorizontalScrollBarEnabled = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
