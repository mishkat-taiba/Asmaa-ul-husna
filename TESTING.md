# Test checklist before going public

Use the test version on your own phone first, then the closed test with your class. Note the phone model and Android version for anything that goes wrong, and take a screenshot.

## 1. Basic (your phone, first build)
- [ ] App opens on the Intro page the first time, then on Sets afterwards
- [ ] Default list (al-Tirmidhi): Allah is 1, Ar-Rahman is 2, As-Sabur is 99; no Al-Ahad
- [ ] Sequence follows Tirmidhi (At-Tawwab, Al-Muntaqim, Al-'Afuww, Ar-Ra'uf, Malik al-Mulk)
- [ ] Settings, Study, Which list: switch to each of the four lists. All names, Sets, Cards, Quiz, Progress, widgets and the study range follow the list
- [ ] Mishkat Taiba custom list: Allah on His own, unnumbered, then 1 to 99 as in the handout
- [ ] Ibn Majah: 100 names; combined: Allah then 124 names
- [ ] Quiz progress and My notes for a name are still there after switching lists and back
- [ ] About the lists page opens from Settings, Study and from About
- [ ] Every name page: "Where it is from" shows a verse or hadith; empty sections show "To be added."
- [ ] Arabic vowel marks look right in every font (Settings → Arabic font)
- [ ] Sets: 3, 5 and 9 grids; ‹ › move sets; Hide/Show works
- [ ] Details: all sections show; swipe left/right moves name; My notes are kept after closing the app
- [ ] Cards: tap to reveal, swipe, shuffle

## 2. Widgets (the part most likely to need fixes)
- [ ] Add each size (3, 5, 9) from Settings and from the home screen widget list
- [ ] ‹ › and Hide/Show respond on the widget
- [ ] Tapping a name opens the same set with that name's details; Back shows the set
- [ ] Each theme, widget theme, both transparency sliders, text colours, text sizes
- [ ] Resize each widget small and large: text stays readable, nothing cut off
- [ ] Turn the phone's own font size to the largest (Settings → Display) and check again
- [ ] Next day: daily rotation moved the widget on
- [ ] Lock screen (on phones that support it)

## 3. Other phones (closed test)
Aim for a mix: at least one Samsung, one Pixel or Android One, one Xiaomi/Oppo/other, one older phone (Android 8 to 10), and one foldable or tablet if anyone has one.
- [ ] Foldable: open and close the phone on each screen; app keeps its place
- [ ] Dark mode on the phone with a light theme in the app, and the reverse

## 3b. New features
- [ ] Quiz: all four modes (listening only once recordings exist); right answers turn green, wrong red; Next and Skip
- [ ] Learned names get a ✓ in All; My progress squares fill in; a milestone message appears at 1 and 10 names learned
- [ ] Reset my progress asks first, then clears
- [ ] Search: try "raheem", "rahim", "الرحيم", "forgiving", "33"
- [ ] Names by need: each group opens; Back returns to the list; Play these names
- [ ] Dhikr counter: counts, vibrates at 33, Reset clears this visit, All time total stays
- [ ] Share: opens the share sheet; the picture looks right in WhatsApp
- [ ] Name of the day: turn on, allow notifications, set a time 2 to 3 minutes ahead; it arrives (may be up to 10 minutes late); tap opens the name; still arrives after restarting the phone
- [ ] Back button on every More page goes up one level; on the main tabs it leaves the app

## 3c. Version 1.1 changes
- [ ] ☰ menu opens and closes (tap outside or Back); every item opens the right page; Back on any page returns to Sets
- [ ] Phone set to Arabic: the app and widgets still lay out left to right
- [ ] Names per set (Settings) changes Sets and Flashcards; tapping a 3-name widget still opens 3 names
- [ ] Quiz: four types visible without scrolling; Reset quiz → new session, and → reset all progress (asks first)
- [ ] No sideways scrolling anywhere (themes, colours, fonts, card numbers)
- [ ] Video: add a YouTube link for one name in content.json; it plays on the page, full screen works, Back exits full screen; Open in YouTube works
- [ ] Shrink the 9-name widget: transliteration disappears first, Arabic and meaning stay

