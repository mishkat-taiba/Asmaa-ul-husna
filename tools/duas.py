"""Du'as for each name, only from the Qur'an or hadith. Arabic is cut from the source text itself:
Qur'an from quran-json (Uthmani), hadith from github.com/fawazahmed0/hadith-api (numbering as sunnah.com).
A du'a counts for a name when it contains the Name or a word from its root, said to or of Allah in calling on Him."""
import json, os, unicodedata, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from catalogue import Q

def strip(t):
    t = unicodedata.normalize('NFD', t)
    o = []
    for c in t:
        if unicodedata.combining(c) or c in '‏ۥۦ': continue
        c = {'ٱ': '', 'أ': '', 'إ': '', 'آ': '', 'ا': '', 'ء': '', 'ئ': 'ي', 'ؤ': 'و', 'ى': 'ي', 'ة': 'ه', 'ـ': '', '،': '', '\u200f': ''}.get(c, c)
        o.append(c)
    return ''.join(o)

def cut(text, start, end, after=None):
    """The part of text from phrase start to phrase end, matched without vowel marks or alefs,
    widened to whole words. after: a phrase that must come before start."""
    t = unicodedata.normalize('NFC', text)
    keep, s = [], []
    for i, c in enumerate(t):
        for ch in strip(c):
            s.append(ch); keep.append(i)
    s = ''.join(s)
    a0 = s.find(strip(after)) + len(strip(after)) if after else 0
    assert a0 >= 0
    a = s.find(strip(start), a0); assert a >= 0, ('start not found', start)
    b = s.find(strip(end), a)
    assert b >= 0, ('end not found', end)
    i = keep[a]; j = keep[b + len(strip(end)) - 1] + 1
    stop = ' \u060c.,:;"\u200f\u06d6\u06d7\u06d8\u06d9\u06da\u06db'
    while i > 0 and t[i - 1] not in stop: i -= 1
    while j < len(t) and t[j] not in stop: j += 1
    return t[i:j].strip()

HADITH_DIR = os.environ.get('HADITH_DIR', '/home/claude/dl/hadith')
_h = {}
def hadith(book, num):
    if book not in _h:
        _h[book] = {str(x.get('arabicnumber', x['hadithnumber'])).split('.')[0]: x for x in reversed(json.load(open(f'{HADITH_DIR}/{book}.json'))['hadiths'])}
    return _h[book][str(num)]

VERSE = {(s['id'], v['id']): v['text'] for s in Q for v in s['verses']}
BOOK = {'bukhari': 'Sahih al-Bukhari', 'muslim': 'Sahih Muslim', 'abudawud': 'Sunan Abi Dawud', 'tirmidhi': "Jami' at-Tirmidhi"}

