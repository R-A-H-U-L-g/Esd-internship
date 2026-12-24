package com.esd.internship.diary.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.esd.internship.diary.data.Q
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.ItemHeaderBinding
import com.esd.internship.diary.databinding.ItemQuestionBinding

sealed class Row {
    data class Header(val title: String) : Row()
    data class QuestionItem(val q: Q) : Row()
    data class CustomItem(val c: Store.CustomQa) : Row()
}

/**
 * Shared list adapter for question screens.
 * [onClick] receives the Row that was tapped (headers are not clickable).
 */
class QuestionAdapter(
    var rows: List<Row>,
    val onClick: (Row) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private companion object {
        const val TYPE_HEADER = 0
        const val TYPE_QUESTION = 1
        const val TYPE_CUSTOM = 2
    }

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is Row.Header -> TYPE_HEADER
        is Row.QuestionItem -> TYPE_QUESTION
        is Row.CustomItem -> TYPE_CUSTOM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER -> HeaderVH(ItemHeaderBinding.inflate(inflater, parent, false))
            TYPE_CUSTOM -> CustomVH(ItemQuestionBinding.inflate(inflater, parent, false))
            else -> QuestionVH(ItemQuestionBinding.inflate(inflater, parent, false))
        }
    }

    override fun getItemCount(): Int = rows.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Header -> (holder as HeaderVH).bind(row)
            is Row.QuestionItem -> (holder as QuestionVH).bind(row)
            is Row.CustomItem -> (holder as CustomVH).bind(row)
        }
    }

    inner class HeaderVH(val vb: ItemHeaderBinding) : RecyclerView.ViewHolder(vb.root) {
        fun bind(row: Row.Header) {
            vb.headerText.text = row.title
        }
    }

    inner class QuestionVH(val vb: ItemQuestionBinding) : RecyclerView.ViewHolder(vb.root) {
        fun bind(row: Row.QuestionItem) {
            val q = row.q
            vb.qNo.text = "#${q.no}"
            vb.qText.text = q.text
            vb.qPerson.text = "Ask: ${q.askPerson}"
            val answered = Store.isAnswered(q.no)
            vb.qDone.visibility = if (answered) View.VISIBLE else View.GONE
            vb.root.setOnClickListener { onClick(row) }
        }
    }

    inner class CustomVH(val vb: ItemQuestionBinding) : RecyclerView.ViewHolder(vb.root) {
        fun bind(row: Row.CustomItem) {
            val c = row.c
            vb.qNo.text = "My"
            vb.qText.text = c.q
            vb.qPerson.text = "My own question"
            vb.qDone.visibility = if (c.a.isNotBlank()) View.VISIBLE else View.GONE
            vb.root.setOnClickListener { onClick(row) }
        }
    }
}
