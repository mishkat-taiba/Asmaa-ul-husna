# Review: black box, grey box, white box (version 1.4)

What each level means here:
- **Black box**: judging the app only as a user sees it, without looking at the code.
- **Grey box**: knowing how the app is built (what it stores, what it downloads, how widgets update) and testing the edges of that.
- **White box**: reading the code and running automated checks on it.

Status: **Fixed** in 1.4, **Open** (needs a decision or later work), or **Watch** (needs testing on real phones).

## 1. Black box (user experience)

| # | Finding | Status |
|---|---|---|
| B1 | Top-right star looked like a settings button | Fixed: it is now the real Settings button (gear) |
| B2 | Introduction had no Skip after the first page | Fixed: Skip on every page, with "2 of 6" progress |
| B3 | Name pages showed four "To be added." boxes, which looks unfinished | Fixed: empty sections are hidden until content exists |
| B4 | Numbers and Arabic sat at different heights from box to box in Study in sets | Fixed: every line has a fixed height from the top |
| B5 | "Hide" did not say what it hides | Fixed: "Hide meanings" / "Show meanings" |
| B6 | Flashcards always needed a tap to see the meaning | Fixed: "Always show meaning" option |
| B7 | Quiz question too close to the Arabic; quiz types tested Arabic reading and listening, not the Names | Fixed: more space; only Arabic → Meaning and Meaning → Arabic |
| B8 | Play symbol could appear as a coloured emoji on some phones | Fixed: drawn as an icon, always red |
| B9 | Several buttons were smaller than the recommended touch size (about 44 to 48 dp) | Fixed: minimum 44 dp |
| B10 | Wording assumed a class and a handout | Fixed: general wording ("study range", "Notes") |
| B11 | Dhikr counter had no clear purpose | Removed |
| B12 | The app does not follow the phone's dark mode; dark themes must be chosen by hand | Open: add "Follow phone" to Colour theme |
| B13 | No way to add a widget from the introduction, where new users would see it | Open: optional last intro page "Put the Names on your home screen" |
| B14 | Recitation and video show "coming soon" everywhere until content arrives | Open: depends on recordings and video links |

## 2. Grey box (how it behaves at the edges)

| # | Finding | Status |
|---|---|---|
| G1 | Recitation did not ask other apps to pause, and kept playing over a phone call | Fixed: requests audio focus; stops if a call or another app takes over |
| G2 | With the phone's own font size at maximum, set boxes could clip text | Fixed: boxes grow with both the app's and the phone's text size |
| G3 | Privacy text said notes "stay on this phone", but Android's own backup can copy them to the user's Google account | Fixed: wording corrected |
| G4 | Downloaded notes: a broken file on GitHub is ignored and the last good copy kept; a missing "version" increase means phones keep the old copy | By design: always raise "version" |
| G5 | Older versions stored widget and study positions that could fall between sets | Fixed in 1.3: positions snap to whole sets |
| G6 | Font setting changed from Amiri to Scheherazade | Fixed: stored under a new setting, so everyone starts on Scheherazade |
| G7 | YouTube may refuse to play inside apps (error 153) | Watch: "Open in YouTube" is always there as a fallback |
| G8 | "Name of the day" uses an inexact alarm; battery saving can delay it by more than 10 minutes on some brands | Watch: acceptable for a daily reminder |
| G9 | Widget settings from the widget's long-press menu depend on the phone's home screen (Android 12+) | Watch: Settings → Widgets in the app always works |
| G10 | Rotating the phone mid-quiz starts a new question | Open, minor |

## 3. White box (code)

| # | Check | Result |
|---|---|---|
| W1 | Automated tests: list order and contents, set arithmetic (no looping, short last set), quiz options never duplicate a shared meaning, progress levels, search, milestones, video links, and the notes file | 27 pass; run by GitHub before every build |
| W2 | Compiled against Android 16 with all warnings on | No warnings in app code |
| W3 | Compiled against Android 9 to find newer-only features | Every one is behind a version check |
| W4 | Widget calls allowed in widgets (colour, transparency, line count) | Confirmed against Android's own library |
| W5 | Every colour, layout, font and icon the code refers to exists; manifest components exist | Pass |
| W6 | Shared images: other apps can read only the shared picture files | Pass |
| W7 | Notification receiver: other apps cannot trigger a notification | Pass |
| W8 | Android lint (Google's code checker) | Added: report saved with every build ("lint-report") |
| W9 | MainActivity holds most screens in one large file | Open: split into one file per screen before adding much more |
| W10 | The video thumbnail download can finish after leaving the page | Open, harmless |

## What only real phones can confirm
The look of every screen at each text size, widgets on Samsung and Xiaomi home screens, lock screen widgets, notification timing, YouTube playback, and sharing to WhatsApp. TESTING.md has the checklist.
