# Google Play listing kit

Everything needed to fill in the Play Console for **CCDV-F Exam Prep** (`com.mbaquero.claudecert`).
The layout of `en-US/` follows the fastlane `supply` convention, so it can also be uploaded with
`fastlane supply` if you ever automate it.

| Play Console field | File | Limit |
|---|---|---|
| App name | `en-US/title.txt` | 30 chars |
| Short description | `en-US/short_description.txt` | 80 chars |
| Full description | `en-US/full_description.txt` | 4,000 chars |
| Release notes (v1) | `en-US/changelogs/1.txt` | 500 chars |
| App icon | `en-US/images/icon.png` | 512 × 512 PNG |
| Feature graphic | `en-US/images/featureGraphic.png` | 1024 × 500 PNG |
| Phone screenshots | `en-US/images/phoneScreenshots/*.png` | 1080 × 1920, 2–8 |
| Privacy policy | `../PRIVACY.md` (project root; must be published at a public URL) | |
| App bundle | `release/app-release.aab` | signed with your upload key |

Sources: `icon.svg` (icon) and `feature-graphic.html` (open in Chrome at 1024 × 500 and take a
screenshot to regenerate the feature graphic).

## Regenerating the screenshots

They're rendered from the real app with Robolectric, no emulator needed:

```bash
gradlew :app:testDebugUnitTest -PstoreScreenshots --tests "*StoreScreenshotTest*"
```

## Building the app bundle

1. Create an upload key once (keep the file and passwords safe and out of the repo):
   `keytool -genkeypair -v -keystore claudecert-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`
2. Add to `%USERPROFILE%\.gradle\gradle.properties` (never to the project):
   ```
   CLAUDECERT_UPLOAD_STORE_FILE=C:/path/to/claudecert-upload.jks
   CLAUDECERT_UPLOAD_STORE_PASSWORD=...
   CLAUDECERT_UPLOAD_KEY_ALIAS=upload
   CLAUDECERT_UPLOAD_KEY_PASSWORD=...
   ```
3. `gradlew :app:bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`
   (copy it to `store-listing/release/`). Raise `versionCode` in `app/build.gradle.kts` for every upload.

Use Play App Signing (the default): Google keeps the app signing key, and you only upload with the upload key.

## Answers for the Play Console forms

- **Category**: Education. **Tags**: exam prep, study.
- **Contains ads**: No. **In-app purchases**: No.
- **App access**: all functionality is available without special access or login.
- **Target audience**: 18 and over (professional certification prep). Not designed for children.
- **Content rating (IARC questionnaire)**: reference app category "Reference, News, or Educational";
  answer No to violence, sexuality, language, controlled substances, gambling, user interaction,
  sharing of location and personal data. Expected rating: Everyone / PEGI 3.
- **Data safety**: the app collects no data and shares no data; no permissions are requested
  (not even Internet). Data is not encrypted in transit because nothing is transmitted;
  users can delete data with "Reset progress" or by uninstalling.
- **News app**: No. **Government app**: No. **Financial features**: None. **Health**: None.

## Trademark note

The listing avoids using "Claude" in the app name and states that the app isn't affiliated with or
endorsed by Anthropic, because Google Play rejects apps that could be mistaken for an official
product of another company. Don't use Anthropic's logo in the icon or screenshots.
