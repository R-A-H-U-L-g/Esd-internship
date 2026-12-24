package com.esd.internship.diary.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.esd.internship.diary.MainActivity
import com.esd.internship.diary.R
import com.esd.internship.diary.Refreshable
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.FragmentTodayBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class TodayFragment : Fragment(), Refreshable {

    private var _binding: FragmentTodayBinding? = null
    private val binding get() = _binding!!

    private val dateFormatter =
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTodayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnOpenSite.setOnClickListener {
            val idx = currentSiteIndex()
            if (idx >= 0) SiteDetailActivity.start(requireContext(), idx)
        }
        binding.btnJournal.setOnClickListener {
            JournalDialog.show(requireActivity()) { onRefresh() }
        }
        binding.btnAddPhoto.setOnClickListener {
            (activity as? MainActivity)?.goToDiary(openCamera = true)
        }
        binding.btnTools.setOnClickListener {
            startActivity(android.content.Intent(requireContext(), ToolsActivity::class.java))
        }
        onRefresh()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onRefresh() {
        if (_binding == null) return
        val today = LocalDate.now()

        binding.todayDate.text = today.format(dateFormatter)

        val day = Handbook.trainingDay(today)
        binding.todayDayLine.text = when {
            day > 0 -> getString(R.string.day_of_training, day, Handbook.totalDays())
            Handbook.sites.firstOrNull()?.start?.let { today.isBefore(it) } == true -> {
                val days = java.time.temporal.ChronoUnit.DAYS.between(
                    today, Handbook.sites.first().start
                )
                getString(R.string.before_start, "in $days day${if (days == 1L) "" else "s"}")
            }
            else -> getString(R.string.training_done)
        }

        val idx = currentSiteIndex()
        if (idx >= 0) {
            val site = Handbook.sites[idx]
            binding.siteBadge.text = site.number.toString()
            binding.siteTitle.text = "${site.shortTitle} — ${site.description}"
            binding.siteDates.text = site.dates
            binding.siteSecure.text = "${getString(R.string.secure_this)}: ${site.secureThis}"
            binding.siteSafety.text = "⚠ ${site.safetyHeadline}"
            binding.btnOpenSite.visibility = View.VISIBLE
        } else {
            binding.siteBadge.text = "★"
            binding.siteTitle.text = Handbook.title
            binding.siteDates.text = Handbook.subtitle
            binding.siteSecure.text = Handbook.sites.firstOrNull()?.secureThis ?: ""
            binding.siteSafety.text = Handbook.sites.firstOrNull()?.safetyHeadline ?: ""
            binding.btnOpenSite.visibility = View.GONE
        }

        val secured = Handbook.sites.count { Store.isSiteDone(it.index) }
        binding.statSites.text = "$secured/${Handbook.sites.size}"
        binding.statAnswers.text = "${Store.answeredCount()}/${Handbook.questions.size}"
        binding.statPhotos.text = Store.photos.size.toString()
        binding.statStreak.text = "${Store.currentStreak()}🔥"

        renderBadges(secured)
        renderDailyCheck()
    }

    private fun currentSiteIndex(): Int = Handbook.siteIndexFor(LocalDate.now())

    private fun renderBadges(securedSites: Int) {
        val streak = Store.currentStreak()
        val journalDays = Store.journal.size
        val badges = listOf(
            Triple(getString(R.string.badge_first_photo), Store.photos.isNotEmpty(), "📷"),
            Triple(getString(R.string.badge_first_answer), Store.answeredCount() > 0, "❓"),
            Triple(getString(R.string.badge_streak3), streak >= 3, "🔥"),
            Triple(getString(R.string.badge_journal10), journalDays >= 10, "✍️"),
            Triple(getString(R.string.badge_site1), securedSites >= 1, "🏆"),
            Triple(getString(R.string.badge_all_sites), securedSites >= Handbook.sites.size, "⭐")
        )
        binding.badgesRow.removeAllViews()
        badges.forEach { (label, earned, _) ->
            val chip = TextView(requireContext()).apply {
                text = if (earned) label else "🔒 $label"
                textSize = 12f
                setPadding(28, 10, 28, 10)
                setBackgroundResource(
                    if (earned) R.drawable.bg_badge_chip else R.drawable.bg_badge_chip_off
                )
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                lp.marginEnd = 16
                layoutParams = lp
            }
            binding.badgesRow.addView(chip)
        }
    }

    private fun renderDailyCheck() {
        binding.dailyCheck.removeAllViews()
        Handbook.dailyCheck.forEachIndexed { i, item ->
            val row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_check, binding.dailyCheck, false) as TextView
            row.text = item
            (row as? android.widget.CheckBox)?.apply {
                isChecked = Store.isChecked("d", i)
                setOnCheckedChangeListener { _, checked -> Store.setChecked("d", i, checked) }
            }
            binding.dailyCheck.addView(row)
        }
    }
}

/** Shared five-line journal editor. */
object JournalDialog {
    fun show(activity: androidx.fragment.app.FragmentActivity, onSaved: () -> Unit) {
        val today = LocalDate.now().toString()
        val existing = Store.journalFor(today)
        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_journal, null, false)
        val input = view.findViewById<EditText>(R.id.journalInput)
        input.setText(existing?.text ?: "")
        AlertDialog.Builder(activity)
            .setTitle(R.string.edit_journal)
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                val text = input.text.toString()
                if (text.isNotBlank()) {
                    Store.saveJournal(today, text)
                    onSaved()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
