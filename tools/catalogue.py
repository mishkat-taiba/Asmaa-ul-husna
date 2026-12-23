"""Master catalogue of Names with sources, and the lists that use them.

Each Qur'an reference is checked automatically against the Qur'an text: the folded word must
appear in that verse. Hadith references are listed separately for checking against sunnah.com.
"""
import json, re, sys, unicodedata

import os
# Qur'an text from the npm package quran-json (Uthmani script). Set QURAN_JSON to its dist/quran.json.
Q = json.load(open(os.environ.get('QURAN_JSON', '/home/claude/quran/pkg/package/dist/quran.json'), encoding='utf-8'))
VERSE = {(s['id'], v['id']): v['text'] for s in Q for v in s['verses']}


def fold(t):
    t = unicodedata.normalize('NFC', t)
    out = []
    for c in t:
        o = ord(c)
        if 0x064B <= o <= 0x065F or o == 0x0670 or 0x06D6 <= o <= 0x06ED or o == 0x0640:
            continue
        c = {'ٱ': 'ا', 'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي', 'ۥ': '', 'ۦ': ''}.get(c, c)
        out.append(c)
    return ''.join(out)


# key: (arabic with tashkeel, transliteration, meaning, [(surah, ayah, word-to-find)], hadith note)
# The word-to-find is checked in the verse (vowel marks ignored).
N = {}
def n(key, ar, tr, en, quran=(), hadith='', note=''):
    N[key] = dict(key=key, arabic=ar, translit=tr, meaning=en, quran=list(quran), hadith=hadith, note=note)

n('allah', 'اللّٰهُ', 'Allah', 'The One True God', [(1, 1, 'الله'), (20, 14, 'الله'), (59, 22, 'الله'), (112, 1, 'الله')],
  '', 'The proper Name of Allah, the Name that gathers all the others.')
n('rahman', 'الرَّحْمَٰنُ', 'Ar-Rahman', 'The Most Gracious', [(1, 3, 'الرحمن')])
n('rahim', 'الرَّحِيمُ', 'Ar-Raheem', 'The Especially Merciful', [(1, 3, 'الرحيم')])
n('malik', 'الْمَلِكُ', 'Al-Malik', 'The King', [(59, 23, 'الملك')])
n('quddus', 'الْقُدُّوسُ', 'Al-Quddus', 'The Most Holy', [(59, 23, 'القدوس')])
n('salam', 'السَّلَامُ', 'As-Salam', 'The Source of Peace', [(59, 23, 'السلم')])
n('mumin', 'الْمُؤْمِنُ', "Al-Mu'min", 'The Giver of Security', [(59, 23, 'المومن')])
n('muhaymin', 'الْمُهَيْمِنُ', 'Al-Muhaymin', 'The Guardian', [(59, 23, 'المهيمن')])
n('aziz', 'الْعَزِيزُ', "Al-'Aziz", 'The Exalted in Might', [(59, 23, 'العزيز')])
n('jabbar', 'الْجَبَّارُ', 'Al-Jabbar', 'The Compeller', [(59, 23, 'الجبار')])
n('mutakabbir', 'الْمُتَكَبِّرُ', 'Al-Mutakabbir', 'The Supreme in Greatness', [(59, 23, 'المتكبر')])
n('khaliq', 'الْخَالِقُ', 'Al-Khaliq', 'The Creator', [(59, 24, 'الخلق')])
n('bari', 'الْبَارِئُ', 'Al-Bari', 'The Maker', [(59, 24, 'البارئ'.replace('ئ', 'ي'))])
n('musawwir', 'الْمُصَوِّرُ', 'Al-Musawwir', 'The Bestower of Forms', [(59, 24, 'المصور')])
n('ghaffar', 'الْغَفَّارُ', 'Al-Ghaffar', 'The Repeatedly Forgiving', [(38, 66, 'الغفر')])
n('qahhar', 'الْقَهَّارُ', 'Al-Qahhar', 'The Subduer', [(13, 16, 'القهر')])
n('wahhab', 'الْوَهَّابُ', 'Al-Wahhab', 'The Bestower', [(3, 8, 'الوهاب')])
n('razzaq', 'الرَّزَّاقُ', 'Ar-Razzaq', 'The Provider', [(51, 58, 'الرزاق')])
n('fattah', 'الْفَتَّاحُ', 'Al-Fattah', 'The Opener', [(34, 26, 'الفتاح')])
n('alim', 'الْعَلِيمُ', "Al-'Alim", 'The All-Knowing', [(2, 32, 'العليم')])
n('qabid', 'الْقَابِضُ', 'Al-Qabid', 'The Withholder', [(2, 245, 'يقبض')],
  'Sunan Abi Dawud 3451: "Allah is the One who sets prices, the Withholder (al-Qabid), the Extender (al-Basit), the Provider."',
  'In the Qur\'an as an action.')
