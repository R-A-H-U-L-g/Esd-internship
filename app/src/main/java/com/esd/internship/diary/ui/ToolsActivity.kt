package com.esd.internship.diary.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.esd.internship.diary.R
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.ActivityToolsBinding

class ToolsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityToolsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Handbook.load(this)

        binding = ActivityToolsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Checklists & glossary"
        binding.toolbar.setNavigationOnClickListener { finish() }

        buildContent()
    }

    private fun buildContent() {
        val content = binding.toolsContent
        content.removeAllViews()

        addChecklistSection(
            getString(R.string.daily_self_check) + " · resets daily",
            Handbook.dailyCheck, "d", resettable = true
        )
        addChecklistSection(
            getString(R.string.carry_list), Handbook.carryList, "c", resettable = false
        )
        addChecklistSection(
            getString(R.string.final_check), Handbook.finalCheck, "f", resettable = false
        )

        addSectionHeader(getString(R.string.five_ask))
        Handbook.ritualFields.forEach { field ->
            addParagraph("${field.label}: ${field.value}")
        }

        addSectionHeader(getString(R.string.glossary))
        Handbook.glossary.forEach { item ->
            val row = LayoutInflater.from(this)
                .inflate(R.layout.item_glossary, content, false)
            row.findViewById<TextView>(R.id.glossaryTerm).text = item.term
            row.findViewById<TextView>(R.id.glossaryMeaning).text = item.meaning
            content.addView(row)
        }
    }

    private fun addChecklistSection(
        title: String, items: List<String>, group: String, resettable: Boolean
    ) {
        addSectionHeader(if (resettable) title else title)
        items.forEachIndexed { i, text ->
            val cb = LayoutInflater.from(this)
                .inflate(R.layout.item_check, binding.toolsContent, false) as CheckBox
            cb.text = text
            cb.isChecked = Store.isChecked(group, i)
            cb.setOnCheckedChangeListener { _, checked ->
                Store.setChecked(group, i, checked)
            }
            binding.toolsContent.addView(cb)
        }
    }

    private fun addSectionHeader(text: String) {
        val tv = TextView(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(getColor(R.color.primary_dark))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 28, 0, 8)
        }
        binding.toolsContent.addView(tv)
    }

    private fun addParagraph(text: String) {
        val tv = TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(getColor(R.color.text_primary))
            setPadding(0, 4, 0, 4)
        }
        binding.toolsContent.addView(tv)
    }
}
