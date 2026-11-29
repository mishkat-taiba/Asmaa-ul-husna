# Asma ul Husna: flashcards and widgets

An Android app for learning the 99 Names in sets of 3, 5 or 9, with home screen and lock screen widgets.

You do not need to install any developer software. GitHub builds the app for you in the cloud.

---

## Part 1: Get a test version on your phone (about 30 minutes)

### Step 1. Create a GitHub account
1. Go to **github.com** and tap **Sign up**.
2. Use the email you want linked to the app. Choose a username, for example your channel name.
3. Confirm your email.

### Step 2. Create an empty repository (the project's home)
1. Sign in, tap **+** (top right), then **New repository**.
2. Name: `asma-ul-husna`.
3. Choose **Public**. Nothing secret goes in it, Google Play needs a public link to your privacy policy, and public projects build for free.
4. Leave all the boxes unticked. Tap **Create repository**.

### Step 3. Put the project files in it
**Easiest:** send Claude the repository link and approve access when asked. Claude uploads everything for you.

**Doing it yourself (on a computer):**
1. Unzip `AsmaUlHusna.zip`.
2. On the new repository page, tap **uploading an existing file**.
3. Drag in **everything inside** the `AsmaUlHusna` folder, including the hidden `.github` folder. On a Mac, press **Cmd + Shift + .** in Finder to show hidden folders.
4. Tap **Commit changes**.

### Step 4. Let GitHub build the app
1. Open the **Actions** tab of your repository. A run called **Build app** starts by itself.
2. Wait for the green tick (about 5 minutes). A red cross means the build failed: send Claude a screenshot.
3. Tap the run. Under **Artifacts**, download **AsmaUlHusna-test-APK**.

### Step 5. Install it on your Android phone
1. Do Step 4 on your phone's browser, or send the downloaded file to your phone.
2. Open the downloaded zip, then tap `AsmaUlHusna-test.apk`.
3. If Android asks, allow your browser or Files app to **install unknown apps**, then tap **Install**.

### Step 6. Add the widgets
- **Home screen:** open the app, go to **Settings**, then tap **Add 3-name widget** (or 5 or 9). Or long-press an empty spot on the home screen, tap **Widgets**, then find **Asma ul Husna**.
- **Lock screen:** only on phones that allow app widgets there (Android 16 lock screen widgets, for example recent Pixel updates). Open the widget area on the lock screen, tap **Edit** or **Customize**, then add Asma ul Husna. Samsung limits lock screen widgets to apps it approves, so use the home screen widget there.

On the widget: **‹ ›** change the set and **Hide/Show** tests you. Tapping a name opens the app on the same set with that name's details on top. Tapping the title opens the set alone.

---

## Part 2: Publish on Google Play

### Step 7. Choose your app ID (permanent)
Pick an ID like `com.yourchannelname.asmaulhusna` (lowercase letters, numbers and dots only). Send it to Claude, or change the `applicationId` line in `app/build.gradle.kts`. It **cannot be changed** after the first upload to Play.

