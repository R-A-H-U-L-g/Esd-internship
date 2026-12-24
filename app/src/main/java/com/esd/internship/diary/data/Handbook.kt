package com.esd.internship.diary.data

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.time.Month
import java.util.Locale

data class HandbookField(val label: String, val value: String)

data class SiteDay(
    val index: Int,
    val number: Int,
    val shortTitle: String,
    val description: String,
    val dates: String,
    val secureThis: String,
    val keyPerson: String,
    val safetyHeadline: String,
    val fields: List<HandbookField>,
    val start: LocalDate?,
    val end: LocalDate?
)

data class Q(
    val no: Int,
    val text: String,
    val askPerson: String,
    val record: String,
    val siteIndex: Int
)

data class GlossaryItem(val term: String, val meaning: String)

object Handbook {

    var title: String = ""
    var subtitle: String = ""
    var sites: List<SiteDay> = emptyList()
    var questions: List<Q> = emptyList()
    var glossary: List<GlossaryItem> = emptyList()
    var carryList: List<String> = emptyList()
    var dailyCheck: List<String> = emptyList()
    var finalCheck: List<String> = emptyList()
    var ritualFields: List<HandbookField> = emptyList()

    @Volatile
    private var loaded = false

    private fun clean(s: String): String =
        s.replace("**", "").replace("_", "").trim()

    fun load(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val json = context.assets.open("handbook.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            parse(JSONObject(json))
            loaded = true
        }
    }

    private fun parse(root: JSONObject) {
        title = root.optString("title")
        subtitle = root.optString("subtitle")

        val sitesArr = root.optJSONArray("sites") ?: org.json.JSONArray()
        val dayCards = root.optJSONArray("day_cards") ?: org.json.JSONArray()

        sites = (0 until sitesArr.length()).map { i ->
            val s = sitesArr.getJSONObject(i)
            val card = dayCards.optJSONObject(i) ?: JSONObject()

            val rawSite = s.optString("site")
            val boldMatch = Regex("""^\*\*(.+?)\*\*\s*(.*)$""").find(rawSite)
            val head = boldMatch?.groupValues?.get(1) ?: clean(rawSite)
            val rest = boldMatch?.groupValues?.get(2) ?: ""
            val number = Regex("""^(\d+)""").find(head)?.groupValues?.get(1)?.toIntOrNull() ?: (i + 1)
            val shortTitle = clean(Regex("""^\d+\s*[·\-]\s*(.+)$""").replace(head) { it.groupValues[1] })
                .ifEmpty { clean(head) }

            val dates = s.optString("dates")
            val (start, end) = parseRange(dates)

            val fieldsArr = card.optJSONArray("fields") ?: org.json.JSONArray()
            val fields = (0 until fieldsArr.length()).map { j ->
                val f = fieldsArr.getJSONObject(j)
                HandbookField(clean(f.optString("label")), clean(f.optString("value")))
            }

            SiteDay(
                index = i,
                number = number,
                shortTitle = shortTitle,
                description = clean(rest),
                dates = dates,
                secureThis = clean(s.optString("secure_this")),
                keyPerson = clean(s.optString("key_person")),
                safetyHeadline = clean(s.optString("safety_headline")),
                fields = fields,
                start = start,
                end = end
            )
        }

        // Five-ask ritual is day_cards[5]
        val ritualCard = dayCards.optJSONObject(5)
        ritualFields = if (ritualCard != null) {
            val arr = ritualCard.optJSONArray("fields") ?: org.json.JSONArray()
            (0 until arr.length()).map { j ->
                val f = arr.getJSONObject(j)
                HandbookField(clean(f.optString("label")), clean(f.optString("value")))
            }.filter { it.value.isNotBlank() && !it.value.startsWith("====") }
        } else emptyList()

        val qi = root.optJSONArray("question_index") ?: org.json.JSONArray()
        questions = (0 until qi.length()).map { i ->
            val o = qi.getJSONObject(i)
            val section = o.optString("section")
            val siteIdx = when {
                section.contains("Site 1") -> 0
                section.contains("Site 2") -> 1
                section.contains("Site 3") -> 2
                section.contains("Site 4") -> 3
                section.contains("Site 5") -> 4
                else -> -1
            }
            Q(
                no = o.optInt("no"),
                text = clean(o.optString("question")),
                askPerson = clean(o.optString("ask_person")),
                record = clean(o.optString("record")),
                siteIndex = siteIdx
            )
        }

        val gl = root.optJSONArray("glossary") ?: org.json.JSONArray()
        glossary = (0 until gl.length()).map { i ->
            val o = gl.getJSONObject(i)
            GlossaryItem(clean(o.optString("term")), clean(o.optString("meaning")))
        }

        val cl = root.optJSONObject("checklists") ?: JSONObject()
        carryList = stringList(cl.optJSONArray("carry_list"))
        dailyCheck = stringList(cl.optJSONArray("daily_self_check"))
        finalCheck = stringList(cl.optJSONArray("before_submission"))
    }

    private fun stringList(arr: org.json.JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { clean(arr.optString(it)) }.filter { it.isNotBlank() }
    }

    private fun parseRange(dates: String): Pair<LocalDate?, LocalDate?> {
        val m = Regex("""(\d{1,2})\s*[–\-]\s*(\d{1,2})\s+([A-Za-z]+)\s+(\d{4})""").find(dates)
            ?: return null to null
        val d1 = m.groupValues[1].toIntOrNull() ?: return null to null
        val d2 = m.groupValues[2].toIntOrNull() ?: return null to null
        val month = try {
            Month.valueOf(m.groupValues[3].uppercase(Locale.ROOT))
        } catch (e: IllegalArgumentException) {
            return null to null
        }
        val year = m.groupValues[4].toIntOrNull() ?: return null to null
        return try {
            LocalDate.of(year, month, d1) to LocalDate.of(year, month, d2)
        } catch (e: Exception) {
            null to null
        }
    }

    /** Index of the site that covers [date], or -1. */
    fun siteIndexFor(date: LocalDate): Int {
        sites.forEach { s ->
            val st = s.start ?: return@forEach
            val en = s.end ?: st
            if (!date.isBefore(st) && !date.isAfter(en)) return s.index
        }
        return -1
    }

    /** 1-based day number inside the whole training, or -1 if outside. */
    fun trainingDay(date: LocalDate): Int {
        val first = sites.firstOrNull()?.start ?: return -1
        val last = sites.lastOrNull()?.end ?: first
        if (date.isBefore(first) || date.isAfter(last)) return -1
        return java.time.temporal.ChronoUnit.DAYS.between(first, date).toInt() + 1
    }

    fun totalDays(): Int {
        val first = sites.firstOrNull()?.start ?: return 0
        val last = sites.lastOrNull()?.end ?: return 0
        return java.time.temporal.ChronoUnit.DAYS.between(first, last).toInt() + 1
    }

    fun questionsForSite(siteIndex: Int): List<Q> = questions.filter { it.siteIndex == siteIndex }

    fun sitePhotoRange(site: SiteDay): Pair<LocalDate?, LocalDate?> = site.start to site.end
}
