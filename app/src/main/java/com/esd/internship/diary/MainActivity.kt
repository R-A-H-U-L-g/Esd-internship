package com.esd.internship.diary

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.esd.internship.diary.data.Handbook
import com.esd.internship.diary.data.Store
import com.esd.internship.diary.databinding.ActivityMainBinding
import com.esd.internship.diary.notify.Reminder
import com.esd.internship.diary.ui.DiaryFragment
import com.esd.internship.diary.ui.ExplorerFragment
import com.esd.internship.diary.ui.JourneyFragment
import com.esd.internship.diary.ui.QuestionsFragment
import com.esd.internship.diary.ui.TodayFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Handbook.load(this)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_today -> selectTab(TodayFragment(), getString(R.string.tab_today))
                R.id.nav_journey -> selectTab(JourneyFragment(), getString(R.string.tab_journey))
                R.id.nav_questions -> selectTab(QuestionsFragment(), getString(R.string.tab_questions))
                R.id.nav_diary -> selectTab(DiaryFragment(), getString(R.string.tab_diary))
                R.id.nav_explore -> selectTab(ExplorerFragment(), getString(R.string.tab_explore))
            }
            true
        }

        if (savedInstanceState == null) {
            selectTab(TodayFragment(), getString(R.string.tab_today))
        }

        Reminder.scheduleAll(this)
        maybeAskNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        // Refresh whatever tab is visible after returning from detail screens.
        supportFragmentManager.fragments.forEach { f ->
            if (f is Refreshable && f.isAdded) f.onRefresh()
        }
    }

    fun selectTab(fragment: Fragment, title: String) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
        supportActionBar?.title = title
        if (pendingCamera && fragment is DiaryFragment) {
            pendingCamera = false
            binding.container.post {
                fragment.showSourceChooser()
            }
        }
    }

    private var pendingCamera = false

    fun goToDiary(openCamera: Boolean = false) {
        if (binding.bottomNav.selectedItemId != R.id.nav_diary) {
            pendingCamera = openCamera
            binding.bottomNav.selectedItemId = R.id.nav_diary
        } else if (openCamera) {
            supportFragmentManager.fragments.filterIsInstance<DiaryFragment>().firstOrNull()
                ?.showSourceChooser()
        }
    }

    private fun maybeAskNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return
        val asked = getSharedPreferences("diary_prefs", MODE_PRIVATE)
            .getBoolean("asked_notif", false)
        if (!asked) {
            getSharedPreferences("diary_prefs", MODE_PRIVATE)
                .edit().putBoolean("asked_notif", true).apply()
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** Implemented by fragments that need to reload when the user comes back to them. */
interface Refreshable {
    fun onRefresh()
}