n('basit', 'الْبَاسِطُ', 'Al-Basit', 'The Extender', [(2, 245, 'يبصط')],
  'Sunan Abi Dawud 3451 (with al-Qabid).', 'In the Qur\'an as an action.')
n('khafid', 'الْخَافِضُ', 'Al-Khafid', 'The One Who Lowers', [],
  'Sahih Muslim 179: "He lowers the scale and lifts it." Also listed in Jami\' at-Tirmidhi 3507 and Sunan Ibn Majah 3861.', 'Not found in the Qur\'an as a name.')
n('rafi', 'الرَّافِعُ', "Ar-Rafi'", 'The One Who Raises', [(6, 83, 'نرفع')],
  "Listed in Jami' at-Tirmidhi 3507 and Sunan Ibn Majah 3861.", 'In the Qur\'an as an action: "We raise in degrees whom We will."')
n('muizz', 'الْمُعِزُّ', "Al-Mu'izz", 'The Giver of Honour', [(3, 26, 'وتعز')], '', 'In the Qur\'an as an action.')
n('mudhill', 'الْمُذِلُّ', 'Al-Mudhill', 'The Giver of Dishonour', [(3, 26, 'وتذل')], '', 'In the Qur\'an as an action.')
n('sami', 'السَّمِيعُ', "As-Sami'", 'The All-Hearing', [(17, 1, 'السميع')])
n('basir', 'الْبَصِيرُ', 'Al-Basir', 'The All-Seeing', [(17, 1, 'البصير')])
n('hakam', 'الْحَكَمُ', 'Al-Hakam', 'The Judge', [(6, 114, 'حكما')],
  'Sunan Abi Dawud 4955: "Allah is al-Hakam, and to Him belongs judgement."')
n('adl', 'الْعَدْلُ', "Al-'Adl", 'The Utterly Just', [(6, 115, 'وعدلا')],
  "Listed in Jami' at-Tirmidhi 3507.", 'The Qur\'an describes His word as complete "in truth and justice".')
n('latif', 'اللَّطِيفُ', 'Al-Latif', 'The Subtle and Kind', [(6, 103, 'اللطيف')])
n('khabir', 'الْخَبِيرُ', 'Al-Khabir', 'The All-Aware', [(6, 103, 'الخبير')])
n('halim', 'الْحَلِيمُ', 'Al-Halim', 'The Most Forbearing', [(2, 225, 'حليم')])
n('azim', 'الْعَظِيمُ', "Al-'Azim", 'The Magnificent', [(2, 255, 'العظيم')])
n('ghafur', 'الْغَفُورُ', 'Al-Ghafur', 'The All-Forgiving', [(10, 107, 'الغفور')])
n('shakur', 'الشَّكُورُ', 'Ash-Shakur', 'The Most Appreciative', [(35, 30, 'شكور')])
n('ali', 'الْعَلِيُّ', "Al-'Ali", 'The Most High', [(2, 255, 'العلي')])
n('kabir', 'الْكَبِيرُ', 'Al-Kabir', 'The Most Great', [(22, 62, 'الكبير')])
n('hafiz', 'الْحَفِيظُ', 'Al-Hafiz', 'The Preserver', [(11, 57, 'حفيظ')])
n('muqit', 'الْمُقِيتُ', 'Al-Muqit', 'The Nourisher', [(4, 85, 'مقيتا')])
n('hasib', 'الْحَسِيبُ', 'Al-Hasib', 'The Reckoner', [(4, 6, 'حسيبا')])
n('jalil', 'الْجَلِيلُ', 'Al-Jalil', 'The Majestic', [(55, 27, 'الجلل')],
  "Listed in Jami' at-Tirmidhi 3507 and Sunan Ibn Majah 3861.", 'The Qur\'an speaks of "the Owner of Majesty (al-Jalal)".')