# (source, start, end, English, note)
D = {
 'q2_127': (('q', 2, 127), 'ربنا تقبل منا', 'السميع العليم', 'Our Lord, accept from us. You are the All-Hearing, the All-Knowing.', 'The du\'a of Ibrahim and Isma\'il as they raised the House.'),
 'q3_8': (('q', 3, 8), 'ربنا لا تزغ', 'انت الوهاب', 'Our Lord, do not let our hearts swerve after You have guided us, and grant us mercy from Yourself. You are the Bestower.', ''),
 'q3_9': (('q', 3, 9), 'ربنا انك جامع', 'الميعاد', 'Our Lord, You will gather mankind for a Day about which there is no doubt. Allah does not fail His promise.', ''),
 'q3_26': (('q', 3, 26), 'اللهم', 'قدير', 'O Allah, Owner of all sovereignty. You give sovereignty to whom You will and take it from whom You will. You honour whom You will and humble whom You will. In Your hand is all good. You have power over all things.', ''),
 'q5_114': (('q', 5, 114), 'اللهم ربنا', 'الرازقين', 'O Allah, our Lord, send down to us a table spread from heaven, to be a festival for the first and last of us and a sign from You, and provide for us. You are the best of providers.', "The du'a of 'Isa (peace be upon him)."),
 'q5_117': (('q', 5, 117), 'فلما توفيتني', 'شهيد', 'When You took me up, You were the Watcher over them, and You are Witness over all things.', "'Isa (peace be upon him) speaking to Allah."),
 'q7_89': (('q', 7, 89), 'ربنا افتح', 'الفاتحين', 'Our Lord, judge between us and our people in truth. You are the best of judges.', "The du'a of Shu'ayb (peace be upon him)."),
 'q7_155': (('q', 7, 155), 'انت ولينا', 'الغافرين', 'You are our Protector, so forgive us and have mercy on us. You are the best of those who forgive.', "The du'a of Musa (peace be upon him)."),
 'q12_101': (('q', 12, 101), 'فاطر السماوات', 'بالصالحين', 'Originator of the heavens and the earth, You are my Protector in this world and the Hereafter. Let me die a Muslim and join me with the righteous.', "The du'a of Yusuf (peace be upon him)."),
 'q18_10': (('q', 18, 10), 'ربنا اتنا', 'رشدا', 'Our Lord, grant us mercy from Yourself and set right for us our affair.', 'The du\'a of the young men of the Cave.'),
 'q21_89': (('q', 21, 89), 'رب لا تذرني', 'الوارثين', 'My Lord, do not leave me alone, and You are the best of inheritors.', "The du'a of Zakariyya (peace be upon him)."),
 'q39_46': (('q', 39, 46), 'اللهم', 'يختلفون', 'O Allah, Originator of the heavens and the earth, Knower of the unseen and the seen, You will judge between Your servants in what they used to differ over.', ''),
 'q40_7': (('q', 40, 7), 'ربنا وسعت', 'الجحيم', 'Our Lord, You encompass all things in mercy and knowledge, so forgive those who repent and follow Your way, and protect them from the punishment of Hellfire.', 'The du\'a of the angels who bear the Throne.'),
 'q59_10': (('q', 59, 10), 'ربنا اغفر لنا', 'رحيم', 'Our Lord, forgive us and our brothers who went before us in faith, and put no rancour in our hearts towards those who believe. Our Lord, You are Kind and Merciful.', ''),
 'q60_5': (('q', 60, 5), 'ربنا لا تجعلنا', 'الحكيم', 'Our Lord, do not make us a trial for those who disbelieve, and forgive us, our Lord. You are the Mighty, the Wise.', "The du'a of Ibrahim (peace be upon him) and those with him."),
 'q66_8': (('q', 66, 8), 'ربنا اتمم', 'قدير', 'Our Lord, perfect our light for us and forgive us. You have power over all things.', 'The du\'a of the believers on the Day of Judgement.'),
 'q2_286': (('q', 2, 286), 'ربنا لا تؤاخذنا', 'الكافرين', 'Our Lord, do not take us to task if we forget or make a mistake. Our Lord, do not lay on us a burden like the one You laid on those before us. Our Lord, do not lay on us what we cannot bear. Pardon us, forgive us and have mercy on us. You are our Protector, so help us against the disbelieving people.', 'The closing du\'a of Surah al-Baqarah.'),
 'q21_112': (('q', 21, 112), 'رب احكم', 'تصفون', 'My Lord, judge with truth. Our Lord is the Most Merciful, whose help is sought against what you describe.', 'The du\'a of the Prophet (peace be upon him) at the end of Surah al-Anbiya\'.'),
 'q40_44': (('q', 40, 44), 'وافوض', 'بالعباد', 'I entrust my affair to Allah. Allah is All-Seeing of His servants.', "The words of the believer among Pharaoh's people, entrusting his affair to Allah."),
 'q2_201': (('q', 2, 201), 'ربنا اتنا', 'النار', 'Our Lord, give us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.', ''),
 'b834': (('h', 'bukhari', 834), 'اللهم اني ظلمت', 'الغفور الرحيم', 'O Allah, I have wronged myself greatly, and none forgives sins but You. So forgive me with forgiveness from You, and have mercy on me. You are the Forgiving, the Merciful.', 'Taught by the Prophet (peace be upon him) to Abu Bakr for his prayer.'),
 'b844': (('h', 'bukhari', 844), 'لا اله الا الله وحده', 'منك الجد', 'There is no god but Allah alone, with no partner. His is the dominion and His the praise, and He has power over all things. O Allah, none can withhold what You give, and none can give what You withhold, and the wealth of the wealthy does not avail him against You.', 'Said by the Prophet (peace be upon him) after each obligatory prayer.'),
 'b1120': (('h', 'bukhari', 1120), 'اللهم لك الحمد انت قيم', 'المؤخر لا اله الا انت', 'O Allah, to You belongs all praise. You are the Sustainer of the heavens and the earth and all in them. To You belongs the dominion of the heavens and the earth and all in them. You are the Light of the heavens and the earth. You are the Truth. Your promise is true, the meeting with You is true, Your word is true, Paradise is true, the Fire is true, the prophets are true, Muhammad is true, and the Hour is true. O Allah, to You I submit, in You I believe, on You I rely, to You I turn, by You I argue, and to You I bring judgement. So forgive me what I have done before and after, in secret and in the open. You are the One who brings forward and the One who puts back. There is no god but You.', 'Said by the Prophet (peace be upon him) when he rose at night for prayer.'),
 'b3370': (('h', 'bukhari', 3370), 'اللهم صل على محمد', 'حميد مجيد', 'O Allah, send blessings on Muhammad and the family of Muhammad, as You sent blessings on Ibrahim and the family of Ibrahim. You are Praiseworthy, Glorious. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim. You are Praiseworthy, Glorious.', 'The salawat taught by the Prophet (peace be upon him).'),
 'b4563': (('h', 'bukhari', 4563), 'حسبنا الله', 'الوكيل', 'Allah is sufficient for us, and He is the best Disposer of affairs.', 'Said by Ibrahim when thrown into the fire, and by the Prophet (peace be upon him) when told the people had gathered against him.'),
 'b6312': (('h', 'bukhari', 6312), 'الحمد لله الذي احيانا', 'النشور', 'Praise be to Allah, who gave us life after He had given us death, and to Him is the rising.', 'Said by the Prophet (peace be upon him) on waking.'),
 'b6346': (('h', 'bukhari', 6346), 'لا اله الا الله العظيم', 'العرش الكريم', 'There is no god but Allah, the Mighty, the Forbearing. There is no god but Allah, Lord of the mighty Throne. There is no god but Allah, Lord of the heavens, Lord of the earth, and Lord of the noble Throne.', 'Said by the Prophet (peace be upon him) in times of distress.'),
 'm487': (('h', 'muslim', 487), 'سبوح', 'والروح', 'All-Glorious, All-Holy, Lord of the angels and the Spirit.', 'Said by the Prophet (peace be upon him) in bowing and prostration.'),
 'm591': (('h', 'muslim', 591), 'اللهم انت السلام', 'والاكرام', 'O Allah, You are Peace, and from You comes peace. Blessed are You, Owner of majesty and honour.', 'Said by the Prophet (peace be upon him) after finishing each prayer.'),
 'm601': (('h', 'muslim', 601), 'الله اكبر كبيرا', 'واصيلا', 'Allah is the Greatest, greatly. Much praise be to Allah. Glory be to Allah, morning and evening.', 'A man said this in prayer, and the Prophet (peace be upon him) said the gates of heaven were opened for it.'),
 'm771': (('h', 'muslim', 771), 'اللهم انت الملك', 'الذنوب الا انت', 'O Allah, You are the King, there is no god but You. You are my Lord and I am Your servant. I have wronged myself and I admit my sin, so forgive all my sins; none forgives sins but You.', "Part of the Prophet's opening du'a in prayer."),
 'm771s': (('h', 'muslim', 771), 'سجد وجهي', 'الخالقين', 'My face prostrates to the One who created it and shaped it, and brought forth its hearing and sight. Blessed is Allah, the best of creators.', 'Said by the Prophet (peace be upon him) in prostration.'),
 'm772': (('h', 'muslim', 772), 'سبحان ربي الاعلى', 'الاعلى', 'Glory be to my Lord, the Most High.', 'Said by the Prophet (peace be upon him) in prostration.'),
 'm2713': (('h', 'muslim', 2713), 'اللهم انت الاول', 'دونك شيء', 'O Allah, You are the First, there is nothing before You. You are the Last, there is nothing after You. You are the Manifest, there is nothing above You. You are the Hidden, there is nothing beyond You.', 'Part of the du\'a the Prophet (peace be upon him) taught for going to sleep.'),
 'd873': (('h', 'abudawud', 873), 'سبحان ذي الجبروت', 'والعظمة', 'Glory be to the Owner of might, dominion, grandeur and majesty.', 'Said by the Prophet (peace be upon him) in bowing and prostration.'),
 'd1173': (('h', 'abudawud', 1173), 'اللهم انت الله', 'الى حين', 'O Allah, You are Allah, there is no god but You. You are the Rich and we are the poor. Send down rain upon us, and make what You send down a strength and provision for a while.', 'From the Prophet\'s du\'a for rain.'),
 'd1425': (('h', 'abudawud', 1425), 'اللهم اهدني', 'وتعاليت', 'O Allah, guide me among those You have guided, grant me well-being among those You have granted well-being, take me into Your care among those You have taken into Your care, bless me in what You have given, and protect me from the evil of what You have decreed. You decree, and none decrees over You. Whoever You befriend is never humbled. Blessed are You, our Lord, and Exalted.', 'Taught by the Prophet (peace be upon him) to al-Hasan for the witr prayer.'),
 'd1493': (('h', 'abudawud', 1493), 'اللهم اني اسالك', 'كفوا احد', 'O Allah, I ask You, as I bear witness that You are Allah, there is no god but You, the One, the Self-Sufficient, who does not beget and was not begotten, and to whom no one is equal.', 'The Prophet (peace be upon him) said this man had asked Allah by His Greatest Name.'),
 'd1495': (('h', 'abudawud', 1495), 'اللهم اني اسالك', 'يا قيوم', 'O Allah, I ask You, for Yours is the praise, there is no god but You, the Bestower of favour, Originator of the heavens and the earth, Owner of majesty and honour, O Living, O Self-Sustaining.', 'The Prophet (peace be upon him) said this man had called on Allah by His Greatest Name.'),
 'd1516': (('h', 'abudawud', 1516), 'رب اغفر لي', 'الرحيم', 'My Lord, forgive me and accept my repentance. You are the Accepter of repentance, the Merciful.', 'Said by the Prophet (peace be upon him) a hundred times in one sitting.'),
 'd5074': (('h', 'abudawud', 5074), 'وامن روعاتي', 'من تحتي', 'O Allah, cover my faults and calm my fears. O Allah, guard me from before me and behind me, from my right and my left, and from above me. I seek refuge in Your greatness from being taken unawares from beneath me.', "From the Prophet's morning and evening du'a."),
 'd5090': (('h', 'abudawud', 5090), 'اللهم عافني في بدني', 'في بصري', 'O Allah, grant me well-being in my body. O Allah, grant me well-being in my hearing. O Allah, grant me well-being in my sight.', "From the Prophet's morning and evening du'a."),
 't3513': (('h', 'tirmidhi', 3513), 'اللهم انك عفو', 'فاعف عني', 'O Allah, You are Pardoning and Generous, You love to pardon, so pardon me.', "Taught by the Prophet (peace be upon him) to 'A'isha for Laylat al-Qadr."),
 't3513k': (('h', 'tirmidhi', 3513), 'اللهم انك عفو', 'فاعف عني', 'O Allah, You are Pardoning and Generous, You love to pardon, so pardon me.', "Taught by the Prophet (peace be upon him) to 'A'isha for Laylat al-Qadr. The word karim (Generous) is in the printed text of al-Tirmidhi; other narrations of this du'a, such as Ibn Majah's, are without it."),
 't3524': (('h', 'tirmidhi', 3524), 'يا حي يا قيوم', 'استغيث', 'O Living, O Self-Sustaining, by Your mercy I seek help.', 'Said by the Prophet (peace be upon him) when something distressed him.'),
 't3563': (('h', 'tirmidhi', 3563), 'اللهم اكفني', 'سواك', 'O Allah, suffice me with what You have made lawful against what You have made unlawful, and make me free of need, by Your bounty, of all but You.', "Taught by the Prophet (peace be upon him) to 'Ali, who taught it to a man in debt."),
}