## 3d. Version 1.2 changes
- [ ] Menu: Discover (Introduction, All names, Names by need), Learn (Study in sets, Flashcards, Quiz, My progress), then Settings
- [ ] App reopens on the page you last used
- [ ] Introduction: swipe or Next through the pages; dots move; Begin opens Study in sets
- [ ] Flashcards: card numbers sit in neat rows and the card shows below them (the bug in the screenshot)
- [ ] Study in sets: boxes equal size with Arabic, transliteration and meaning
- [ ] Name page: tap the Arabic or the small ▶ → "Recitation coming soon" (until recordings exist); video box shows a play button
- [ ] Names by need: compact list; a group shows its du'a, then its names
- [ ] Settings: five sections (Class, Appearance, Widgets, Name of the day, About), each short
- [ ] Add a widget from the home screen: its settings screen opens with a live preview; changes apply at once
- [ ] Long-press a placed widget → Settings (or pencil) opens the same screen
- [ ] Settings → Widgets lists placed widgets, each with Settings; Edit default look changes new widgets only

## 4. Audio (once recordings are added)
- [ ] ▶ by a name plays once; ■ stops; Listen to this set plays the set once
- [ ] Keeps playing with the screen off; stops after the chosen count

## 5. Play Console
- [ ] Read the **pre-launch report** Google generates after you upload to the closed test (automatic tests on real devices)
- [ ] Fix anything marked as a crash or accessibility issue before applying for production


## 3e. Nothing moves (v1.5.1)
- [ ] Top bar stays exactly in place moving between any pages, including Settings to Appearance and Names by need to a group
- [ ] Back arrow and page title line up on every sub-page
- [ ] Study in sets: Show/Hide meanings does not move the "Names 1–9" heading or the arrows
- [ ] Flashcards: tapping to reveal does not move the Arabic
- [ ] Quiz: the four answers are the same height
- [ ] Appearance: the four font boxes are the same size; Nastaliq sits as close to its label as the others
- [ ] Introduction: Next and Begin are the same width; Begin and Skip open All names
- [ ] Names by need: the du'a's Arabic lines are not spaced too far apart, in each font

## 3f. Names together and Qur'an counts (v1.6)
- [ ] Menu, Discover: Names together opens; the heading stays fixed
- [ ] By frequency starts with Al-Ghafur ar-Rahim (71); By theme groups the pairs under six headings
- [ ] Tapping a pair shows its verses; tapping a name opens its page (or says the form is not in this list)
- [ ] Passages and Descriptions show below the pairs in both views
- [ ] A name page shows "In the Qur'an": Ar-Rahman 57, Ar-Rahim 114, Al-Ghafur 91; a long verse list opens fully on tap
- [ ] A name not in the Qur'an in its form (for example Al-Qabid) says so

## 3g. Verbs and font (v1.7)
- [ ] Al-Qabid page: "As a verb about Allah: 2 times, for example يَقْبِضُ (2:245)" and no "not found" wording
- [ ] Al-Jalil page: "Source: Its source is the hadith."
- [ ] Appearance: Naskh is Scheherazade New again and looks clearly different from Phone default; the logo stays Noto Naskh Bold

## 3h. Verses and themes (v1.8)
- [ ] Any verse number (name pages, pairs, descriptions, passages, Where it is from) opens the verse in Arabic with Pickthall's English; Close returns
- [ ] Names together, By theme: six theme cards; each opens its own list; back returns to the themes
- [ ] Passages and Descriptions open as their own pages from both views

## 3i. Right to left (v1.8.1)
- [ ] Study in sets (3 and 9): the first name of each row is on the right; a short last row fills from the right
- [ ] Widgets of 3 and 9 read the same way; the 5-name widget and list stay top to bottom
- [ ] Name of the day notification: no badge on the app icon; opening the app clears the notification (v1.8.2)

## 3j. Right-to-left sets (v1.9.1)
- [ ] Study in sets: left arrow ‹ goes to the next set, right arrow › back; swiping right gives the next set, left goes back; a swipe never opens a name
- [ ] Flashcards, name details and widgets keep left-to-right navigation
- [ ] Allah page (v1.9.2): no empty video box (says To be added.); Where it is from lists 1:1, 20:14, 59:22, 112:1; In the Quran shows 2,699 times with example verses
- [ ] Names 1 to 10 (v1.9.6): Explanation ends with "Based on al-Ghazali..."; Du'a card shows large Arabic, English, note and a tappable source; al-Muhaymin du'a says To be added.