n('karim', 'الْكَرِيمُ', 'Al-Karim', 'The Most Generous', [(82, 6, 'الكريم')])
n('raqib', 'الرَّقِيبُ', 'Ar-Raqib', 'The Watchful', [(4, 1, 'رقيبا')])
n('mujib', 'الْمُجِيبُ', 'Al-Mujib', 'The Answerer of Prayer', [(11, 61, 'مجيب')])
n('wasi', 'الْوَاسِعُ', "Al-Wasi'", 'The All-Encompassing', [(2, 115, 'وسع')])
n('hakim', 'الْحَكِيمُ', 'Al-Hakim', 'The All-Wise', [(2, 32, 'الحكيم')])
n('wadud', 'الْوَدُودُ', 'Al-Wadud', 'The Most Loving', [(85, 14, 'الودود')])
n('majid', 'الْمَجِيدُ', 'Al-Majid', 'The All-Glorious', [(11, 73, 'مجيد')])
n('baith', 'الْبَاعِثُ', "Al-Ba'ith", 'The Resurrector', [(22, 7, 'يبعث')], '', 'In the Qur\'an as an action.')
n('shahid', 'الشَّهِيدُ', 'Ash-Shahid', 'The Witness', [(4, 79, 'شهيدا')])
n('haqq', 'الْحَقُّ', 'Al-Haqq', 'The Truth', [(22, 6, 'الحق')])
n('wakil', 'الْوَكِيلُ', 'Al-Wakil', 'The Trustee', [(3, 173, 'الوكيل')])
n('qawi', 'الْقَوِيُّ', 'Al-Qawi', 'The All-Strong', [(22, 40, 'لقوي')])
n('matin', 'الْمَتِينُ', 'Al-Matin', 'The Firm', [(51, 58, 'المتين')])
n('waliyy', 'الْوَلِيُّ', 'Al-Wali', 'The Protecting Friend', [(42, 28, 'الولي')])
n('hamid', 'الْحَمِيدُ', 'Al-Hamid', 'The Praiseworthy', [(35, 15, 'الحميد')])
n('muhsi', 'الْمُحْصِي', 'Al-Muhsi', 'The One Who Counts All Things', [(72, 28, 'واحصي')], '', 'In the Qur\'an as an action.')
n('mubdi', 'الْمُبْدِئُ', "Al-Mubdi'", 'The Originator of Creation', [(85, 13, 'يبدي')], '', 'In the Qur\'an as an action.')
n('muid', 'الْمُعِيدُ', "Al-Mu'id", 'The Restorer', [(85, 13, 'ويعيد')], '', 'In the Qur\'an as an action.')
n('muhyi', 'الْمُحْيِي', 'Al-Muhyi', 'The Giver of Life', [(30, 50, 'لمحي')])
n('mumit', 'الْمُمِيتُ', 'Al-Mumit', 'The Bringer of Death', [(15, 23, 'ونميت')], '', 'In the Qur\'an as an action.')
n('hayy', 'الْحَيُّ', 'Al-Hayy', 'The Everliving', [(2, 255, 'الحي')])
n('qayyum', 'الْقَيُّومُ', 'Al-Qayyum', 'The Sustainer of All Existence', [(2, 255, 'القيوم')])
n('wajid', 'الْوَاجِدُ', 'Al-Wajid', 'The Finder', [(24, 39, 'ووجد')],
  "Listed in Jami' at-Tirmidhi 3507 and Sunan Ibn Majah 3861.", 'In the Qur\'an as an action.')
n('maajid', 'الْمَاجِدُ', 'Al-Maajid', 'The All-Glorious', [(85, 15, 'المجيد')],
  "Listed in Jami' at-Tirmidhi 3507 and Sunan Ibn Majah 3861.", 'The Qur\'an uses the related form al-Majid.')
n('wahid', 'الْوَاحِدُ', 'Al-Wahid', 'The One', [(13, 16, 'الوحد')])
n('ahad', 'الْأَحَدُ', 'Al-Ahad', 'The Indivisible One', [(112, 1, 'احد')])
n('samad', 'الصَّمَدُ', 'As-Samad', 'The Eternal Refuge', [(112, 2, 'الصمد')])
n('qadir', 'الْقَادِرُ', 'Al-Qadir', 'The All-Capable', [(6, 65, 'القادر')])
n('muqtadir', 'الْمُقْتَدِرُ', 'Al-Muqtadir', 'The Omnipotent', [(54, 42, 'مقتدر')])
n('muqaddim', 'الْمُقَدِّمُ', 'Al-Muqaddim', 'The One Who Brings Forward', [],
  'Sahih al-Bukhari 1120: "You are al-Muqaddim and You are al-Mu\'akhkhir."')
