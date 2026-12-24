package com.esd.internship.diary.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.esd.internship.diary.R
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.ActivitySiteDetailBinding
import com.esd.internship.diary.databinding.ItemFieldBinding
import com.esd.internship.diary.util.PhotoStore
import java.io.File

class SiteDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySiteDetailBinding
    private var siteIndex = 0

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val path = Store.pendingPhotoPath()
            Store.setPendingPhotoPath(null)
            if (result.resultCode == Activity.RESULT_OK && path != null) {
                val file = File(path)
                if (file.exists() && file.length() > 1000) {
                    Store.addPhoto(file.name)
                } else {
                    file.delete()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Handbook.load(this)

        binding = ActivitySiteDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        siteIndex = intent.getIntExtra(EXTRA_SITE, 0)
        val site = Handbook.sites.getOrElse(siteIndex) { Handbook.sites.first() }

        binding.toolbar.title = "Site ${site.number} · ${site.shortTitle}"
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.detailBadge.text = site.number.toString()
        binding.detailTitle.text = "${site.shortTitle} — ${site.description}"
        binding.detailDates.text = site.dates
        binding.detailKeyPerson.text =
            "${getString(R.string.key_person)}: ${site.keyPerson}"

        // Day-card fields (Secure this / See / Ask / Safety / Say this)
        binding.fieldsContainer.removeAllViews()
        site.fields.forEach { field ->
            val vb = ItemFieldBinding.inflate(
                LayoutInflater.from(this), binding.fieldsContainer, false
            )
            vb.fieldLabel.text = field.label
            vb.fieldValue.text = field.value
            binding.fieldsContainer.addView(vb.root)
        }

        binding.btnSecure.setOnClickListener { toggleSecured(site.index) }
        binding.btnCamera.setOnClickListener { openCamera() }

        renderQuestions(site.index)
        updateSecureButton(site.index)
    }

    private fun renderQuestions(index: Int) {
        val qs = Handbook.questionsForSite(index)
        binding.questionsHeader.text = getString(R.string.questions_for_site, qs.size)
        binding.questionsHeader.visibility =
            if (qs.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE

        val adapter = QuestionAdapter(qs.map { Row.QuestionItem(it) }) { row ->
            if (row is Row.QuestionItem) {
                startActivity(AnswerActivity.intentForQuestion(this, row.q.no))
            }
        }
        binding.siteQuestions.layoutManager = LinearLayoutManager(this)
        binding.siteQuestions.isNestedScrollingEnabled = false
        binding.siteQuestions.adapter = adapter
    }

    private fun updateSecureButton(index: Int) {
        if (Store.isSiteDone(index)) {
            binding.btnSecure.setText(R.string.secured)
        } else {
            binding.btnSecure.setText(R.string.mark_secured)
        }
    }

    private fun toggleSecured(index: Int) {
        val site = Handbook.sites[index]
        if (Store.isSiteDone(index)) {
            Store.setSiteDone(index, false)
        } else {
            Store.setSiteDone(index, true)
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.secured_dialog_title, site.number))
                .setMessage(getString(R.string.secured_dialog_msg, site.secureThis))
                .setPositiveButton("Nice!", null)
                .show()
        }
        updateSecureButton(index)
    }

    private fun openCamera() {
        val file = PhotoStore.newFile(this)
        Store.setPendingPhotoPath(file.absolutePath)
        val uri = PhotoStore.uriFor(this, file)
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            .putExtra(MediaStore.EXTRA_OUTPUT, uri)
            .addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        packageManager.queryIntentActivities(
            intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
        ).forEach { info ->
            grantUriPermission(
                info.activityInfo.packageName, uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        cameraLauncher.launch(intent)
    }

    companion object {
        private const val EXTRA_SITE = "site_index"

        private fun intentFor(context: Context, index: Int): Intent =
            Intent(context, SiteDetailActivity::class.java).putExtra(EXTRA_SITE, index)

        fun start(context: Context, index: Int) {
            context.startActivity(intentFor(context, index))
        }
    }
}
