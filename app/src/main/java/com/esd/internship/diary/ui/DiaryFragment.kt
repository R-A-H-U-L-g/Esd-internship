package com.esd.internship.diary.ui

import android.app.Activity.RESULT_OK
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.esd.internship.diary.R
import com.esd.internship.diary.Refreshable
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.FragmentDiaryBinding
import com.esd.internship.diary.databinding.ItemJournalBinding
import com.esd.internship.diary.databinding.ItemPhotoBinding
import com.esd.internship.diary.util.PhotoStore
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class DiaryFragment : Fragment(), Refreshable {

    private var _binding: FragmentDiaryBinding? = null
    private val binding get() = _binding!!

    private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    private val journalAdapter = JournalAdapter()
    private val photoAdapter = PhotoAdapter()

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val path = Store.pendingPhotoPath()
            Store.setPendingPhotoPath(null)
            if (result.resultCode == RESULT_OK && path != null) {
                val file = File(path)
                if (file.exists() && file.length() > 1000) {
                    Store.addPhoto(file.name)
                } else {
                    file.delete()
                }
                onRefresh()
            }
        }

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val file = PhotoStore.importFromUri(requireContext(), uri)
                if (file != null) {
                    Store.addPhoto(file.name)
                    onRefresh()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDiaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.journalList.layoutManager = LinearLayoutManager(requireContext())
        binding.journalList.adapter = journalAdapter
        binding.photoGrid.layoutManager = GridLayoutManager(requireContext(), 3)
        binding.photoGrid.adapter = photoAdapter

        binding.toggleGroup.check(R.id.toggleJournal)
        binding.toggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val journalMode = checkedId == R.id.toggleJournal
            binding.panelJournal.visibility = if (journalMode) View.VISIBLE else View.GONE
            binding.panelPhotos.visibility = if (journalMode) View.GONE else View.VISIBLE
            binding.fab.setImageResource(
                if (journalMode) R.drawable.ic_edit else R.drawable.ic_camera
            )
        }

        binding.fab.setOnClickListener {
            if (binding.panelJournal.visibility == View.VISIBLE) {
                JournalDialog.show(requireActivity()) { onRefresh() }
            } else {
                showSourceChooser()
            }
        }

        onRefresh()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onRefresh() {
        if (_binding == null) return
        val streak = Store.currentStreak()
        binding.streakLine.text =
            if (streak > 0) "🔥 Streak: $streak day${if (streak == 1) "" else "s"} · " +
                    "${Store.journal.size} entries"
            else "🔥 Streak: 0 — start tonight's five lines"

        journalAdapter.submit(Store.journal)
        photoAdapter.submit(Store.photos)

        binding.journalEmpty.visibility =
            if (Store.journal.isEmpty()) View.VISIBLE else View.GONE
        binding.journalList.visibility =
            if (Store.journal.isEmpty()) View.GONE else View.VISIBLE
        binding.photosEmpty.visibility =
            if (Store.photos.isEmpty()) View.VISIBLE else View.GONE
        binding.photoGrid.visibility =
            if (Store.photos.isEmpty()) View.GONE else View.VISIBLE
    }

    /** Camera / gallery chooser — also used by MainActivity quick action. */
    fun showSourceChooser() {
        if (_binding == null) return
        val options = arrayOf("📷 Click a photo (camera)", "🖼 Choose from gallery")
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.action_photos)
            .setItems(options) { _, which ->
                if (which == 0) openCamera() else openGallery()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    fun openCamera() {
        if (_binding == null) return
        val file = PhotoStore.newFile(requireContext())
        Store.setPendingPhotoPath(file.absolutePath)
        val uri = PhotoStore.uriFor(requireContext(), file)
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            .putExtra(MediaStore.EXTRA_OUTPUT, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        // Grant to every camera app that can handle the request.
        requireContext().packageManager.queryIntentActivities(
            intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
        ).forEach { info ->
            requireContext().grantUriPermission(
                info.activityInfo.packageName, uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        cameraLauncher.launch(intent)
    }

    fun openGallery() {
        galleryLauncher.launch("image/*")
    }

    // ---------- adapters ----------

    private inner class JournalAdapter :
        RecyclerView.Adapter<JournalAdapter.VH>() {

        var items: List<Store.Journal> = emptyList()

        fun submit(list: List<Store.Journal>) {
            items = list
            notifyDataSetChanged()
        }

        inner class VH(val vb: ItemJournalBinding) : RecyclerView.ViewHolder(vb.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(ItemJournalBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val entry = items[position]
            holder.vb.journalDate.text = formatEntryDate(entry.date)
            holder.vb.journalText.text = entry.text
            holder.vb.root.setOnClickListener { showEditDialog(entry) }
        }

        private fun showEditDialog(entry: Store.Journal) {
            val view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_journal, null, false)
            val input = view.findViewById<EditText>(R.id.journalInput)
            input.setText(entry.text)
            AlertDialog.Builder(requireContext())
                .setTitle(formatEntryDate(entry.date))
                .setView(view)
                .setPositiveButton(R.string.save) { _, _ ->
                    val text = input.text.toString()
                    if (text.isNotBlank()) {
                        Store.saveJournal(entry.date, text)
                        onRefresh()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private inner class PhotoAdapter :
        RecyclerView.Adapter<PhotoAdapter.VH>() {

        var items: List<Store.Photo> = emptyList()

        fun submit(list: List<Store.Photo>) {
            items = list
            notifyDataSetChanged()
        }

        inner class VH(val vb: ItemPhotoBinding) : RecyclerView.ViewHolder(vb.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(ItemPhotoBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val photo = items[position]
            val file = File(Store.photoDir(), photo.file)
            holder.vb.photoDate.text = formatDate(photo.date)
            holder.vb.photoImage.setImageBitmap(PhotoStore.decodeScaled(file, 300))
            holder.vb.root.setOnClickListener { viewPhoto(file, photo) }
            holder.vb.root.setOnLongClickListener {
                confirmDelete(photo)
                true
            }
        }

        private fun viewPhoto(file: File, photo: Store.Photo) {
            val bmp = PhotoStore.decodeScaled(file, 1400) ?: return
            val iv = ImageView(requireContext()).apply {
                setImageBitmap(bmp)
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            val container = FrameLayoutForImage(iv)
            AlertDialog.Builder(requireContext())
                .setTitle(formatDate(photo.date))
                .setView(container)
                .setPositiveButton(R.string.cancel, null)
                .show()
        }

        private fun confirmDelete(photo: Store.Photo) {
            AlertDialog.Builder(requireContext())
                .setTitle("Delete this photo?")
                .setMessage(formatDate(photo.date))
                .setPositiveButton(R.string.delete) { _, _ ->
                    Store.deletePhoto(photo.file)
                    onRefresh()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private fun FrameLayoutForImage(iv: ImageView): android.widget.FrameLayout {
        val fl = android.widget.FrameLayout(requireContext())
        val pad = (24 * resources.displayMetrics.density).toInt()
        fl.setPadding(pad, pad, pad, pad)
        fl.addView(
            iv,
            android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        return fl
    }

    private fun formatDate(iso: String): String = try {
        LocalDate.parse(iso).format(dateFmt)
    } catch (e: Exception) {
        iso
    }

    private fun formatEntryDate(iso: String): String {
        val base = formatDate(iso)
        val day = Handbook.trainingDayOrNull(iso)
        return if (day != null) "$base · Day $day" else base
    }
}

// Small extension so TodayFragment-style day numbers work for any ISO date.
private fun com.esd.internship.diary.data.Handbook.trainingDayOrNull(iso: String): Int? = try {
    val d = java.time.LocalDate.parse(iso)
    val n = com.esd.internship.diary.data.Handbook.trainingDay(d)
    if (n > 0) n else null
} catch (e: Exception) {
    null
}