n('muakhkhir', 'الْمُؤَخِّرُ', "Al-Mu'akhkhir", 'The One Who Delays', [], 'Sahih al-Bukhari 1120 (with al-Muqaddim).')
n('awwal', 'الْأَوَّلُ', 'Al-Awwal', 'The First', [(57, 3, 'الاول')])
n('akhir', 'الْآخِرُ', 'Al-Akhir', 'The Last', [(57, 3, 'والاخر')])
n('zahir', 'الظَّاهِرُ', 'Az-Zahir', 'The Manifest', [(57, 3, 'والظهر')])
n('batin', 'الْبَاطِنُ', 'Al-Batin', 'The Hidden', [(57, 3, 'والباطن')])
n('waali', 'الْوَالِي', 'Al-Waali', 'The Patron', [(13, 11, 'وال')])
n('mutaali', 'الْمُتَعَالِي', "Al-Muta'ali", 'The Most Exalted', [(13, 9, 'المتعال')])
n('barr', 'الْبَرُّ', 'Al-Barr', 'The Source of Goodness', [(52, 28, 'البر')])
n('tawwab', 'التَّوَّابُ', 'At-Tawwab', 'The Ever-Accepting of Repentance', [(2, 37, 'التواب')])
n('muntaqim', 'الْمُنْتَقِمُ', 'Al-Muntaqim', 'The Avenger', [(32, 22, 'منتقمون'), (3, 4, 'انتقام')],
  '', 'The Qur\'an says "We will take retribution" and "Allah is Exalted in Might, Owner of Retribution".')
n('afuww', 'الْعَفُوُّ', "Al-'Afuww", 'The Pardoner', [(4, 43, 'عفوا')])
n('rauf', 'الرَّءُوفُ', "Ar-Ra'uf", 'The Most Kind', [(2, 143, 'لرءوف')])
n('malikmulk', 'مَالِكُ الْمُلْكِ', 'Malik al-Mulk', 'The Owner of All Sovereignty', [(3, 26, 'ملك الملك')])
n('dhuljalal', 'ذُو الْجَلَالِ وَالْإِكْرَامِ', 'Dhu al-Jalal wa-l-Ikram', 'The Owner of Majesty and Honour', [(55, 27, 'ذو الجلل والاكرام')])
n('muqsit', 'الْمُقْسِطُ', 'Al-Muqsit', 'The Equitable', [(3, 18, 'بالقسط')],
  "Listed in Jami' at-Tirmidhi 3507 and Sunan Ibn Majah 3861.", 'The Qur\'an describes Him as "maintaining justice (qist)".')
n('jami', 'الْجَامِعُ', "Al-Jami'", 'The Gatherer', [(3, 9, 'جامع')])
n('ghani', 'الْغَنِيُّ', 'Al-Ghani', 'The Self-Sufficient', [(35, 15, 'الغني')])
n('mughni', 'الْمُغْنِي', 'Al-Mughni', 'The Enricher', [(9, 28, 'يغنيكم')], '', 'In the Qur\'an as an action.')
n('mani', 'الْمَانِعُ', "Al-Mani'", 'The Preventer', [],
  'Sahih al-Bukhari 844: "O Allah, none can withhold what You give, and none can give what You withhold."')
n('darr', 'الضَّارُّ', 'Ad-Darr', 'The Bringer of Adversity', [(48, 11, 'ضرا')],
  "Listed in Jami' at-Tirmidhi 3507 and Sunan Ibn Majah 3861.", 'The Qur\'an: "who could do anything against Allah if He intended harm or benefit for you?"')
n('nafi', 'النَّافِعُ', "An-Nafi'", 'The Bringer of Benefit', [(48, 11, 'نفعا')],
  "Listed in Jami' at-Tirmidhi 3507 and Sunan Ibn Majah 3861.", 'See 48:11, with Ad-Darr.')