NAME_DUA = {
 'allah': 'd1493', 'rahman': None, 'rahim': 'b834', 'malik': 'm771', 'quddus': 'm487', 'salam': 'm591', 'mumin': 'd5074',
 'aziz': 'q60_5', 'jabbar': 'd873', 'mutakabbir': 'd873', 'khaliq': 'm771s', 'musawwir': 'm771s', 'ghaffar': 'b834',
 'wahhab': 'q3_8', 'razzaq': 'q5_114', 'fattah': 'q7_89', 'alim': 'q2_127', 'muizz': 'q3_26', 'mudhill': 'q3_26',
 'sami': 'q2_127', 'basir': 'q40_44', 'hakam': 'q39_46', 'halim': 'b6346', 'azim': 'b6346', 'ghafur': 'b834',
 'ali': 'm772', 'kabir': 'm601', 'hafiz': 'd5074', 'hasib': 'b4563', 'jalil': 'm591', 'karim': 't3513k',
 'raqib': 'q5_117', 'wasi': 'q40_7', 'hakim': 'q60_5', 'majid': 'b3370', 'shahid': 'q5_117', 'haqq': 'b1120',
 'wakil': 'b4563', 'waliyy': 'q7_155', 'hamid': 'b3370', 'muhyi': 'b6312', 'mumit': 'b6312', 'hayy': 't3524',
 'qayyum': 't3524', 'maajid': 'b3370', 'wahid': 'b844', 'ahad': 'd1493', 'samad': 'd1493', 'qadir': 'b844',
 'muqtadir': 'b844', 'muqaddim': 'b1120', 'muakhkhir': 'b1120', 'awwal': 'm2713', 'akhir': 'm2713', 'zahir': 'm2713',
 'batin': 'm2713', 'mutaali': 'd1425', 'tawwab': 'd1516', 'afuww': 't3513', 'rauf': 'q59_10', 'malikmulk': 'q3_26',
 'dhuljalal': 'm591', 'jami': 'q3_9', 'ghani': 'd1173', 'mughni': 't3563', 'mani': 'b844', 'nur': 'b1120',
 'hadi': 'd1425', 'badi': 'd1495', 'warith': 'q21_89', 'rashid': 'q18_10', 'rashid2': 'q18_10', 'rabb': 'q2_201',
 'waqi': 'q2_201', 'fatir': 'q12_101', 'aalim': 'q39_46', 'tamm': 'q66_8', 'hafiz2': 'd5074', 'sami2': 'q2_127',
 'muti': 'b844', 'qaim': 't3524',
 'qadir_q': 'b844', 'khallaq': 'm771s', 'maalik': 'q3_26', 'maleek': 'm771', 'ala': 'm772', 'ghafir': 'b834',
 'mawla': 'q2_286', 'nasir': 'q2_286', 'ilah': 'd1493', 'mustaan': 'q21_112',
}