### Step 8. Create a Google Play developer account
1. Go to **play.google.com/console** and sign in with the Google account you will publish from (for example your channel's account).
2. Choose **Personal** account. Pay the one-time **USD 25** fee.
3. Complete identity verification (government ID). This can take a few days. Google may also ask you to verify an Android phone through the Play Console app.

### Step 9. Create your upload key
Google Play needs each upload signed with your private "upload key".
1. Ask Claude to **create your upload key**. You will receive a `.jks` file and its passwords. Keep both somewhere safe, such as a password manager.
2. In your repository, go to **Settings → Secrets and variables → Actions → New repository secret** and add these four secrets (Claude gives you the values):
   - `UPLOAD_KEYSTORE_BASE64`
   - `UPLOAD_KEYSTORE_PASSWORD`
   - `UPLOAD_KEY_ALIAS`
   - `UPLOAD_KEY_PASSWORD`
3. Go to **Actions → Build app → Run workflow**. This time there is a second artifact, **AsmaUlHusna-Play-bundle** (an `.aab` file). That is the file you upload to Google Play.

### Step 10. Create the app in Play Console
1. **Create app**. Name: `Asma ul Husna: 99 Names Cards`. Language: English. App. Free. Accept the declarations.
2. Work through the **Set up your app** checklist on the dashboard:
   - **Privacy policy:** first put your email in `PRIVACY.md`, then paste the link to that file in your repository.
   - **App access:** all functionality is available without special access.
   - **Ads:** No.
   - **Content rating:** fill in the questionnaire (Reference/Education, no violence, no user interaction).
   - **Target audience:** choose the real ages of your students. If you include children under 13, Google's family rules apply. The app collects no data, so it qualifies, but review can take longer.
   - **Data safety:** no data collected, no data shared.
   - Government, financial, health and news apps: No.
3. **Store listing:** paste the text from `store/listing.md`. Upload `store/play_icon_512.png`, `store/play_feature_graphic.png` and at least 2 phone screenshots taken from the test version.

### Step 11. Closed test with your class (required for new personal accounts)
1. **Testing → Closed testing → Create track**. Upload the `.aab` from Step 9.
2. Under **Testers**, create an email list containing at least 12 class members' Gmail addresses. Add 15 to 20 to allow for drop-outs.
3. Share the **opt-in link** with them. Each person opens it, taps **Become a tester**, and installs the app from Play.
4. They must stay opted in for **14 days in a row**.

### Step 12. Go live
1. After the 14 days, Play Console shows **Apply for production**. Answer the questions about your test.
2. Once approved, go to **Production → Create new release** and add the same (or a newer) `.aab`.
3. Submit for review. Approval usually takes a few days.

### Updating the app later
Every new upload needs a higher `versionCode` in `app/build.gradle.kts` (1, then 2, then 3...). After a change, GitHub builds a new `.aab` automatically.

---

## Part 3: Adding details and recordings

### The details screen
Tap any name (in the app or on the widget) to open its details screen. Swipe left or right for the next name. Each name has these sections:
- **Explanation**
- **Where it is from** (Qur'an verses, hadith)
- **Du'a with this name**
- **Class notes**
- **My notes**: each student types their own. They stay on that phone.

### Filling in the first four sections
They all come from one file: `app/src/main/assets/content.json`.
1. In your GitHub repository, open that file and tap the **pencil** (edit) icon.
2. Find the name by its key (for example `"key": "rahman"`) and type between the quotes. For a new line inside a field, type `\n`. Keys never change between lists, so one entry serves every list.
   The `"source"` field (shown as "Where it is from") is filled for every name from `tools/catalogue.py`, where each Qur'an reference was checked against the Qur'an text. Edit it there if you can, or edit it here.
3. Increase `"version"` at the top by 1 (1 becomes 2).
4. Tap **Commit changes**.

**Updating phones without a new release (recommended):** once the repository exists, Claude sets the file's web address in the app. Phones then download your latest notes whenever the app is opened, so weekly class notes reach everyone without publishing an update. Without this step, new notes reach students only when you publish a new version on Play.

### The introduction page
The **Intro** tab opens the first time the app is used. Its text is in the same file, under `"introduction"`: a title, then sections, each with a heading, Arabic, text and a reference. Edit it the same way.

### Video explanations
In `content.json`, paste a YouTube link into the name's `"video"` field, for example `"video": "https://youtu.be/abc123xyz00"`. Normal, short and shared links all work. The video plays on the name's page; there is also an **Open in YouTube** button. In YouTube Studio, make sure **Allow embedding** is on for each video (it is on by default). Unlisted videos work; private ones do not.

### Recitation audio
1. Put one file per name in `app/src/main/assets/audio/`, named by its key: `allah.mp3`, `rahman.mp3`, `rahim.mp3` and so on (the keys are in `content.json`). The same file then plays in every list. In GitHub: open that folder, then **Add file → Upload files**.
2. A small ▶ appears next to a name once its file exists; the Sets page gets a **Listen to this set** button. Each plays once.
3. Recordings are built into the app, so adding them needs a new release on Play (raise `versionCode`).
4. Use only recordings you made or have written permission to publish. A commercial reciter's track can get the app removed from Play.

---

## Part 4: What the app includes
- **Sets**: 3, 5 or 9 names, the same grid as the widget.
- **Cards**: flashcards, one name at a time.
- **Quiz**: Arabic → Meaning and Meaning → Arabic. Names a student keeps missing come up more often.
- **All**: the full list, with search by name, meaning, Arabic (with or without vowel marks) or number.
- **Names together**: names of Allah that come side by side in the Qur'an (for example al-Ghafur ar-Rahim, 71 times), by frequency or by theme, with every verse, plus passages with many names and descriptive phrases such as Shadid al-'Iqab. Each name's page also shows how many times it appears in the Qur'an referring to Allah, as a name and as a verb (for example al-Qabid: yaqbidu, 2:245); where it appears as neither, the page says its source is the hadith. Tapping any verse number opens the verse in Arabic with the English of Marmaduke Pickthall (1930, public domain), from `app/src/main/assets/verses.json` (made by `tools/verses_asset.py`). Sources, method and every verse counted or left out are in `docs/Asma_ul_Husna_Sources_and_Method.docx`. The data is in `app/src/main/assets/quran.json`, made by `tools/quran_study.py`, where every decision about a verse is listed for review.
- **Which list** (Settings, Study): Imam al-Tirmidhi's narration (default, 99), Imam Ibn Majah's narration (100), the Mishkat Taiba custom list (Allah, then 1 to 99), or all names from both narrations (Allah, then 124). The page **About the lists** explains the differences and the scholars' views. Its text is in `content.json` under `"lists_info"`, for a teacher to review.
- **More**: Introduction; Names by need (groups such as forgiveness, provision, protection); My progress (learned names, milestones); Settings.
- **Menu**: tap ☰ at the top left. Discover: Introduction, All names, Names by need. Learn: Study in sets, Flashcards, Quiz, My progress. Then Settings.
- **Widget settings**: each widget has its own theme, transparency, text colours, rotation and test mode. They open when you add a widget, and from the widget's long-press menu (Settings or pencil), or from Settings → Widgets in the app.
- **Details for each name**: video explanation, explanation, where it is from, du'a, class notes, my notes, a small ▶ button by the name for its recitation, and **Share** as an image.
- **Name of the day**: optional daily notification (Settings), with a name from the class range.

The "Names by need" groups are in `content.json` under `"groups"`: a title, a one-line note, the name keys, and one du'a with its source. A group shows only the names that are in the list chosen in Settings. They are a draft for your teacher to review.

---

## Part 5: Appearance (in the app's Settings)
- **Colour theme** for the app: Emerald, Classic, Desert, Ocean, Rose, Ink, Emerald Night, Midnight, Black.
- **Widget theme**: same as the app, or a different one (for example a dark theme on the lock screen).
- **Widget transparency**: background and name cards, each from 0% (wallpaper shows through) to 100%.
- **Arabic font** (in the app): Naskh (default, the Scheherazade New font; the logo uses Noto Naskh Arabic Bold), phone default, Nastaliq, Kufi. Widgets always use the phone's own Arabic font; Android does not allow other fonts in widgets.
- **Widget text colour**: separate colours for the Arabic and the other text, useful with a see-through background.
- **Text size**: S to XXL, for the app and the widgets.
- **Resizing widgets**: long-press a widget and drag its edges. When it gets small, it hides the meanings first, then the transliterations.

---

## What is in this project
- `app/src/main/java/...`: the app code (Java, no third-party libraries)
- `app/src/main/assets/content.json`: the details for each name
- `app/src/main/assets/audio/`: recitation files
- `app/src/main/res/`: widget layouts, colours and icon
- `.github/workflows/build.yml`: the cloud build
- `store/`: Play Store text and graphics
- `PRIVACY.md`: privacy policy for the store listing
- `TESTING.md`: test checklist before going public
- `app/src/test/`: automated tests. GitHub runs them before every build; if one fails, the build stops and the Actions page says which check failed (including mistakes in `content.json`)
- `licenses/`: font licences (SIL Open Font License, free to bundle)