n('nur', 'النُّورُ', 'An-Nur', 'The Light', [(24, 35, 'نور')])
n('hadi', 'الْهَادِي', 'Al-Hadi', 'The Guide', [(25, 31, 'هاديا')])
n('badi', 'الْبَدِيعُ', "Al-Badi'", 'The Incomparable Originator', [(2, 117, 'بديع')])
n('baqi', 'الْبَاقِي', 'Al-Baqi', 'The Everlasting', [(55, 27, 'ويبقي')], '', 'The Qur\'an: "and there will remain the Face of your Lord".')
n('warith', 'الْوَارِثُ', 'Al-Warith', 'The Inheritor', [(15, 23, 'الورثون')])
n('rashid', 'الرَّشِيدُ', 'Ar-Rashid', 'The Guide to the Right Path', [(72, 10, 'رشدا')],
  "Listed in Jami' at-Tirmidhi 3507.", "Not in the Qur'an as a name. The verse speaks of the right guidance (rashad) that the Lord intends.")
n('sabur', 'الصَّبُورُ', 'As-Sabur', 'The Most Patient', [],
  'Sahih al-Bukhari 6099: "No one is more patient with hurtful words he hears than Allah."')
# Names found only in the Ibn Majah narration
n('jamil', 'الْجَمِيلُ', 'Al-Jamil', 'The Beautiful', [], 'Sahih Muslim 91: "Allah is beautiful and loves beauty."')
n('qahir', 'الْقَاهِرُ', 'Al-Qahir', 'The Subduer Above His Servants', [(6, 18, 'القاهر')])
n('qarib', 'الْقَرِيبُ', 'Al-Qarib', 'The Near', [(11, 61, 'قريب')])
n('rashid2', 'الرَّاشِدُ', 'Ar-Raashid', 'The Rightly Guiding', [], 'Its source is the list in Sunan Ibn Majah 3861.', 'Not found in the Qur\'an as a name.')
n('baarr', 'الْبَارُّ', 'Al-Baarr', 'The Benevolent', [(52, 28, 'البر')], 'Its source is the list in Sunan Ibn Majah 3861.', 'The Qur\'an uses the related form al-Barr.')
n('rabb', 'الرَّبُّ', 'Ar-Rabb', 'The Lord', [(1, 2, 'رب')])
n('mubin', 'الْمُبِينُ', 'Al-Mubin', 'The Manifest Truth', [(24, 25, 'المبين')])
n('burhan', 'الْبُرْهَانُ', 'Al-Burhan', 'The Proof', [], 'Its source is the list in Sunan Ibn Majah 3861.', 'Not found in the Qur\'an as a name.')
n('shadid', 'الشَّدِيدُ', 'Ash-Shadid', 'The Severe', [(2, 165, 'شديد')])
n('waqi', 'الْوَاقِي', 'Al-Waqi', 'The Protector', [(40, 21, 'واق')])
n('dhulquwwa', 'ذُو الْقُوَّةِ', 'Dhu al-Quwwah', 'The Possessor of Strength', [(51, 58, 'ذو القوه')])
n('qaim', 'الْقَائِمُ', "Al-Qa'im", 'The Ever-Watchful Over Every Soul', [(13, 33, 'قايم')])
n('daim', 'الدَّائِمُ', "Ad-Da'im", 'The Everlasting', [], 'Its source is the list in Sunan Ibn Majah 3861.', 'Not found in the Qur\'an as a name.')
n('hafiz2', 'الْحَافِظُ', 'Al-Haafiz', 'The Guardian', [(12, 64, 'حفظا')])
n('fatir', 'الْفَاطِرُ', 'Al-Fatir', 'The Originator', [(6, 14, 'فاطر')])
n('sami2', 'السَّامِعُ', "As-Saami'", 'The Hearer', [], 'Its source is the list in Sunan Ibn Majah 3861.', 'The Qur\'an uses the related form as-Sami\'.')
n('munim', 'الْمُنْعِمُ', "Al-Mun'im", 'The Bestower of Blessings', [], '',
  'Kanz al-\'Ummal 1937: in brackets after at-Tawwab, in al-Tirmidhi\'s narration as al-Muttaqi al-Hindi gives it (from al-Tirmidhi, Ibn Hibban, al-Hakim and al-Bayhaqi\'s Shu\'ab al-Iman). Not in the texts of al-Tirmidhi 3507, Ibn Hibban 808 or al-Hakim 41. Al-Bayhaqi also reports, with a broken chain (munqati\'), that when something pleased the Prophet (peace be upon him) he said: "Praise be to Allah, al-Mun\'im al-Mufdil, by whose blessing good things are completed" (al-Asma\' wa al-Sifat 150).')
