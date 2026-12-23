package com.hameduddin.asmaulhusna;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The app's language. In Arabic mode every screen reads right to left, English text (transliteration,
 * meanings, translations) is left out, and the interface text below is shown in Arabic.
 * t() looks up the whole text first; text built from pieces ("Set 3 of 12") is translated piece by piece.
 */
public final class L {
    private L() { }

    /** True when the app is in Arabic. Set from Prefs whenever a screen or widget is drawn. */
    public static boolean ar;

    /** View.LAYOUT_DIRECTION_RTL (1) in Arabic, else LAYOUT_DIRECTION_LTR (0). Plain numbers keep this class free of Android. */
    public static int dir() { return ar ? 1 : 0; }

    private static final Map<String, String> M = new HashMap<>();
    private static final List<String> PIECES = new ArrayList<>();

    private static void a(String en, String arabic) { M.put(en, arabic); }

    public static String t(String s) {
        if (!ar || s == null || s.isEmpty()) return s;
        String v = M.get(s);
        if (v != null) return v;
        String out = s;
        for (String k : PIECES) if (out.contains(k)) out = out.replace(k, M.get(k));
        return fix(out);
    }

    /** Arabic counting: 3 to 10 take the plural (أسماء), 11 and above the singular (اسمًا). */
    private static final Pattern COUNT = Pattern.compile("(\\d[\\d,]*) (اسمًا|مرة|آية|زوجًا)");

