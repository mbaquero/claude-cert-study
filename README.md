# CCDV-F Exam Prep

Android app to prepare the **Claude Certified Developer – Foundations** exam (CCDV-F), built with Kotlin,
Jetpack Compose, Material 3, Room and DataStore. The study material is bundled as JSON and everything
works offline. It's an independent study aid, not affiliated with or endorsed by Anthropic.

## Content

`app/src/main/assets/content.json` is generated from the Python files in `content-src/`:

- **24 topics**, one per objective of the official exam guide v1.1 blueprint (8 domains), each with study notes written
  from the courses of the Claude Developer learning path on the Anthropic Partner Academy
  (AI Capabilities and Limitations, AI Fluency for Builders, Claude Platform & Model Foundations,
  Claude Platform 101, Claude Code 101, Claude Code in Action, Introduction to MCP,
  Introduction to agent skills, Introduction to subagents) and the public Claude docs.
- **392 questions** with an explanation for each: single-answer (4 options) and multiple-response
  (5 options, select two), at least one of each per topic.
  They are unofficial practice questions, not real exam items.
- **Real exam preset**: 70 questions, 120 minutes, pass mark 51/70 (≈72%, approximating the scaled
  720/1000 cut score), with questions spread across skills by their blueprint weight.

### Editing questions

Each `content-src/dN.py` file has `TOPICS` (notes) and `Q` (questions as
`(topic_key, question, [correct, wrong, wrong, wrong], explanation)`, or
`(topic_key, question, [correct, correct, wrong, wrong, wrong], explanation, 2)` for multiple response).
The `oN.py` files override answer options. The correct answer is always written first; the build script
places it in a balanced position. New questions go at the end of `d9.py`, which is loaded last, so the
answer positions (and stable keys) of existing questions don't shift.

```bash
python3 content-src/build.py app/src/main/assets/content.json
```

When the JSON changes, the app reloads the material on the next launch without touching your history.

## Features

- **Study notes**: topics grouped by exam domain, search, bookmarks, reading progress.
- **Live questions**: by topic or random, prioritising missed and unseen questions, instant feedback
  with explanation and related notes.
- **Exam mode**: real exam format or custom exams, timer, review with filters, history.
- **Progress**: accuracy by topic, strong and weak topics, most missed questions, trend.
- **Settings**: theme, text size, defaults, CSV/JSON export, reset.

## Build

Requirements: JDK 17+ and the Android SDK (platform 36). Android Studio creates `local.properties`
with `sdk.dir` when you open the project.

```bash
./gradlew :app:assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest    # unit, Robolectric and Compose tests
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The application ID is `com.mbaquero.claudecert`.

## Publishing on Google Play

Everything for the Play Console is in `store-listing/` (texts, icon, feature graphic, screenshots,
privacy policy and a checklist). See `store-listing/README.md`.