n('muti', 'الْمُعْطِي', "Al-Mu'ti", 'The Giver', [], 'Sahih al-Bukhari 844 (with al-Mani\').')
n('kafi', 'الْكَافِي', 'Al-Kafi', 'The Sufficient', [(39, 36, 'بكاف')])
n('abad', 'الْأَبَدُ', 'Al-Abad', 'The Eternal', [], 'Its source is the list in Sunan Ibn Majah 3861.', 'Not found in the Qur\'an as a name.')
n('aalim', 'الْعَالِمُ', "Al-'Aalim", 'The Knower', [(6, 73, 'علم الغيب')])
n('sadiq', 'الصَّادِقُ', 'As-Sadiq', 'The Truthful', [(6, 146, 'لصدقون')])
n('munir', 'الْمُنِيرُ', 'Al-Munir', 'The Illuminator', [], 'Its source is the list in Sunan Ibn Majah 3861.', 'Related in meaning to an-Nur (24:35).')
n('tamm', 'التَّامُّ', 'At-Tamm', 'The Complete', [], 'Its source is the list in Sunan Ibn Majah 3861.', 'Not found in the Qur\'an as a name.')
n('qadim', 'الْقَدِيمُ', 'Al-Qadim', 'The Ancient Without Beginning', [], 'Its source is the list in Sunan Ibn Majah 3861.', 'Not found in the Qur\'an as a name.')
n('witr', 'الْوِتْرُ', 'Al-Witr', 'The Single', [], 'Sahih al-Bukhari 6410: "He is single (witr) and loves what is single."')

# Names in Ibn Hajar's list (Fath al-Bari, Kitab al-Da'awat) that are in neither narration.
n('muhit', 'الْمُحِيطُ', 'Al-Muhit', 'The All-Encompassing', [(4, 126, 'محيطا'), (41, 54, 'محيط')])
n('qadir_q', 'الْقَدِيرُ', 'Al-Qadeer', 'The All-Powerful', [(30, 54, 'القدير'), (2, 20, 'قدير')])
n('mawla', 'الْمَوْلَى', 'Al-Mawla', 'The Protector', [(8, 40, 'المولي'), (22, 78, 'المولي')])
n('nasir', 'النَّصِيرُ', 'An-Nasir', 'The Helper', [(8, 40, 'النصير'), (4, 45, 'نصيرا')])
n('maalik', 'الْمَالِكُ', 'Al-Maalik', 'The Owner', [(1, 4, 'ملك'), (3, 26, 'ملك الملك')])
n('shakir', 'الشَّاكِرُ', 'Ash-Shakir', 'The Grateful', [(2, 158, 'شاكر'), (4, 147, 'شاكرا')])
n('mustaan', 'الْمُسْتَعَانُ', "Al-Musta'an", 'The One Whose Help Is Sought', [(12, 18, 'المستعان'), (21, 112, 'المستعان')])
n('ghafir', 'الْغَافِرُ', 'Al-Ghafir', 'The Forgiver', [(40, 3, 'غافر')])
n('kafil', 'الْكَفِيلُ', 'Al-Kafil', 'The Surety', [(16, 91, 'كفيلا')])
n('ghalib', 'الْغَالِبُ', 'Al-Ghalib', 'The Prevailing', [(12, 21, 'غالب')])
n('rafi2', 'الرَّفِيعُ', "Ar-Rafee'", 'The Exalted in Rank', [(40, 15, 'رفيع')])
n('maleek', 'الْمَلِيكُ', 'Al-Maleek', 'The Sovereign', [(54, 55, 'مليك')])
n('khallaq', 'الْخَلَّاقُ', 'Al-Khallaq', 'The Ever-Creating', [(15, 86, 'الخلق'), (36, 81, 'الخلق')])
n('akram', 'الْأَكْرَمُ', 'Al-Akram', 'The Most Generous', [(96, 3, 'الاكرم')])
n('ala', 'الْأَعْلَى', "Al-A'la", 'The Most High', [(87, 1, 'الاعلي'), (92, 20, 'الاعلي')])
n('hafi', 'الْحَفِيُّ', 'Al-Hafiyy', 'The Ever-Gracious', [(19, 47, 'حفيا')])
n('ilah', 'الْإِلَٰهُ', 'Al-Ilah', 'The God', [(2, 163, 'اله وحد'), (114, 3, 'اله')])

