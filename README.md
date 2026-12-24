# ⚡ My Internship Diary — ESD Buxar (SBPDCL)

[![Build APK](https://github.com/R-A-H-U-L-g/Esd-internship/actions/workflows/build-apk.yml/badge.svg)](https://github.com/R-A-H-U-L-g/Esd-internship/actions/workflows/build-apk.yml)

A **lightweight Android app** that walks you through your 4-week vocational training at the
Electric Supply Division, Buxar — step by step, day by day. Built around your
**SBPDCL Buxar Training Handbook** (5 sites · 81 questions · safety rules · checklists).

> 24 Dec 2026 – 24 Jan 2027 · 5 sites · one visit each

## ✨ What it does

| Screen | What you get |
|---|---|
| **Today** | Auto-detects which site you should be at *today*, your mission ("Secure this"), the safety headline, progress stats, badges, quick actions, and the daily 8-point self-check (auto-resets every day) |
| **Journey** | All 5 sites with dates, key person, safety headline and live progress (questions answered + photos + secured ✓). Tap a site for the full day card (See / Ask / Safety / Say this), mark it **secured**, jump to its questions, or click a photo |
| **Questions** | All **81 handbook questions** filtered by site (or "Ask everyone"), each with *who to ask* and *what to record*. Type answers and they're saved forever. Add **your own custom questions** too |
| **Diary** | 📝 **Five-line evening journal** with a 🔥 streak counter (the habit that writes your report for you) · 📷 **My Visits** photo gallery — click a photo during any physical visit and it's saved for future |

**Daily reminders (local, offline):** 8:30 AM — today's site + safety rule · 9:00 PM — journal time + streak.

**Interesting features that make it stick:** journal streak, achievement badges (first photo, 3-day streak, all sites secured…), auto "today's mission", site-secured celebration, per-site photo counts.

## 📲 Build the APK (no Android Studio needed)

The APK is built **directly by GitHub Actions**:

1. Open the repo on GitHub → **Actions** tab
2. Select **Build APK** (runs automatically on every push to `main`)
3. Click **Run workflow** to build on any branch manually
4. When the run finishes green → open the run → **Artifacts** → download `MyInternshipDiary-debug-apk`
5. Install the `.apk` on your phone (allow "install from unknown sources")

## 🗂 The data is yours

All content lives in **one file**: [`app/src/main/assets/handbook.json`](app/src/main/assets/handbook.json)

- Edit it (or replace it with a new JSON/PDF-converted JSON) and push — the next build picks it up
- The app reads: `sites`, `day_cards`, `question_index` (81 Qs), `glossary`, `checklists`
- Your personal data (answers, journal, photos, progress) is stored **on your phone only** — no internet needed, ever

## 🛠 Tech (deliberately boring & light)

- Kotlin + XML layouts, single-activity + 4 fragments, Material Components
- No database — user state is one small JSON file; photos are plain files in app storage
- Offline-first: handbook ships in `assets/`, notifications are local `AlarmManager` reminders
- minSdk 26 · targetSdk 35 · AGP 8.7.3 · Gradle 8.9 · JDK 17

## 📁 Structure

```
app/src/main/assets/handbook.json   ← your handbook (edit & push)
app/src/main/java/.../data/         ← Handbook parser + Store (your state)
app/src/main/java/.../ui/           ← Today / Journey / Questions / Diary + detail screens
app/src/main/java/.../notify/       ← daily reminder receiver
.github/workflows/build-apk.yml     ← auto APK build on push
```

Stay safe out there: *never cross the fence, never enter a consumer's premises, never photograph consumer data.* 🪖
