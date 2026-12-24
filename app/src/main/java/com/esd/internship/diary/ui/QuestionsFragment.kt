package com.esd.internship.diary.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.esd.internship.diary.R
import com.esd.internship.diary.Refreshable
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.DialogAddQaBinding
import com.esd.internship.diary.databinding.FragmentQuestionsBinding

class QuestionsFragment : Fragment(), Refreshable {

    private var _binding: FragmentQuestionsBinding? = null
    private val binding get() = _binding!!

    private var filter = FILTER_ALL
    private lateinit var adapter: QuestionAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuestionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = QuestionAdapter(emptyList()) { row ->
            when (row) {
                is Row.QuestionItem ->
                    AnswerActivity.startForQuestion(requireContext(), row.q.no)
                is Row.CustomItem ->
                    AnswerActivity.startForCustom(requireContext(), row.c.id)
                is Row.Header -> Unit
            }
        }
        binding.questionList.layoutManager = LinearLayoutManager(requireContext())
        binding.questionList.adapter = adapter

        binding.filterGroup.setOnCheckedChangeListener { _, checkedId ->
            filter = when (checkedId) {
                R.id.chipS1 -> 0
                R.id.chipS2 -> 1
                R.id.chipS3 -> 2
                R.id.chipS4 -> 3
                R.id.chipS5 -> 4
                R.id.chipEveryone -> -1
                R.id.chipMine -> FILTER_MINE
                else -> FILTER_ALL
            }
            rebuild()
        }

        binding.fabAdd.setOnClickListener { showAddDialog() }
        onRefresh()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onRefresh() {
        if (_binding == null) return
        rebuild()
    }

    private fun rebuild() {
        val rows = mutableListOf<Row>()
        when (filter) {
            FILTER_ALL -> {
                Handbook.sites.forEach { site ->
                    val qs = Handbook.questionsForSite(site.index)
                    if (qs.isNotEmpty()) {
                        rows.add(
                            Row.Header(
                                "Site ${site.number} · ${site.shortTitle} (${qs.size})"
                            )
                        )
                        qs.forEach { rows.add(Row.QuestionItem(it)) }
                    }
                }
                val everyone = Handbook.questions.filter { it.siteIndex == -1 }
                if (everyone.isNotEmpty()) {
                    rows.add(Row.Header("Ask everyone · every site (${everyone.size})"))
                    everyone.forEach { rows.add(Row.QuestionItem(it)) }
                }
                if (Store.customs.isNotEmpty()) {
                    rows.add(Row.Header("My questions (${Store.customs.size})"))
                    Store.customs.forEach { rows.add(Row.CustomItem(it)) }
                }
            }
            FILTER_MINE -> {
                if (Store.customs.isEmpty()) {
                    rows.add(Row.Header("No custom questions yet — tap + to add one"))
                } else {
                    rows.add(Row.Header("My questions (${Store.customs.size})"))
                    Store.customs.forEach { rows.add(Row.CustomItem(it)) }
                }
            }
            -1 -> {
                rows.add(Row.Header("Ask everyone · every site"))
                Handbook.questions.filter { it.siteIndex == -1 }
                    .forEach { rows.add(Row.QuestionItem(it)) }
            }
            else -> {
                val site = Handbook.sites.getOrNull(filter)
                if (site != null) {
                    rows.add(
                        Row.Header("Site ${site.number} · ${site.shortTitle}")
                    )
                    Handbook.questionsForSite(site.index)
                        .forEach { rows.add(Row.QuestionItem(it)) }
                }
            }
        }
        adapter.rows = rows
        adapter.notifyDataSetChanged()
        binding.emptyView.visibility =
            if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAddDialog() {
        val vb = DialogAddQaBinding.inflate(layoutInflater)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.add_question)
            .setView(vb.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val q = vb.inputQuestion.text.toString().trim()
                val a = vb.inputAnswer.text.toString().trim()
                if (q.isNotEmpty()) {
                    Store.addCustom(q, a)
                    rebuild()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private companion object {
        const val FILTER_ALL = -2
        const val FILTER_MINE = -3
    }
}