# ---- Lists ----
TIRMIDHI = ['allah', 'rahman', 'rahim', 'malik', 'quddus', 'salam', 'mumin', 'muhaymin', 'aziz', 'jabbar', 'mutakabbir',
            'khaliq', 'bari', 'musawwir', 'ghaffar', 'qahhar', 'wahhab', 'razzaq', 'fattah', 'alim', 'qabid', 'basit',
            'khafid', 'rafi', 'muizz', 'mudhill', 'sami', 'basir', 'hakam', 'adl', 'latif', 'khabir', 'halim', 'azim',
            'ghafur', 'shakur', 'ali', 'kabir', 'hafiz', 'muqit', 'hasib', 'jalil', 'karim', 'raqib', 'mujib', 'wasi',
            'hakim', 'wadud', 'majid', 'baith', 'shahid', 'haqq', 'wakil', 'qawi', 'matin', 'waliyy', 'hamid', 'muhsi',
            'mubdi', 'muid', 'muhyi', 'mumit', 'hayy', 'qayyum', 'wajid', 'maajid', 'wahid', 'samad', 'qadir',
            'muqtadir', 'muqaddim', 'muakhkhir', 'awwal', 'akhir', 'zahir', 'batin', 'waali', 'mutaali', 'barr',
            'tawwab', 'muntaqim', 'afuww', 'rauf', 'malikmulk', 'dhuljalal', 'muqsit', 'jami', 'ghani', 'mughni', 'mani',
            'darr', 'nafi', 'nur', 'hadi', 'badi', 'baqi', 'warith', 'rashid', 'sabur']

# Ibn Majah 3861, in order; the narration repeats ar-Rahim and as-Samad, shown once here.
IBN_MAJAH = ['allah', 'wahid', 'samad', 'awwal', 'akhir', 'zahir', 'batin', 'khaliq', 'bari', 'musawwir', 'malik', 'haqq',
             'salam', 'mumin', 'muhaymin', 'aziz', 'jabbar', 'mutakabbir', 'rahman', 'rahim', 'latif', 'khabir', 'sami',
             'basir', 'alim', 'azim', 'baarr', 'mutaali', 'jalil', 'jamil', 'hayy', 'qayyum', 'qadir', 'qahir', 'ali',
             'hakim', 'qarib', 'mujib', 'ghani', 'wahhab', 'wadud', 'shakur', 'maajid', 'wajid', 'waali', 'rashid2',
             'afuww', 'ghafur', 'halim', 'karim', 'tawwab', 'rabb', 'majid', 'waliyy', 'shahid', 'mubin', 'burhan',
             'rauf', 'mubdi', 'muid', 'baith', 'warith', 'qawi', 'shadid', 'darr', 'nafi', 'baqi', 'waqi', 'khafid',
             'rafi', 'qabid', 'basit', 'muizz', 'mudhill', 'muqsit', 'razzaq', 'dhulquwwa', 'matin', 'qaim', 'daim',
             'hafiz2', 'wakil', 'fatir', 'sami2', 'muti', 'muhyi', 'mumit', 'mani', 'jami', 'hadi', 'kafi', 'abad',
             'aalim', 'sadiq', 'nur', 'munir', 'tamm', 'qadim', 'witr', 'ahad']

# Ibn Hajar al-'Asqalani, Fath al-Bari, Kitab al-Da'awat (on Sahih al-Bukhari 6410): ninety-nine names found
# in the Qur'an in the form of a name. He kept al-Tirmidhi's names that are in the Qur'an, replaced the 27 that
# are not with 27 that are, and gave the whole list in this order "so that it may be memorised".
IBN_HAJAR = ['allah', 'rahman', 'rahim', 'malik', 'quddus', 'salam', 'mumin', 'muhaymin', 'aziz', 'jabbar',
             'mutakabbir', 'khaliq', 'bari', 'musawwir', 'ghaffar', 'qahhar', 'tawwab', 'wahhab', 'khallaq', 'razzaq',
             'fattah', 'alim', 'halim', 'azim', 'wasi', 'hakim', 'hayy', 'qayyum', 'sami', 'basir', 'latif', 'khabir',
             'ali', 'kabir', 'muhit', 'qadir_q', 'mawla', 'nasir', 'karim', 'raqib', 'qarib', 'mujib', 'wakil', 'hasib',
             'hafiz', 'muqit', 'wadud', 'majid', 'warith', 'shahid', 'waliyy', 'hamid', 'haqq', 'mubin', 'qawi',
             'matin', 'ghani', 'maalik', 'shadid', 'qadir', 'muqtadir', 'qahir', 'kafi', 'shakir', 'mustaan', 'fatir',
             'badi', 'ghafir', 'awwal', 'akhir', 'zahir', 'batin', 'kafil', 'ghalib', 'hakam', 'aalim', 'rafi2',
             'hafiz2', 'muntaqim', 'qaim', 'muhyi', 'jami', 'maleek', 'mutaali', 'nur', 'hadi', 'ghafur', 'shakur',
             'afuww', 'rauf', 'akram', 'ala', 'barr', 'hafi', 'rabb', 'ilah', 'wahid', 'ahad', 'samad']