    private static String fix(String s) {
        Matcher m = COUNT.matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            long n;
            try { n = Long.parseLong(m.group(1).replace(",", "")); } catch (Exception e) { n = 11; }
            String w = m.group(2);
            long r = n % 100;
            if (r >= 3 && r <= 10) {
                switch (w) {
                    case "اسمًا": w = "أسماء"; break;
                    case "مرة": w = "مرات"; break;
                    case "آية": w = "آيات"; break;
                    default: w = "أزواج"; break;
                }
            } else if (n == 1 || n == 2 || r == 0 || (n > 100 && r <= 2)) {
                switch (w) {
                    case "اسمًا": w = "اسم"; break;
                    case "زوجًا": w = "زوج"; break;
                    default: break;
                }
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) + " " + w));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    static {
        // Menu and page titles
        a("Introduction", "المقدمة");
        a("All names", "كل الأسماء");
        a("Names by need", "الأسماء بحسب الحاجة");
        a("Names together", "أسماء مقترنة");
        a("Study in sets", "الدراسة في مجموعات");
        a("Flashcards", "البطاقات");
        a("Quiz", "الاختبار");
        a("Recite", "التسميع");
        a("My progress", "تقدّمي");
        a("Settings", "الإعدادات");
        a("DISCOVER", "اكتشف");
        a("LEARN", "تعلّم");
        a("Study", "الدراسة");
        a("Appearance", "المظهر");
        a("Widgets", "الأدوات");
        a("Name of the day", "اسم اليوم");
        a("About", "عن التطبيق");
        a("About the lists", "عن القوائم");
        a("Menu", "القائمة");
        a("Back", "رجوع");
        a("‹ Back", "رجوع");
        a("Asma ul Husna", "أسماء الله الحسنى");

        // Introduction
        a("Skip", "تخطَّ");
        a("Swipe to begin", "اسحب للبدء");
        a("Begin", "ابدأ");
        a("Next ›", "التالي");
        a("‹ Prev", "السابق");
        a("The Most Beautiful Names of Allah", "أسماء الله الحسنى");

        // Sets
        a("Show meanings", "إظهار الأسماء");
        a("Hide meanings", "إخفاء الأسماء");
        a("Tap a name for its details  ·  swipe right for the next set", "اضغط على الاسم لتفاصيله  ·  اسحب يمينًا للمجموعة التالية");
        a("Listen to this set", "استمع إلى هذه المجموعة");
        a("Listen to these names", "استمع إلى هذه الأسماء");
        a("Stop", "إيقاف");

        // Flashcards
        a("‹ Set", "المجموعة السابقة");
        a("Set ›", "المجموعة التالية");
        a("Tap to reveal", "اضغط للإظهار");
        a("Always show meaning", "إظهار الاسم دائمًا");
        a("Tap to reveal  ·  swipe for next", "اضغط لإظهار الاسم  ·  اسحب للتالي");
        a("Shuffle", "خلط");
        a("In order", "بالترتيب");
        a("Open details for this name", "تفاصيل هذا الاسم");

        // All names
        a("Search: name, meaning, Arabic or number", "ابحث بالاسم أو الرقم");
        a("No names match.", "لا توجد أسماء مطابقة.");
        a("). Change it in Settings, Study. ✓ = learned in the quiz.",
                "). يمكن تغييرها من الإعدادات، الدراسة. ✓ = سُمِّع صحيحًا.");

        // Names by need
        a("Call upon Him by them (7:180). Choose what you are asking for.", "﴿فَادْعُوهُ بِهَا﴾ (7:180). اختر ما تسأل الله إياه.");
        a("No groups added yet.", "لم تُضف مجموعات بعد.");
        a("This group is no longer available.", "هذه المجموعة لم تعد متاحة.");
        a("Du'a", "الدعاء");
        a("Names", "الأسماء");

        // Names together
        a("Names of Allah that come side by side in the Qur'an, counted where both refer to Allah. Tap a verse number to read the verse.",
                "أسماء الله التي جاءت مقترنة في القرآن، وقد عُدّت حيث يعود الاسمان إلى الله. اضغط على رقم الآية لقراءتها.");
        a("By frequency", "بحسب التكرار");
        a("By theme", "بحسب الموضوع");
        a("To be added.", "سيضاف لاحقًا.");
        a("Themes", "الموضوعات");
        a("Pairs, most frequent first", "الأزواج، الأكثر تكرارًا أولًا");
        a("More", "المزيد");
        a("Passages with many names", "آيات جمعت أسماء كثيرة");
        a("Descriptions", "أوصاف مضافة");
        a("Phrases such as Rabb al-'Alamin and Shadid al-'Iqab", "مثل رب العالمين وشديد العقاب");
        a("Found by a search of the Qur'an text, with each verse checked. Printed indexes may count one or two differently.",
                "استُخرجت بالبحث في نص القرآن مع مراجعة كل آية. قد تختلف الفهارس المطبوعة في موضع أو موضعين.");
        a("Phrases that describe Allah by joining a name to another word. Tap a verse number to read the verse.",
                "عبارات وُصف الله بها بإضافة اسم إلى كلمة أخرى. اضغط على رقم الآية لقراءتها.");
        a("Includes a form found in the Qur'an, not in this list", "فيه صيغة واردة في القرآن وليست في هذه القائمة");
        a("Form found in the Qur'an, not in this list", "صيغة واردة في القرآن وليست في هذه القائمة");
        a("This pair is no longer available.", "هذا الزوج لم يعد متاحًا.");
        a("Verses", "الآيات");
        a("Mercy and forgiveness", "الرحمة والمغفرة");
        a("Knowledge and wisdom", "العلم والحكمة");
        a("Might and power", "العزة والقدرة");
        a("Hearing and seeing", "السمع والبصر");
        a("Praise and generosity", "الحمد والكرم");
        a("Majesty and sovereignty", "الجلال والملك");
        a("Other pairs", "أزواج أخرى");
        a("59:22–24, 57:3, 62:1, Ayat al-Kursi, al-Ikhlas", "الحشر 22–24، الحديد 3، الجمعة 1، آية الكرسي، الإخلاص");

        // Progress
        a("Each square is a name: empty = new, light = practising, full = learned.",
                "كل مربع اسم: فارغ = جديد، فاتح = قيد التعلّم، ممتلئ = محفوظ.");
        a("Milestones", "المراحل");
        a("Practise in the quiz", "تدرّب في الاختبار");
        a("Reset my progress", "مسح تقدّمي");
        a("Reset progress?", "مسح التقدّم؟");
        a("This clears all quiz levels and milestones on this phone.", "يمسح هذا كل المستويات والمراحل على هذا الهاتف.");
        a("Cancel", "إلغاء");
        a("Reset", "مسح");
        a("First name learned", "حفظ أول اسم");
        a("10 questions answered", "10 أسئلة");
        a("100 questions answered", "100 سؤال");
        a("500 questions answered", "500 سؤال");
        a("1,000 questions answered", "1,000 سؤال");

        // Settings
        a("Which list, names per set, opening page", "القائمة، وعدد الأسماء في المجموعة، وصفحة البدء");
        a("Colour theme, Arabic font, text size", "الألوان، والخط، وحجم النص");
        a("Arabic shows the names, the Qur'an and the du'as in Arabic only, with al-Ghazali's own words for the explanations, and reads right to left.",
                "العربية: الأسماء والآيات والأدعية بالعربية وحدها، والشرح بكلام الغزالي نفسه، والاتجاه من اليمين إلى اليسار.");
        a("Add widgets, and their look and behaviour", "إضافة الأدوات وشكلها وعملها");
        a("Daily notification and its time", "التنبيه اليومي ووقته");
        a("Version, privacy, sources", "الإصدار والخصوصية والمصادر");
        a("Which list", "القائمة");
        a("Scholars have listed the names in different ways. Choose the list you want to learn. Your progress and notes stay with each name.",
                "سرد العلماء الأسماء بطرق مختلفة. اختر القائمة التي تريد حفظها. يبقى تقدّمك وملاحظاتك مع كل اسم.");
        a("Why the lists differ", "لماذا تختلف القوائم");
        a("Choose the names you are studying now, for example a few at a time. Sets, flashcards, quiz and widgets use only these.",
                "اختر الأسماء التي تدرسها الآن، بضعة أسماء في كل مرة مثلًا. المجموعات والبطاقات والتسميع والأدوات تستعمل هذه الأسماء فقط.");
        a("From", "من");
        a("To", "إلى");
        a("Range saved. Widgets updated.", "حُفظ النطاق وحُدّثت الأدوات.");
        a("Names per set", "عدد الأسماء في المجموعة");
        a("For Study in sets and Flashcards. Each widget keeps its own size.", "للدراسة في مجموعات والبطاقات. لكل أداة حجمها الخاص.");
        a("Language", "اللغة");
        a("Colour theme", "الألوان");
        a("Arabic font", "الخط العربي");
        a("Widgets always use the phone's own Arabic font; Android does not allow others there.",
                "تستعمل الأدوات خط الهاتف دائمًا، فنظام أندرويد لا يسمح بغيره فيها.");
        a("Text size", "حجم النص");
        a("Applies to the app and the widgets.", "يطبّق على التطبيق والأدوات.");
        a("Add a widget", "إضافة أداة");
        a("3 names", "3 أسماء");
        a("5 names", "5 أسماء");
        a("9 names", "9 أسماء");
        a("Or long-press an empty spot on your home screen, tap Widgets, and find Asma ul Husna.",
                "أو اضغط مطولًا على مكان فارغ في الشاشة الرئيسية، ثم الأدوات، وابحث عن أسماء الله الحسنى.");
        a("Your widgets", "أدواتك");
        a("No widgets placed yet.", "لم تُضف أدوات بعد.");
        a("-name widget", " أسماء في الأداة");
        a("Tip: long-press a widget on your home screen and tap Settings (or the pencil) to change it there.",
                "يمكنك الضغط مطولًا على الأداة في الشاشة الرئيسية ثم الإعدادات (أو القلم) لتغييرها من هناك.");
        a("Look of new widgets", "شكل الأدوات الجديدة");
        a("Edit default look", "تعديل الشكل الافتراضي");
        a("Lock screen", "شاشة القفل");
        a("Android 16 phones that allow lock screen widgets (for example recent Pixel updates): open the widget area on the lock screen, tap Edit or Customize, and add Asma ul Husna. Samsung allows only approved apps there; use the home screen widget instead.",
                "في هواتف أندرويد 16 التي تسمح بأدوات شاشة القفل: افتح منطقة الأدوات في شاشة القفل، واضغط تعديل، ثم أضف أسماء الله الحسنى. سامسونج لا تسمح هناك إلا بتطبيقات معتمدة، فاستعمل أداة الشاشة الرئيسية.");
        a("One name each day. It may arrive a few minutes after the time you choose.",
                "اسم كل يوم. قد يصل بعد الوقت الذي تختاره ببضع دقائق.");
        a("Daily notification", "التنبيه اليومي");
        a("Name of the day is on.", "تم تفعيل اسم اليوم.");
        a("Notifications are blocked. Allow them in the phone's Settings → Apps → Asma ul Husna.",
                "التنبيهات محظورة. اسمح بها من إعدادات الهاتف ← التطبيقات ← أسماء الله الحسنى.");
        a("Long-press an empty spot on your home screen, tap Widgets, then find Asma ul Husna.",
                "اضغط مطولًا على مكان فارغ في الشاشة الرئيسية، ثم الأدوات، وابحث عن أسماء الله الحسنى.");
        a("Allah counted first", "لفظ الجلالة أولها");
        a("Allah set apart, then 1 to ", "لفظ الجلالة وحده، ثم من 1 إلى ");
        a(". Widgets updated.", ". حُدّثت الأدوات.");
        a("Sources", "المصادر");
        a("Privacy", "الخصوصية");
        a("Fonts", "الخطوط");
        a("You are learning: ", "تدرس: ");
        a("The hadith that Allah has ninety-nine names is in Sahih al-Bukhari (2736, 6410) and Sahih Muslim (2677). ",
                "حديث «إن لله تسعة وتسعين اسمًا» في صحيح البخاري (2736، 6410) وصحيح مسلم (2677). ");
        a("Each name's page shows where it is from in the Qur'an or hadith.", "وفي صفحة كل اسم موضعه من القرآن أو الحديث.");
        a("No account, no ads, no tracking. Your progress and notes are kept on this phone (and in your own Android backup, if you use it). Updated notes are downloaded from the app's GitHub page. Videos are played from YouTube.",
                "لا حساب ولا إعلانات ولا تتبّع. يُحفظ تقدّمك وملاحظاتك على هذا الهاتف (وفي نسختك الاحتياطية في أندرويد إن كنت تستعملها). تُنزّل الشروح المحدّثة من صفحة التطبيق على GitHub، وتُشغّل المقاطع من YouTube.");
        a("Naskh: Scheherazade New by SIL. Logo: Noto Naskh Arabic. Nastaliq: Noto Nastaliq Urdu. Kufi: Reem Kufi. All under the SIL Open Font License.",
                "النسخ: Scheherazade New من SIL. الشعار: Noto Naskh Arabic. النستعليق: Noto Nastaliq Urdu. الكوفي: Reem Kufi. وكلها برخصة SIL المفتوحة للخطوط.");
        a("Sadaqah Jariyah",
                "صدقة جارية");
        a("This app is completely free to use. It is published as Sadaqah Jariyah (ongoing charity) for Habiba Begum.",
                "هذا التطبيق مجاني تمامًا، وهو منشور صدقةً جاريةً عن حبيبة بيگم.");
        a("Please remember her in your du'as.",
                "نرجو أن تذكروها في دعائكم.");
        a("Help make it better",
                "ساعدنا على تحسينه");
        a("This is a beta version. Please tell us what works, what does not, and any mistake you find in the names, meanings or sources. We take all feedback into account, and we appreciate your support in helping make this app better.",
                "هذه نسخة تجريبية. أخبرنا بما يعمل جيدًا وما لا يعمل، وبأي خطأ تجده في الأسماء أو المعاني أو المصادر. نأخذ كل الملاحظات بعين الاعتبار، ونقدّر دعمكم في تحسين هذا التطبيق.");
        a("Send feedback",
                "أرسل ملاحظاتك");
        a("Free to use",
                "مجاني");
        a("No ads, no purchases, no account.",
                "لا إعلانات ولا مشتريات ولا حساب.");
        a("Explanations: based on al-Ghazali, al-Maqsad al-Asna; al-Khattabi, Sha'n al-Du'a; and al-Bayhaqi, al-Asma' wa al-Sifat. Verses in English: Marmaduke Pickthall (1930). ",
                "الشروح: الغزالي، المقصد الأسنى؛ والخطابي، شأن الدعاء؛ والبيهقي، الأسماء والصفات. ");
        a("No tracking. Your progress and notes are kept on this phone (and in your own Android backup, if you use it). In Recite, your phone's speech service turns your voice into text. The app keeps no recording. Updated notes are downloaded from the app's GitHub page. Videos are played from YouTube.",
                "لا تتبّع. يُحفظ تقدّمك وملاحظاتك على هذا الهاتف (وفي نسختك الاحتياطية في أندرويد إن كنت تستعملها). في التسميع تحوّل خدمة الكلام في هاتفك صوتك إلى نص، ولا يحتفظ التطبيق بأي تسجيل. تُنزّل الشروح المحدّثة من صفحة التطبيق على GitHub، وتُشغّل المقاطع من YouTube.");
        a("Privacy policy",
                "سياسة الخصوصية");
        a("Credits",
                "شكر وتقدير");
        a("Published by Mishkat Taiba.",
                "الناشر: مشكاة طيبة.");
        a("Qur'an word data: Quranic Arabic Corpus (corpus.quran.com).",
                "بيانات ألفاظ القرآن: المدوّنة اللغوية للقرآن الكريم (corpus.quran.com).");
        a("Fonts: Scheherazade New, Noto Naskh Arabic, Noto Nastaliq Urdu and Reem Kufi, under the SIL Open Font License.",
                "الخطوط: Scheherazade New وNoto Naskh Arabic وNoto Nastaliq Urdu وReem Kufi، برخصة SIL المفتوحة للخطوط.");
        a("Version ", "الإصدار ");
        a("Recognition: the phone's own speech service.", "التعرّف على الصوت: خدمة الكلام في الهاتف.");

        // Appearance names
        a("Phone default", "خط الهاتف");
        a("Naskh", "النسخ");
        a("Nastaliq", "النستعليق");
        a("Kufi", "الكوفي");
        a("Madinah day", "المدينة نهارًا");
        a("Paper", "ورقي");
        a("Slate", "أردوازي");
        a("Desert night", "ليل الصحراء");
        a("Classic", "كلاسيكي");
        a("Desert", "صحراوي");
        a("Ocean", "بحري");
        a("Rose", "وردي");
        a("Ink", "حبر");
        a("Madinah green", "أخضر المدينة");
        a("Midnight", "منتصف الليل");
        a("Black", "أسود");
        a("Theme", "الألوان");
        a("White", "أبيض");
        a("Cream", "كريمي");
        a("Gold", "ذهبي");
        a("Mint", "نعناعي");
        a("Green", "أخضر");
        a("Red", "أحمر");
        a("Navy", "كحلي");
        a("Same as app", "مثل التطبيق");

        // Name page
        a("The Greatest Name", "الاسم الأعظم");
        a("Share", "مشاركة");
        a("Video explanation", "شرح مرئي");
        a("Explanation", "الشرح");
        a("Where it is from", "موضعه");
        a("Listed by: ", "ورد في: ");
        a("In the Qur'an", "في القرآن");
        a("As a name", "اسمًا");
        a("As a verb about Allah", "فعلًا مسندًا إلى الله");
        a("Source", "المصدر");
        a("Its source is the hadith.", "مصدره الحديث.");
        a("Comes together with", "يقترن بـ");
        a("Du'a with this name", "الدعاء بهذا الاسم");
        a("Notes", "ملاحظات");
        a("My notes", "ملاحظاتي");
        a("Write your own notes. They stay on this phone.", "اكتب ملاحظاتك. تبقى على هذا الهاتف.");
        a("Swipe left or right for the next name", "اسحب يمينًا أو يسارًا للاسم التالي");
        a("Recitation coming soon.", "التلاوة قريبًا.");
        a("Play recitation", "تشغيل التلاوة");
        a("Close", "إغلاق");
        a("Could not create the image.", "تعذّر إنشاء الصورة.");
        a("Video explanation coming soon", "الشرح المرئي قريبًا");
        a("The video for this name has not been added yet.", "لم يُضف مقطع لهذا الاسم بعد.");
        a("Watch the video", "شاهد المقطع");
        a("Open in YouTube", "افتح في YouTube");
        a("This video could not be played.", "تعذّر تشغيل المقطع.");
        a("No app can open this link.", "لا يوجد تطبيق يفتح هذا الرابط.");

        // Widget settings
        a("Default widget look", "الشكل الافتراضي للأدوات");
        a("Done", "تم");
        a("Preview not available on this phone.", "المعاينة غير متاحة على هذا الهاتف.");
        a("Transparency", "الشفافية");
        a("Background", "الخلفية");
        a("Name cards", "بطاقات الأسماء");
        a("Text colour", "لون النص");
        a("Helpful when the background is see-through.", "مفيد عندما تكون الخلفية شفافة.");
        a("Arabic", "العربي");
        a("Other text", "النص الآخر");
        a("Move to the next set", "الانتقال إلى المجموعة التالية");
        a("Manually", "يدويًا");
        a("Daily", "يوميًا");
        a("Weekly", "أسبوعيًا");
        a("Test mode", "وضع الاختبار");
        a("\nThis is the look for widgets you add from now on. To change a widget that is already on your screen, long-press it and tap Settings, or use Settings → Widgets in the app.",
                "\nهذا شكل الأدوات التي تضيفها من الآن. لتغيير أداة موجودة في الشاشة، اضغط عليها مطولًا ثم الإعدادات، أو من الإعدادات ← الأدوات في التطبيق.");

        // Recite
        a("Recite the names in order. The phone listens, and vibrates if a name is missed or out of place.",
                "سمِّع الأسماء بالترتيب. يستمع الهاتف ويهتز إذا فاتك اسم أو جاء في غير موضعه.");
        a("Start", "ابدأ");
        a("Start again", "ابدأ من جديد");
        a("Pause", "إيقاف مؤقت");
        a("Listening…", "يستمع…");
        a("Paused", "متوقف");
        a("Next name", "الاسم التالي");
        a("Show the next name", "أظهر الاسم التالي");
        a("Hidden until you say it", "مخفي حتى تقوله");
        a("Expected: ", "المتوقّع: ");
        a("Heard: ", "سُمِع: ");
        a("Correct: ", "صحيح: ");
        a("Mistakes: ", "أخطاء: ");
        a("Completed. Alhamdulillah.", "تمّ التسميع. الحمد لله.");
        a("Where to start", "من أين تبدأ");
        a("From the beginning", "من البداية");
        a("Speech recognition is not available on this phone.", "التعرّف على الكلام غير متاح على هذا الهاتف.");
        a("The microphone is needed to listen to your recitation.", "يلزم الميكروفون للاستماع إلى تسميعك.");
        a("Recognition works best with a clear voice and little background noise. It needs the phone's speech service, which may use the internet.",
                "يعمل التعرّف بشكل أفضل مع صوت واضح وضجيج قليل. ويحتاج إلى خدمة الكلام في الهاتف، وقد تستعمل الإنترنت.");
        a("Arabic speech recognition is not available on this phone.", "التعرّف على الكلام العربي غير متاح على هذا الهاتف.");
        a("Speech recognition needs the internet on this phone.", "يحتاج التعرّف على الكلام في هذا الهاتف إلى الإنترنت.");
        a("Speech recognition stopped working. Tap Start to try again.", "توقف التعرّف على الكلام. اضغط ابدأ للمحاولة مجددًا.");
        a("Tap Start, then recite the names in order.", "اضغط ابدأ، ثم سمِّع الأسماء بالترتيب.");
        a("Missed: ", "فات: ");
        a("Continue", "متابعة");
        a("Vibrate on a missed name", "اهتزاز عند فوات اسم");
        a("No vibration", "بلا اهتزاز");
        a("Go back to ", "ارجع إلى ");
        a("Learn", "تعلّم");
        a("Scholars have listed the names in different ways. The list decides which names you see, and in what order, everywhere in the app.", "رتّب العلماء الأسماء بطرق مختلفة. والقائمة تحدد الأسماء التي تراها وترتيبها في التطبيق كله.");
        a("Choose a list", "اختر قائمة");
        a("In use: ", "المستعملة: ");
        a("List: ", "القائمة: ");
        a("Change", "تغيير");
        a("Focus", "التركيز");
        a("Focus: ", "التركيز: ");
        a("Focus saved. Widgets updated.", "حُفظ التركيز. حُدّثت الأدوات.");
        a("Choose names", "اختر الأسماء");
        a("Learn, Recite, the widgets and the name of the day use only these names. For example, the names your class is on this month.", "يستعمل التعلّم والتسميع والأدوات واسم اليوم هذه الأسماء فقط. مثلًا الأسماء التي يدرسها صفّك هذا الشهر.");
        a("Save", "حفظ");
        a("to", "إلى");
        a("names", "اسمًا");
        a("For sets and flashcards. Each widget keeps its own size.", "للمجموعات والبطاقات. لكل أداة حجمها الخاص.");
        a("Where I left off", "حيث توقفت");
        a("Scholars have listed the names in different ways. Your progress and notes stay with each name.", "سرد العلماء الأسماء على وجوه مختلفة. يبقى تقدّمك وملاحظاتك مع كل اسم.");
        a("Buzz on a miss", "اهتزاز عند الفوات");
        a("On", "مفعّل");
        a("Off", "متوقف");
        a("Starts", "يبدأ");
        a("Phone", "الهاتف");
        a("By tap", "باللمس");
        a("Shown on tap", "يظهر باللمس");
        a("Backup", "النسخ الاحتياطي");
        a("Save your notes and progress to a file, or load them", "احفظ ملاحظاتك وتقدّمك في ملف، أو حمّلها منه");
        a("Save to a file", "الحفظ في ملف");
        a("Saves your notes, your progress and your settings in one small file. Keep it in Google Drive, send it to yourself, or move it to a new phone. Nothing leaves the phone unless you choose to share the file.", "يحفظ ملاحظاتك وتقدّمك وإعداداتك في ملف صغير واحد. احفظه في Google Drive أو أرسله لنفسك أو انقله إلى هاتف جديد. لا يخرج شيء من الهاتف إلا إذا اخترت مشاركة الملف.");
        a("Export", "تصدير");
        a("Load from a file", "التحميل من ملف");
        a("Replaces what is on this phone with a file you exported before.", "يستبدل ما على هذا الهاتف بملف صدّرته من قبل.");
        a("Import", "استيراد");
        a("Automatic backup", "النسخ الاحتياطي التلقائي");
        a("If backup is on in your phone's settings, Android also keeps a copy of the app's data in your Google account and puts it back when you reinstall the app or set up a new Android phone.", "إذا كان النسخ الاحتياطي مفعّلًا في إعدادات هاتفك، يحتفظ أندرويد أيضًا بنسخة من بيانات التطبيق في حساب Google ويعيدها عند إعادة تثبيت التطبيق أو إعداد هاتف أندرويد جديد.");
        a("Saved.", "حُفظ.");
        a("Could not save the file.", "تعذّر حفظ الملف.");
        a("Replace what is on this phone?", "استبدال ما على هذا الهاتف؟");
        a("Your notes, progress and settings here will be replaced by the ones in the file.", "ستُستبدل ملاحظاتك وتقدّمك وإعداداتك هنا بما في الملف.");
        a("Replace", "استبدال");
        a("Loaded.", "حُمّل.");
        a("That file is not a backup from this app.", "هذا الملف ليس نسخة احتياطية من هذا التطبيق.");
        a("Names while reciting", "الأسماء أثناء التسميع");
        a("Hidden", "مخفية");
        a("Shown", "ظاهرة");
        a("On a missed name", "عند فوات اسم");
        a("First name said by", "يبدأ بالاسم الأول");
        a("The phone", "الهاتف");
        a("Me", "أنا");
        a("I answer", "أجيب");
        a("Aloud", "بالصوت");
        a("By tapping", "باللمس");
        a("Meaning", "المعنى");
        a("Hidden until tapped", "مخفي حتى تضغط");
        a("Always shown", "ظاهر دائمًا");
        a("View", "العرض");
        a("Order", "الترتيب");
        a("By how often", "بحسب الكثرة");
        a("Meanings", "المعاني");
        a("Search names", "ابحث في الأسماء");
        a("Tap for the full page  ·  swipe for next", "اضغط للصفحة الكاملة  ·  اسحب للتالي");
        a("Tap for the full page", "اضغط للصفحة الكاملة");
        a("Home", "الرئيسية");
        a("By need", "الحاجات");
        a("Together", "المقترنة");
        a("Sets", "المجموعات");
        a("Resume", "تابِع");
        a("Last recite ", "آخر تسميع ");
        a("Practise ", "تمرّن على ");
        a("missed name", "اسم فائت");
        a("missed names", "أسماء فائتة");
        a("From your last recitation", "من آخر تسميع");
        a("New here? Read the introduction", "جديد هنا؟ اقرأ المقدمة");
        a("paused at ", "متوقف عند ");
        a("Read", "اقرأ");
        a("Your record", "سجلّك");
        a("When the app opens", "عند فتح التطبيق");
        a("Open on Home", "افتح على الرئيسية");
        a("Open where I left off", "افتح حيث توقفت");
        a("Home shows where you stopped, the name of the day and your progress. Choose the other to go straight back to the page you were on.",
                "تعرض الرئيسية أين توقفت، واسم اليوم، وتقدّمك. اختر الأخرى لتعود مباشرة إلى الصفحة التي كنت فيها.");
        a("List", "قائمة");
        a("Grid", "شبكة");
        a("learned", "محفوظ");
        a("Previous name", "الاسم السابق");
        a("Next name", "الاسم التالي");
        a("Play the video", "شغّل المقطع");
        a("Got it", "فهمت");
        a("How Recite works", "طريقة التسميع");
        a("Practising the names you missed.", "تتمرّن على الأسماء التي فاتتك.");
        a("I had it wrong", "أخطأت فيه");
        a("recited", "سُمِّع");
        a("missed", "فات");
        a("said by the phone", "قاله الهاتف");
        a("next", "التالي");
        a("not yet", "لم يُسمَّع بعد");
        a("Recited ", "سُمِّع ");
        a(" of ", " من ");
        a("Time: ", "المدة: ");
        a("Last time: ", "المرة السابقة: ");
        a("Missed so far: ", "فات حتى الآن: ");
        a("Practise missed names", "تمرّن على الفائتة");
        a("Allow the microphone", "اسمح باستخدام الميكروفون");
        a("Recite listens while you say the names, to mark the ones you know. Your voice goes to your phone's own speech service (on most phones, Google's), which turns it into text, on the phone or on its servers. This app keeps no recording. Android will ask you next.",
                "يستمع التسميع وأنت تقول الأسماء ليعلّم ما تحفظه. يُرسَل صوتك إلى خدمة الكلام في هاتفك (وهي في أكثر الهواتف خدمة Google)، فتحوّله إلى نص على الهاتف أو على خوادمها. ولا يحتفظ التطبيق بأي تسجيل. سيسألك أندرويد بعد ذلك.");
        a("Not now", "ليس الآن");
        a("Welcome", "أهلًا وسهلًا");
        a("Set the app up your way. You can change all of this later in Settings.", "هيّئ التطبيق كما يناسبك. ويمكنك تغيير ذلك كله لاحقًا من الإعدادات.");
        a("How many names at a time?", "كم اسمًا في كل مرة؟");
        a("If you are not sure, keep the first. The number shows how many names of Allah are in each list.", "إن لم تكن متأكدًا فأبقِ الأولى. والعدد هو عدد أسماء الله في كل قائمة.");
        a("Common recitation", "القائمة المشهورة");
        a("Imam al-Tirmidhi's narration", "رواية الإمام الترمذي");
        a("Imam Ibn Majah's narration", "رواية الإمام ابن ماجه");
        a("Ibn Hajar's list from the Qur'an", "قائمة ابن حجر من القرآن");
        a("Mishkat Taiba list", "قائمة مشكاة طيبة");
        a("All names from every list", "جميع الأسماء من كل القوائم");
        a("Which list do you follow?", "أيّ قائمة تتّبع؟");
        a("If you are not sure, keep the first. You can change it later in Settings.", "إن لم تكن متأكدًا فأبقِ الأولى. يمكنك تغييرها لاحقًا من الإعدادات.");
        a("Where would you like to start?", "من أين تحب أن تبدأ؟");
        a("Learn the names", "تعلّم الأسماء");
        a("A few names at a time, with meanings", "بضعة أسماء في كل مرة مع معانيها");
        a("Read the introduction", "اقرأ المقدمة");
        a("Why the names matter, and the promise", "فضل الأسماء والوعد بمن أحصاها");
        a("Recite from memory", "سمّع من حفظك");
        a("Say the names in order and see which you know", "قل الأسماء بالترتيب لترى ما تحفظه");
        a("selected", "مختارة");
        a("Cards", "البطاقات");
        a("Discover", "اكتشف");
        a("Practise", "تمرّن");
        a("App", "التطبيق");
        a("The names, the promise, and how to use the app", "الأسماء، والوعد، وطريقة استعمال التطبيق");
        a("Names to call on for what you are asking", "أسماء يُدعى بها لما تسأله");
        a("Names that come side by side in the Qur'an", "أسماء جاءت مقترنة في القرآن الكريم");
        a("Multiple choice on the meanings", "اختيار من متعدد في المعاني");
        a("What you have learned and recited", "ما تعلّمته وما سمّعته");
        a("Language, list, appearance, widgets, reminder", "اللغة، والقائمة، والمظهر، والأدوات، والتذكير");
        a("Experimental: the phone's computer voice stands in until real recordings of the names are added.",
                "تجريبي: صوت الهاتف الآلي مؤقت حتى تُضاف تسجيلات حقيقية للأسماء.");
        a("Change voice", "تغيير الصوت");
        a("Download Arabic (faster)", "نزّل العربية (أسرع)");
        a("Recognition: on this phone.", "التعرّف: على الهاتف نفسه.");
        a("Recognition: online. Needs the internet.", "التعرّف: عبر الإنترنت، ويحتاج اتصالًا.");
        a("Downloading Arabic. Once it is on the phone, names will show sooner.", "يجري تنزيل العربية. بعد اكتماله تظهر الأسماء أسرع.");
        a("The download could not be started on this phone.", "تعذّر بدء التنزيل على هذا الهاتف.");
        a("OK", "حسنًا");
        a("Phone's voice", "صوت الهاتف");
        a("Voice ", "صوت ");
        a("needs the internet", "يحتاج الإنترنت");
        a("Tap a voice to hear it", "اضغط على صوت لتسمعه");
        a("This phone has no Arabic voice. Install Google's Speech Services from the Play Store and add Arabic in its settings.",
                "لا يوجد صوت عربي في هذا الهاتف. ثبّت «خدمات الكلام من Google» من متجر Play وأضف العربية في إعداداتها.");
        a("Say a name, then tap its box to check. Tap again if you had it wrong. Hold a box to open the name.", "قل الاسم، ثم اضغط مربعه للتحقق. اضغطه مرة أخرى إن أخطأت. اضغط مطولًا لفتح الاسم.");
        a("The phone says a name and you say the next. If you miss, it buzzes and says the right one. Hold a box to open the name.", "يقول الهاتف اسمًا وتقول أنت التالي. إن فاتك اهتز وقال الاسم الصحيح. اضغط مطولًا لفتح الاسم.");
        a("Recite at your own pace. One or two skipped names turn amber. Skip more and it waits for you to go back. Tap a box to peek; hold to open it.", "سمِّع على مهلك. الاسم أو الاسمان المتجاوزان يصيران برتقاليين، وإن تجاوزت أكثر انتظر حتى ترجع. اضغط المربع لترى الاسم، ومطولًا لفتحه.");
        a("Hide names", "إخفاء الأسماء");
        a("Show names", "إظهار الأسماء");
        a("Vibrate", "اهتزاز");
        a("Voice", "بالصوت");
        a("Take turns", "بالتناوب");
        a("Reply by voice", "الرد بالصوت");
        a("Reply by tap", "الرد باللمس");
        a("Speech recognition is not available on this phone. Choose Reply by tap.", "التعرّف على الكلام غير متاح على هذا الهاتف. اختر «الرد باللمس».");
        a("Say the names at your own pace, several at a time if you like. If you skip one or two names they turn amber. Skip more and it waits until you go back. Tap a box to see its name; press and hold to open it. Recognition needs the phone's speech service, which may use the internet.",
                "سمِّع الأسماء على مهلك، وإن شئت عدة أسماء معًا. إن تجاوزت اسمًا أو اسمين صارا برتقاليين، وإن تجاوزت أكثر انتظر حتى ترجع. اضغط على المربع لترى الاسم، واضغط مطولًا لفتحه. يحتاج التعرّف على الكلام إلى خدمة الكلام في الهاتف، وقد تستعمل الإنترنت.");
        a("Show names while reciting", "إظهار الأسماء أثناء التسميع");
        a("Hide names while reciting", "إخفاء الأسماء أثناء التسميع");
        a("Recited correctly in order", "سُمِّعت صحيحة بالترتيب");
        a("By voice", "بالصوت");
        a("By hand", "باليد");
        a("Call and response", "بالتناوب");
        a("Say the next name, then tap its box.", "قل الاسم التالي، ثم اضغط مربعه.");
        a("Tap Start. The phone and you take turns.", "اضغط ابدأ. تتناوب أنت والهاتف.");
        a("The phone is saying a name…", "الهاتف يقول اسمًا…");
        a("Your turn. Say the next name, then tap its box.", "دورك. قل الاسم التالي، ثم اضغط مربعه.");
        a("Your turn. Say the next name.", "دورك. قل الاسم التالي.");
        a("Speech recognition is not available on this phone. Choose Answer by tapping.",
                "التعرّف على الكلام غير متاح على هذا الهاتف. اختر «الإجابة باللمس».");
        a("This phone has no Arabic voice, so the phone's names are shown instead of said.",
                "لا يوجد صوت عربي في هذا الهاتف، فتُعرض أسماء الهاتف بدل نطقها.");
        a("The phone starts", "يبدأ الهاتف");
        a("I start", "أبدأ أنا");
        a("Answer by voice", "الإجابة بالصوت");
        a("Answer by tapping", "الإجابة باللمس");
        a("Say each name aloud, then tap its box to check it. If you had it wrong, tap it again and it turns amber. Press and hold a box to open the name.",
                "قل كل اسم بصوتك، ثم اضغط مربعه للتحقق. إن أخطأت فاضغطه مرة أخرى فيصير برتقاليًا. اضغط مطولًا على المربع لفتح الاسم.");
        a("The phone says a name and you say the one after it, in turn. If you miss, it buzzes and says the right name, then carries on. "
                + "The phone uses the app's recordings where there are any, otherwise the phone's own Arabic voice. Press and hold a box to open the name.",
                "يقول الهاتف اسمًا وتقول أنت الذي بعده، بالتناوب. إن فاتك اسم اهتز الهاتف وقال الاسم الصحيح ثم تابع. "
                + "يستعمل الهاتف تسجيلات التطبيق إن وُجدت، وإلا صوت الهاتف العربي. اضغط مطولًا على المربع لفتح الاسم.");

        // Notification
        a("Name of the day: ", "اسم اليوم: ");

        // Pieces of longer text (translated inside other text)
        a("Studying: ", "تدرس: ");
        a(" to ", " إلى ");
        a(" names", " اسمًا");
        a("Names ", "الأسماء ");
        a("Set ", "المجموعة ");
        a(" of ", " من ");
        a("Name ", "الاسم ");
        a("All ", "جميع ");
        a(" names learned", " اسمًا محفوظًا");
        a(" learned", " محفوظ");
        a(" quiz questions answered", " سؤالًا في الاختبار");
        a(" times. For example:", " مرة. منها:");
        a(" times", " مرة");
        a(" time", " مرة");
        a(", referring to Allah, with or without the article al-, counted together.", "، يعود إلى الله، بأل وبدونها.");
        a(", for example ", "، منها ");
        a(" in the Qur'an  ·  ", " في القرآن  ·  ");
        a(" pairs", " زوجًا");
        a(" pair", " زوج");
        a("Show all ", "أظهر كل ");
        a(" verses", " آية");
        a(" more", " أخرى");
        a("  ·  and ", "  ·  و");
        a("Allah, ", "الله، ");
        a("Allah", "الله");
        a("Surah ", "سورة ");
        a(" learned)", " محفوظ)");
        a("Sahih al-Bukhari", "صحيح البخاري");
        a("Sahih Muslim", "صحيح مسلم");
        a("Sunan Abi Dawud", "سنن أبي داود");
        a("Jami' at-Tirmidhi", "جامع الترمذي");
        a("Sunan Ibn Majah", "سنن ابن ماجه");
        a("Qur'an ", "القرآن ");
        a("(hasan isnaad)", "(إسناده حسن)");
        a("(sahih)", "(صحيح)");
        a("(hasan)", "(حسن)");

        for (String k : M.keySet()) {
            if (k.length() >= 3 && k.matches(".*[A-Za-z].*") && !Character.isDigit(k.charAt(0))) PIECES.add(k);
        }
        Collections.sort(PIECES, (x, y) -> y.length() - x.length());
    }
}
