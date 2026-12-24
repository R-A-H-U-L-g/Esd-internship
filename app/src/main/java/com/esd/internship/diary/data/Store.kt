package com.esd.internship.diary.data

import android.content.Context
import android.content.Context.MODE_PRIVATE
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * All user-entered state, persisted as a single JSON file in app-private storage.
 * Lightweight on purpose: no database, no extra dependencies.
 */
object Store {

    data class Photo(val file: String, val date: String, val caption: String)
    data class CustomQa(val id: Int, val q: String, val a: String, val date: String)
    data class Journal(val date: String, val text: String)

    private const val FILE_NAME = "user_state.json"

    val siteDone = mutableSetOf<Int>()
    val checklist = mutableMapOf<String, Boolean>()
    val answers = mutableMapOf<Int, String>()
    val customs = mutableListOf<CustomQa>()
    val journal = mutableListOf<Journal>()
    val photos = mutableListOf<Photo>()

    private var nextCustomId = 1
    private var pendingPhoto: String? = null
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        load()
    }

    private fun prefs() = appContext!!.getSharedPreferences("diary_prefs", MODE_PRIVATE)

    // ---------- persistence ----------

    private fun load() {
        val file = java.io.File(appContext!!.filesDir, FILE_NAME)
        if (!file.exists()) return
        try {
            val root = JSONObject(file.readText())

            val sd = root.optJSONArray("siteDone") ?: JSONArray()
            siteDone.clear()
            for (i in 0 until sd.length()) siteDone.add(sd.getInt(i))

            val cl = root.optJSONObject("checklist") ?: JSONObject()
            checklist.clear()
            val keys = cl.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                checklist[k] = cl.getBoolean(k)
            }

            val an = root.optJSONObject("answers") ?: JSONObject()
            answers.clear()
            val anKeys = an.keys()
            while (anKeys.hasNext()) {
                val k = anKeys.next()
                answers[k.toInt()] = an.getString(k)
            }

            customs.clear()
            val cq = root.optJSONArray("customs") ?: JSONArray()
            for (i in 0 until cq.length()) {
                val o = cq.getJSONObject(i)
                customs.add(
                    CustomQa(
                        o.optInt("id"),
                        o.optString("q"),
                        o.optString("a"),
                        o.optString("date")
                    )
                )
            }
            nextCustomId = (customs.maxOfOrNull { it.id } ?: 0) + 1

            journal.clear()
            val jr = root.optJSONArray("journal") ?: JSONArray()
            for (i in 0 until jr.length()) {
                val o = jr.getJSONObject(i)
                journal.add(Journal(o.optString("date"), o.optString("text")))
            }

            photos.clear()
            val ph = root.optJSONArray("photos") ?: JSONArray()
            for (i in 0 until ph.length()) {
                val o = ph.getJSONObject(i)
                photos.add(Photo(o.optString("file"), o.optString("date"), o.optString("caption")))
            }
        } catch (e: Exception) {
            // Corrupt state should never crash the app; start clean.
        }
        resetDailyChecklistIfNeeded()
    }

    private fun save() {
        try {
            val root = JSONObject()
            root.put("siteDone", JSONArray(siteDone.toList()))
            val cl = JSONObject()
            checklist.forEach { (k, v) -> cl.put(k, v) }
            root.put("checklist", cl)
            val an = JSONObject()
            answers.forEach { (k, v) -> an.put(k.toString(), v) }
            root.put("answers", an)
            val cq = JSONArray()
            customs.forEach { c ->
                cq.put(
                    JSONObject()
                        .put("id", c.id).put("q", c.q).put("a", c.a).put("date", c.date)
                )
            }
            root.put("customs", cq)
            val jr = JSONArray()
            journal.forEach { j -> jr.put(JSONObject().put("date", j.date).put("text", j.text)) }
            root.put("journal", jr)
            val ph = JSONArray()
            photos.forEach { p ->
                ph.put(
                    JSONObject()
                        .put("file", p.file).put("date", p.date).put("caption", p.caption)
                )
            }
            root.put("photos", ph)
            java.io.File(appContext!!.filesDir, FILE_NAME).writeText(root.toString())
        } catch (e: Exception) {
            // Best effort.
        }
    }

    // ---------- sites ----------

    fun isSiteDone(index: Int) = siteDone.contains(index)

    fun setSiteDone(index: Int, done: Boolean): Boolean {
        val changed = if (done) siteDone.add(index) else siteDone.remove(index)
        if (changed) save()
        return changed
    }

    // ---------- questions ----------

    fun answerFor(no: Int): String? = answers[no]

    fun isAnswered(no: Int) = answers.containsKey(no)

    fun setAnswer(no: Int, text: String) {
        if (text.isBlank()) answers.remove(no) else answers[no] = text
        save()
    }

    fun answeredCount(): Int = answers.size

    // ---------- custom Q&A ----------

    fun addCustom(q: String, a: String): CustomQa {
        val item = CustomQa(nextCustomId++, q.trim(), a.trim(), LocalDate.now().toString())
        customs.add(item)
        save()
        return item
    }

    fun updateCustom(id: Int, q: String, a: String) {
        val idx = customs.indexOfFirst { it.id == id }
        if (idx >= 0) {
            customs[idx] = CustomQa(id, q.trim(), a.trim(), customs[idx].date)
            save()
        }
    }

    fun deleteCustom(id: Int) {
        customs.removeAll { it.id == id }
        save()
    }

    fun custom(id: Int): CustomQa? = customs.firstOrNull { it.id == id }

    // ---------- journal ----------

    fun journalFor(date: String): Journal? = journal.firstOrNull { it.date == date }

    fun saveJournal(date: String, text: String) {
        val idx = journal.indexOfFirst { it.date == date }
        val entry = Journal(date, text.trim())
        if (idx >= 0) journal[idx] = entry else journal.add(entry)
        journal.sortByDescending { it.date }
        save()
    }

    fun currentStreak(): Int {
        val dates = journal.map { it.date }.toHashSet()
        if (dates.isEmpty()) return 0
        var day = LocalDate.now()
        if (!dates.contains(day.toString())) day = day.minusDays(1)
        var streak = 0
        while (dates.contains(day.toString())) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }

    // ---------- photos ----------

    fun addPhoto(fileName: String, caption: String = "") {
        if (photos.any { it.file == fileName }) return
        photos.add(0, Photo(fileName, LocalDate.now().toString(), caption))
        save()
    }

    fun deletePhoto(fileName: String) {
        photos.removeAll { it.file == fileName }
        val f = java.io.File(photoDir(), fileName)
        if (f.exists()) f.delete()
        save()
    }

    fun photoDir(): java.io.File =
        java.io.File(appContext!!.filesDir, "visits").apply { if (!exists()) mkdirs() }

    fun pendingPhotoPath(): String? = prefs().getString("pending_photo", null)

    fun setPendingPhotoPath(path: String?) {
        val e = prefs().edit()
        if (path == null) e.remove("pending_photo") else e.putString("pending_photo", path)
        e.apply()
    }

    // ---------- checklists ----------

    private fun dailyKey(i: Int) = "d:$i"

    private fun resetDailyChecklistIfNeeded() {
        val today = LocalDate.now().toString()
        val stored = prefs().getString("daily_date", null)
        if (stored != today) {
            checklist.keys.filter { it.startsWith("d:") }.forEach { checklist.remove(it) }
            prefs().edit().putString("daily_date", today).apply()
            save()
        }
    }

    fun isChecked(group: String, index: Int): Boolean {
        if (group == "d") resetDailyChecklistIfNeeded()
        return checklist["$group:$index"] == true
    }

    fun setChecked(group: String, index: Int, checked: Boolean) {
        if (checked) checklist["$group:$index"] = true else checklist.remove("$group:$index")
        save()
    }
}
