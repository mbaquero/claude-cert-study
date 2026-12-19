# CCDV-F Exam Prep

Android app to prepare the **Claude Certified Developer – Foundations** exam (CCDV-F), built with Kotlin,
Jetpack Compose, Material 3, Room and DataStore. The study material is bundled as JSON and everything
works offline. It's an independent study aid, not affiliated with or endorsed by Anthropic.

## Content

`app/src/main/assets/content.json` is generated from the Python files in `content-src/`:

- **25 topics**, one per skill of the official exam blueprint (8 domains), each with study notes written
  from the courses of the Claude Developer learning path on the Anthropic Partner Academy
  (AI Capabilities and Limitations, AI Fluency for Builders, Claude Platform & Model Foundations,
  Claude Platform 101, Claude Code 101, Claude Code in Action, Introduction to MCP,
  Introduction to agent skills, Introduction to subagents) and the public Claude docs.
- **259 multiple-choice questions** (4 options, one correct) with an explanation for each.
  They are unofficial practice questions, not real exam items.
- **Real exam preset**: 53 questions, 120 minutes, pass mark 39/53 (≈72%, approximating the scaled
  720/1000 cut score), with questions spread across skills by their blueprint weight.

The official exam also has multiple-response items; this app only uses single-answer questions.

### Editing questions

Each `content-src/dN.py` file has `TOPICS` (notes) and `Q` (questions as
`(topic_key, question, [correct, wrong, wrong, wrong], explanation)`). The `oN.py` files override answer
options. The correct answer is always written first; the build script places it in a balanced position.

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