# The common recitation: al-Tirmidhi's order as most widely printed and recited, with al-Ahad after al-Wahid
# (al-Ahad: Qur'an 112:1, and in Ibn Majah's narration). Allah is counted as name 1, as in al-Tirmidhi, so 100 in all.
COMMON = ['allah'] + [k for k in TIRMIDHI[1:]]
COMMON.insert(COMMON.index('samad'), 'ahad')

# The custom list (Mishkat Taiba): Allah, then the common 99 with al-Ahad, al-Muntaqim after ar-Ra'uf.
# Mishkat Taiba: as recited in class (recording of 15 December 2026). Al-Tirmidhi's order with al-Ahad after
# al-Wahid, al-Mun'im after at-Tawwab, ar-Rabb before al-Muqsit and al-Mu'ti before al-Mani'. 103 names with Allah.
CUSTOM = ['allah'] + list(TIRMIDHI[1:])
CUSTOM.insert(CUSTOM.index('samad'), 'ahad')
CUSTOM.insert(CUSTOM.index('muntaqim'), 'munim')
CUSTOM.insert(CUSTOM.index('muqsit'), 'rabb')
CUSTOM.insert(CUSTOM.index('mani'), 'muti')

# Combined: every name from every list, Tirmidhi's order first, then those only in Ibn Majah, then Ibn Hajar.
COMBINED = ['allah'] + [k for k in TIRMIDHI[1:]]
COMBINED.insert(COMBINED.index('samad'), 'ahad')
COMBINED += [k for k in IBN_MAJAH if k not in COMBINED]
COMBINED += [k for k in IBN_HAJAR if k not in COMBINED]   # then those only in Ibn Hajar's list
COMBINED += [k for k in CUSTOM if k not in COMBINED]      # then al-Mun'im, from the Mishkat Taiba list

LISTS = [
    dict(id='common', title="Common recitation, based on al-Tirmidhi", short='Common', allah_numbered=True, names=COMMON,
         source="Jami' at-Tirmidhi 3507, as commonly recited, with al-Ahad after al-Wahid"),
    dict(id='tirmidhi', title="Imam al-Tirmidhi's narration", short='Tirmidhi', allah_numbered=True, names=TIRMIDHI,
         source="Jami' at-Tirmidhi 3507"),
    dict(id='ibnmajah', title="Imam Ibn Majah's narration", short='Ibn Majah', allah_numbered=True, names=IBN_MAJAH,
         source='Sunan Ibn Majah 3861'),
    dict(id='ibnhajar', title="Ibn Hajar al-'Asqalani's list from the Qur'an", short='Ibn Hajar', allah_numbered=True,
         names=IBN_HAJAR, source="Ibn Hajar, Fath al-Bari, Kitab al-Da'awat, on Sahih al-Bukhari 6410"),
    dict(id='mishkat', title='Mishkat Taiba custom list', short='Mishkat Taiba', allah_numbered=True, names=CUSTOM,
         source="Al-Tirmidhi's order, with al-Ahad, al-Mun'im, ar-Rabb and al-Mu'ti, as recited at Mishkat Taiba"),
    dict(id='combined', title='All names from every list', short='Combined', allah_numbered=False, names=COMBINED,
         source="Jami' at-Tirmidhi 3507, Sunan Ibn Majah 3861, Ibn Hajar's list and the Mishkat Taiba list together"),
]

if __name__ == '__main__':
    bad = 0
    for k, e in N.items():
        for s, a, w in e['quran']:
            v = VERSE.get((s, a))
            if v is None or fold(w) not in fold(v):
                bad += 1
                print('NOT FOUND', k, f'{s}:{a}', w, '|', fold(v or '')[:90])
    print('names', len(N), 'quran refs checked, problems:', bad)
    for L in LISTS:
        assert len(set(L['names'])) == len(L['names']), L['id']
        for k in L['names']:
            assert k in N, (L['id'], k)
        print(L['id'], len(L['names']))
