package com.esd.internship.diary.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.esd.internship.diary.R
import com.esd.internship.diary.Refreshable
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.FragmentJourneyBinding
import com.esd.internship.diary.databinding.ItemSiteBinding

class JourneyFragment : Fragment(), Refreshable {

    private var _binding: FragmentJourneyBinding? = null
    private val binding get() = _binding!!
    private val adapter = SiteAdapter()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJourneyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.siteList.layoutManager = LinearLayoutManager(requireContext())
        binding.siteList.adapter = adapter
        binding.btnTools.setOnClickListener {
            startActivity(Intent(requireContext(), ToolsActivity::class.java))
        }
        onRefresh()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onRefresh() {
        if (_binding == null) return
        adapter.notifyDataSetChanged()
    }

    private inner class SiteAdapter :
        RecyclerView.Adapter<SiteAdapter.VH>() {

        inner class VH(val vb: ItemSiteBinding) : RecyclerView.ViewHolder(vb.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(ItemSiteBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount(): Int = Handbook.sites.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val site = Handbook.sites[position]
            val vb = holder.vb
            vb.itemBadge.text = site.number.toString()
            vb.itemTitle.text = "${site.shortTitle} — ${site.description}"
            vb.itemDates.text = site.dates
            vb.itemKeyPerson.text = "${getString(R.string.key_person)}: ${site.keyPerson}"
            vb.itemSafety.text = "⚠ ${site.safetyHeadline}"

            val secured = Store.isSiteDone(site.index)
            vb.itemSecured.text = if (secured) "✓ secured" else ""
            vb.itemSecured.visibility = if (secured) View.VISIBLE else View.GONE

            val qs = Handbook.questionsForSite(site.index)
            val answered = qs.count { Store.isAnswered(it.no) }
            val photos = photosInRange(site)
            vb.itemProgress.text = "Questions $answered/${qs.size} · Photos $photos"

            vb.root.setOnClickListener {
                SiteDetailActivity.start(requireContext(), site.index)
            }
        }

        private fun photosInRange(site: com.esd.internship.diary.data.SiteDay): Int {
            val start = site.start ?: return 0
            val end = site.end ?: start
            return Store.photos.count { p ->
                try {
                    val d = java.time.LocalDate.parse(p.date)
                    !d.isBefore(start) && !d.isAfter(end)
                } catch (e: Exception) {
                    false
                }
            }
        }
    }
}