def build():
    out = {}
    for did, ((kind, *src), start, end, en, note) in D.items():
        if kind == 'q':
            s, a = src
            ar = cut(VERSE[(s, a)], start, end)
            ref = f"Qur'an {s}:{a}"
        else:
            book, num = src
            h = hadith(book, num)
            ar = cut(h['text'], start, end)
            if did == 'd5074':   # the narrator's aside on 'awrati / 'awrati is left out
                ar = 'اللَّهُمَّ اسْتُرْ عَوْرَاتِي ' + ar
            grade = ''
            if book in ('abudawud', 'tirmidhi'):
                gs = [g['grade'] for g in h.get('grades', []) if 'Albani' in g.get('name', '')] or [g['grade'] for g in h.get('grades', [])]
                if gs: grade = f' ({gs[0].lower()})'
            ref = f'{BOOK[book]} {num}{grade}'
        ar = ar.replace('\ufffd\ufffd', 'و').replace('\u200f', '')   # one damaged waw in the Bukhari 834 file
        ar = ' '.join(w for w in ar.split() if w not in ('.', '،.'))
        out[did] = {'arabic': ar, 'translation': en, 'note': note, 'reference': ref}
    return out

if __name__ == '__main__':
    o = build()
    for k, v in o.items(): print(k, '|', v['reference'], '|', v['arabic'][:140])
