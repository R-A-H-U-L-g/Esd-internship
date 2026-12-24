package com.esd.internship.diary.ui

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.esd.internship.diary.R
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.ActivityAnswerBinding

class AnswerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAnswerBinding
    private var mode = MODE_QUESTION
    private var qNo = -1
    private var customId = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Handbook.load(this)

        binding = ActivityAnswerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_QUESTION
        qNo = intent.getIntExtra(EXTRA_NO, -1)
        customId = intent.getIntExtra(EXTRA_ID, -1)

        binding.toolbar.setNavigationOnClickListener { finish() }

        if (mode == MODE_CUSTOM) {
            val c = Store.custom(customId)
            if (c == null) {
                finish()
                return
            }
            binding.toolbar.title = "My question"
            binding.askChip.visibility = View.GONE
            binding.recordChip.visibility = View.GONE
            binding.questionText.text = c.q
            binding.questionNo.text = "Added ${c.date}"
            binding.answerInput.setText(c.a)
            binding.btnDelete.visibility = View.VISIBLE
        } else {
            val q = Handbook.questions.firstOrNull { it.no == qNo }
            if (q == null) {
                finish()
                return
            }
            binding.toolbar.title = "Question #${q.no}"
            binding.askChip.text = "Ask: ${q.askPerson}"
            if (q.record.isNotBlank()) {
                binding.recordChip.text = "Record: ${q.record}"
                binding.recordChip.visibility = View.VISIBLE
            } else {
                binding.recordChip.visibility = View.GONE
            }
            binding.questionText.text = q.text
            val siteLabel = if (q.siteIndex >= 0)
                "Site ${Handbook.sites[q.siteIndex].number}" else "Ask everyone"
            binding.questionNo.text = "#${q.no} · $siteLabel"
            binding.answerInput.setText(Store.answerFor(q.no) ?: "")
            binding.btnDelete.visibility = View.GONE
        }

        binding.btnSave.setOnClickListener { save() }
        binding.btnDelete.setOnClickListener { confirmDelete() }
    }

    private fun save() {
        val text = binding.answerInput.text.toString().trim()
        when (mode) {
            MODE_CUSTOM -> Store.updateCustom(customId, Store.custom(customId)?.q ?: "", text)
            else -> Store.setAnswer(qNo, text)
        }
        finish()
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete)
            .setMessage("Remove this question and its answer?")
            .setPositiveButton(R.string.delete) { _, _ ->
                when (mode) {
                    MODE_CUSTOM -> Store.deleteCustom(customId)
                    else -> Store.setAnswer(qNo, "")
                }
                finish()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    companion object {
        private const val EXTRA_MODE = "mode"
        private const val EXTRA_NO = "no"
        private const val EXTRA_ID = "id"
        private const val MODE_QUESTION = "q"
        private const val MODE_CUSTOM = "custom"

        fun intentForQuestion(context: Context, no: Int): Intent =
            Intent(context, AnswerActivity::class.java)
                .putExtra(EXTRA_MODE, MODE_QUESTION)
                .putExtra(EXTRA_NO, no)

        fun startForQuestion(context: Context, no: Int) {
            context.startActivity(intentForQuestion(context, no))
        }

        fun startForCustom(context: Context, id: Int) {
            context.startActivity(
                Intent(context, AnswerActivity::class.java)
                    .putExtra(EXTRA_MODE, MODE_CUSTOM)
                    .putExtra(EXTRA_ID, id)
            )
        }
    }
}
