const fs = require('fs');
const {
  Document, Packer, Paragraph, TextRun, Table, TableRow, TableCell, WidthType, ShadingType,
  HeadingLevel, AlignmentType, LevelFormat, PageBreak, BorderStyle, Footer, PageNumber,
} = require('docx');

const D = JSON.parse(fs.readFileSync(__dirname + '/data.json', 'utf8'));
const DU = JSON.parse(fs.readFileSync(__dirname + '/duas.json', 'utf8'));
const FONT = 'Arial', AR = 'Arial';
const W = 9360; // content width in DXA (US Letter, 1 inch margins)

const p = (text, opts = {}) => new Paragraph({ spacing: { after: 120 }, ...opts, children: [new TextRun({ text, font: FONT, size: 22, ...(opts.run || {}) })] });
const runs = (parts, opts = {}) => new Paragraph({ spacing: { after: 120 }, ...opts, children: parts.map(x => typeof x === 'string' ? new TextRun({ text: x, font: FONT, size: 22 }) : new TextRun({ font: FONT, size: 22, ...x })) });
const h1 = t => new Paragraph({ heading: HeadingLevel.HEADING_1, children: [new TextRun(t)] });
const h2 = t => new Paragraph({ heading: HeadingLevel.HEADING_2, children: [new TextRun(t)] });
const h3 = t => new Paragraph({ heading: HeadingLevel.HEADING_3, children: [new TextRun(t)] });
const bullet = (parts) => new Paragraph({ numbering: { reference: 'b', level: 0 }, spacing: { after: 60 },
  children: (Array.isArray(parts) ? parts : [parts]).map(x => typeof x === 'string' ? new TextRun({ text: x, font: FONT, size: 22 }) : new TextRun({ font: FONT, size: 22, ...x })) });
const small = (text) => new Paragraph({ spacing: { after: 80 }, children: [new TextRun({ text, font: FONT, size: 18 })] });
const label = (l, text) => new Paragraph({ spacing: { after: 80 }, children: [
  new TextRun({ text: l + ': ', font: FONT, size: 18, bold: true }), new TextRun({ text, font: FONT, size: 18 })] });

const border = { style: BorderStyle.SINGLE, size: 4, color: 'BBBBBB' };
const borders = { top: border, bottom: border, left: border, right: border };
function table(widths, header, rows) {
  const cell = (t, w, head, rtl) => new TableCell({
    width: { size: w, type: WidthType.DXA }, borders,
    shading: head ? { fill: 'E8EFE9', type: ShadingType.CLEAR, color: 'auto' } : undefined,
    margins: { top: 60, bottom: 60, left: 100, right: 100 },
    children: [new Paragraph({ alignment: rtl ? AlignmentType.RIGHT : AlignmentType.LEFT, bidirectional: !!rtl,
      children: [new TextRun({ text: String(t), font: rtl ? AR : FONT, size: rtl ? 22 : 18, bold: head, rightToLeft: !!rtl })] })],
  });
  return new Table({
    width: { size: widths.reduce((a, b) => a + b, 0), type: WidthType.DXA }, columnWidths: widths,
    rows: [new TableRow({ tableHeader: true, children: header.map((t, i) => cell(t, widths[i], true)) }),
      ...rows.map(r => new TableRow({ children: r.map((t, i) => cell(t, widths[i], false, i === 1 && /[؀-ۿ]/.test(String(t)))) }))],
  });
}

const children = [];
children.push(new Paragraph({ heading: HeadingLevel.TITLE, children: [new TextRun('Asma ul Husna app: sources and method')] }));
children.push(p('This document records where the data in the app comes from, how the counts were made, and, in the annexes, every verse that was counted or left out. Version 2.9 of the app, December 2026.'));

children.push(h1('1. Sources'));
children.push(h2('1.1 Qur\'an text'));
children.push(bullet(['quran-json, version 3.1.2, by Risan Bagja Pradana (npm package "quran-json"), licence CC BY 4.0. Uthmani script, Hafs. Used to find the names in each verse and to check every Qur\'an reference given in the app.']));
children.push(bullet(['English translation shown when a verse is opened: Marmaduke Pickthall, The Meaning of the Glorious Koran (1930), public domain; text from github.com/fawazahmed0/quran-api (edition eng-mohammedmarmadu, source tanzil.net).']));
children.push(h2('1.2 Word analysis of the Qur\'an'));
children.push(bullet(['Quranic Arabic Corpus morphology, from corpus.quran.com (Kais Dukes, University of Leeds), as published in the file quran-morphology.txt at github.com/mustafa0x/quran-morphology, licence GNU GPL. Gives the root, verb form, person and voice of every word. Used for the verb counts.']));
children.push(h2('1.3 Hadith'));
children.push(p('References checked on sunnah.com (English and Arabic text, numbering as on that site). The Arabic of every hadith du\'a in the app was cut directly from the hadith text in github.com/fawazahmed0/hadith-api (al-Bukhari, Muslim, Abu Dawud, al-Tirmidhi; numbering as on sunnah.com; gradings for Abu Dawud and al-Tirmidhi as given there from al-Albani). The Arabic of every Qur\'an du\'a was cut directly from the quran-json text (1.1).'));
[
  ['Jami\' at-Tirmidhi 3507', 'the list of names narrated by al-Walid ibn Muslim; graded weak; al-Tirmidhi called it gharib'],
  ['Sunan Ibn Majah 3861', 'the second list of names; 102 entries, ar-Rahim and as-Samad repeated, so 100 different names; graded weak'],
  ['Sahih al-Bukhari 2736 and 6410; Sahih Muslim 2677', 'Allah has ninety-nine names; whoever enumerates them enters Paradise'],
  ['Sahih al-Bukhari 6410 (English)', 'Allah is witr and loves witr (al-Witr)'],
  ['Sunan Abi Dawud 3451', 'Allah is al-Qabid, al-Basit'],
  ['Sunan Abi Dawud 4955', 'Allah is al-Hakam'],
  ['Sahih al-Bukhari 1120', 'al-Muqaddim, al-Mu\'akhkhir'],
  ['Sahih al-Bukhari 844', 'none can withhold what You give (al-Mani\', al-Mu\'ti)'],
  ['Sahih al-Bukhari 6099', 'none is more patient than Allah (as-Sabur)'],
  ['Sahih Muslim 91', 'Allah is beautiful and loves beauty (al-Jamil)'],
  ['Sahih Muslim 179', 'He lowers the scale and lifts it (al-Khafid, ar-Rafi\')'],
].forEach(([a, b]) => children.push(bullet([{ text: a, bold: true }, ': ' + b])));
children.push(h2('1.4 Ibn Hajar\'s list'));
children.push(bullet([{ text: 'Ibn Hajar al-\'Asqalani, Fath al-Bari, Kitab al-Da\'awat, on Sahih al-Bukhari 6410', bold: true }, ' (volume 11, pages 216 to 218 in the printing the digital text follows). Read in the original Arabic from the OpenITI corpus (github.com/OpenITI/0875AH, text 0852IbnHajarCasqalani.FathBari.Shamela0001673-ara1) and checked against the two other digital copies there (JK000166 and Shia001792Vols). All three give the same list of 99 names in the same order. The app uses that order. Ibn Hajar keeps al-Tirmidhi\'s names that occur in the Qur\'an in the form of a name, sets aside the 27 that do not, and adds 27 that do. The 17 names in his list that are in neither narration were added to the app: al-Muhit, al-Qadeer, al-Mawla, an-Nasir, al-Maalik, ash-Shakir, al-Musta\'an, al-Ghafir, al-Kafil, al-Ghalib, ar-Rafee\', al-Maleek, al-Khallaq, al-Akram, al-A\'la, al-Hafiyy, al-Ilah.']));
children.push(bullet('Where his short list of the 27 additions differs from the full list he gives afterwards (al-Hakim in one, al-\'Alim and al-Musta\'an in the other), the app follows the full list, which he gave "so that it may be memorised".'));
children.push(h3('The common recitation (the app\'s default list)'));
children.push(p('Al-Tirmidhi\'s names in his order (Jami\' at-Tirmidhi 3507), with al-Ahad added after al-Wahid, 100 names in all. Allah is counted as name 1, as in al-Tirmidhi\'s narration. (Printed lists vary: some set Allah apart above the list so that 99 are numbered.) Al-Ahad is in the Qur\'an (112:1) and in Ibn Majah\'s narration (Sunan Ibn Majah 3861). This order is the one most widely printed and recited. The order was checked against the hadith text; how widely each form is used was checked against general reference works and printed lists. Sectarian question-and-answer sites were not used as sources.'));
children.push(h2('1.5 Statements of scholars'));
children.push(p('Summarised in the app on the page "About the lists". These were taken from secondary sources quoting the works below, not read in the original works:'));
[
  ['al-Hakim, al-Mustadrak', 'al-Bukhari and Muslim narrated the hadith without the list, because al-Walid ibn Muslim alone narrated the list'],
  ['Ibn Hajar al-\'Asqalani, Fath al-Bari, Kitab al-Da\'awat', 'leaned towards the list being added by a narrator (mudraj); held al-Tirmidhi\'s narration to be the soundest of those with a list'],
  ['al-Nawawi, Sharh Sahih Muslim, on hadith 2677', 'the scholars agree the hadith does not limit Allah\'s names to ninety-nine'],
  ['Musnad Ahmad 3704 (numbering differs between editions)', 'the du\'a "I ask You by every name that is Yours ... or kept with Yourself in the knowledge of the unseen"'],
].forEach(([a, b]) => children.push(bullet([{ text: a, bold: true }, ': ' + b])));
children.push(h2('1.6 Explanations of the names and du\'as'));
children.push(bullet([{ text: 'al-Ghazali, al-Maqsad al-Asna fi Sharh Ma\'ani Asma\' Allah al-Husna', bold: true }, ', Arabic text edited by Bassam \'Abd al-Wahhab al-Jabi (al-Jaffan wa al-Jabi, Cyprus, 1987), from the OpenITI corpus (github.com/OpenITI/0525AH). The explanations in the app are short summaries in our own words. Al-Ghazali\'s section on the believer\'s share of each Name is summarised once, in the introduction (Part 1, chapter 4), not on each name.']));
children.push(bullet([{ text: 'al-Qurtubi, al-Asna fi Sharh Asma\' Allah al-Husna', bold: true }, ', from the OpenITI corpus (github.com/OpenITI/0675AH). Used for the introduction page on calling on Allah by His Names (the occasion of revelation of 7:180 and the views of al-Ash\'ari, al-Baqillani and al-Khattabi).']));
children.push(bullet('The explanation of every name that al-Ghazali treats is based on him. The names he does not treat (al-Ahad and most names found only in the Ibn Majah list) are marked "To be added". Al-Qurtubi\'s text was not used for them, because the digital copy has many scanning errors. Names outside al-Ghazali\'s list are explained from his own words elsewhere in the book, and each says where: al-Qadim (from al-Baqi), al-Kafi (from al-Hasib), al-Jamil (from al-Jalil), and from Ibn Hajar\'s list al-Qadeer, al-Khallaq, al-Maalik, al-Maleek, al-A\'la, al-Ghafir, ash-Shakir, al-Mawla and an-Nasir.'));
children.push(bullet('Du\'as: only from the Qur\'an or hadith. No du\'a is composed. A du\'a is given for a name when it contains that Name, or a word from its root, said of Allah. Where none was found the app says "To be added". Annex E lists the source for each name.'));
children.push(h2('1.7 Arabic mode'));
[
  'Explanations: al-Ghazali\'s own words from al-Maqsad al-Asna (the same OpenITI text as 1.6). For each name the paragraphs that explain its meaning are taken as they stand, stopping where he turns to the believer\'s share (tanbih). Nothing is reworded. Names he explains under another name say so (for example al-Qadim, from his explanation of al-Baqi). Script: tools/ghazali_ar.py.',
  'Editorial punctuation: both digital copies of al-Maqsad al-Asna (OpenITI JK000036 and Shamela0006465, both from al-Jabi\'s edition) have no punctuation in the explanations. For the name of the day on Home, the opening sentence of each explanation was marked by hand: his words exactly as they stand, with commas, semicolons, a colon and a closing full stop added. A test confirms the words are unchanged. To be reviewed by the teacher. Script: tools/ghazali_leads.py.',
  'Sources of each name, notes on the Qur\'an counts, the introduction and the notes on the lists: the English text translated into Arabic for the app, with hadith and verses quoted in their original wording. Surah names from the quran-json package. Script and text: tools/arabic.py.',
  'Verses open in Arabic only. Du\'as show the Arabic and the source, without the English.',
].forEach(t => children.push(bullet(t)));
children.push(h2('1.8 Fonts'));
children.push(bullet('Scheherazade New (shown in the app as "Naskh"): SIL Global. Noto Naskh Arabic Bold (the logo) and Noto Nastaliq Urdu: The Noto Project Authors, github.com/notofonts. Reem Kufi: github.com/aliftype/reem-kufi. All under the SIL Open Font License 1.1.'));
children.push(h2('1.9 Tools that produced the data'));
children.push(p('All in the tools folder of the GitHub repository (github.com/mishkat-taiba/Asmaa-ul-husna): catalogue.py (names, lists, sources of each name), combos.py (finding names in the text), verbs.py (verb counts), quran_study.py (counts, pairs, descriptions; writes app/src/main/assets/quran.json), gen_data.py (writes the app\'s name data and content.json), duas.py and explanations.py (du\'as and explanations), doc_data.py and sources_doc.js (this document).'));

children.push(h1('2. Method'));
children.push(h2('2.1 Counting a name'));
[
  'Only where the word refers to Allah.',
  'With and without al- counted together; case endings and prefixes (wa-, fa-, bi-, li-, la-) ignored.',
  'The exact form of the name only. A pronoun joined to the word (for example rabbuka) is not counted.',
  'The Name Allah: 2,704 times, counted with the Quranic Arabic Corpus: 2,699 as Allah and 5 as Allahumma. Allahumma is included because it is the Name itself used in calling on Him; al-Khalil and Sibawayh explained its final mim as standing in for the ya of calling (Allahumma = Ya Allah). The commonly quoted figure of 2,699 counts Allah alone. The app shows six example verses: 1:1, 2:255, 3:26, 20:14, 59:22, 112:1.',
  'Every name was then checked against the Quranic Arabic Corpus, as was done for the Name Allah, to find forms the rules above left out but that still refer to Allah. Added after reading each verse: (a) the plural of majesty, where Allah says "We": al-Qadir 23:18, 23:95, 70:40, 75:4, 77:23; al-Muqtadir 43:42; al-Khaliq 56:59; al-Hafiz 15:9, 21:82; al-\'Alim 21:51, 21:81; al-Warith 15:23, 28:58; al-Muntaqim 32:22, 43:41, 44:16; al-Mujib 37:75; as-Sadiq 6:146. (b) the name with a pronoun joined: al-Bari\' 2:54 (twice), ar-Rafi\' 3:55, al-Wali 3:122, 5:55, 6:127, 7:155, 7:196, 34:41. (c) Also found: al-Khabir 100:11 and al-Qa\'im 3:18.',
  'Rabb: 965 times, counted in all its forms with the Quranic Arabic Corpus (85 on its own, 880 joined to a pronoun such as rabbuka or rabbi). Left out: a human master or king in Surah Yusuf (12:23, 12:41, 12:42 twice, the first in 12:50) and Pharaoh\'s claim (79:24). The plural arbab is not counted.',
  'For names used mostly of Allah (for example al-Ghafur, ar-Rahim, al-\'Alim), every use was counted except the verses listed as left out, which were read and found to describe someone or something else (for example 9:128, the Prophet, peace be upon him).',
  'For names used mostly of others (for example al-Malik, al-Mu\'min, ash-Shahid, al-Wali, al-Haqq), only the verses listed as used were counted, each chosen by reading the verse.',
  'Forms the search could not reach (two-word names, other spellings) were added by hand: al-Haqq 6:62 and 10:30, al-Hadi 22:54, al-Muta\'al 13:9, al-Wal 13:11, Malik al-Mulk 3:26, Dhu al-Jalal wa-l-Ikram 55:27 and 55:78, al-Muhyi 30:50 and 41:39, al-Kafi 39:36, al-Qa\'im 13:33, Dhu al-Quwwa 51:58.',
].forEach(t => children.push(bullet(t)));
children.push(h2('2.2 Counting a verb'));
children.push(p('For each name, verbs from its root (and the verb forms that carry its meaning) were found with the Quranic Arabic Corpus. A verb was counted when Allah is its doer. This was decided by rules, not by reading each verse, so these counts need the most checking:'));
[
  'He (third person singular): the subject named after the verb is Allah or Lord; or, with no subject named, Allah or Lord comes earlier in the verse as subject or after inna (not inside a phrase such as min duni llah); or the verb follows alladhi ("He who"); or, at the start of a verse with no other subject, Allah is named in one of the two verses before.',
  'We: Allah speaking, unless the verse quotes someone else (they said, our Lord).',
  'I: when the verse has Allah speaking (My servants, My signs, O Iblis, I am Allah, or "your Lord said").',
  'You (singular): when the verse calls on Allah (Lord, O Allah), or continues a du\'a from the verse before.',
  'Passive verbs are not counted. A verb after man or ma ("whoever", "what") is not counted.',
  'Added by hand: Allah secured them (amanahum) 106:4, He proportioned you (\'adalaka) 82:7, I sent ahead (qaddamtu) 50:28.',
].forEach(t => children.push(bullet(t)));
children.push(h2('2.3 Names together and descriptions'));
children.push(p('Two names count as a pair when they stand side by side in the same state (both with al- or both without) and both were counted for Allah under 2.1. Descriptions (for example Shadid al-\'Iqab) were found by matching the words letter by letter.'));
children.push(h2('2.4 The names added from Ibn Hajar\'s list'));
[
  'Counted by the same rules as 2.1. Read verse by verse and counted only where the word refers to Allah: al-Mawla 8:40, 22:78; an-Nasir 4:45, 8:40, 22:78, 25:31; ash-Shakir 2:158, 4:147; al-Ghalib 12:21; al-A\'la 87:1, 92:20; al-Hafiyy 19:47. Left out of al-Muhit: 11:84, a day that encompasses.',
  'Al-Ilah: counted where the word itself refers to Allah, mostly "ilahun wahid", One God, and 43:84 and 114:3. Not counted: "la ilaha", there is no god; forms with a pronoun such as ilahukum; and false gods.',
  'Al-Qadeer (45 times) and al-Khallaq (2) were already counted as other forms of al-Qadir and al-Khaliq. They are now names in their own right.',
].forEach(t => children.push(bullet(t)));
children.push(h2('2.5 Names with neither form'));
children.push(p('Where a name appears neither as a name nor as a verb about Allah, the app says its source is the hadith.'));

children.push(h1('3. Results'));
children.push(table([2300, 1700, 2560, 1400, 1400], ['Name', 'Arabic', 'Lists', 'As a name', 'As a verb'],
  D.rows.map(r => [r.tr, r.ar, r.lists, r.noun, r.verb])));

children.push(new Paragraph({ children: [new PageBreak()] }));
children.push(h1('Annex A. Names: verses used and left out'));
children.push(small('Verse references are surah:ayah. A verse with two uses appears twice under used.'));
D.rows.forEach(r => {
  if (!r.nounUsed.length && !r.nounIgnored.length) return;
  children.push(h3(r.tr + '  ' + r.ar));
  if (r.note) children.push(label('Note', r.note));
  children.push(label('Used (' + r.nounUsed.length + ')', r.nounUsed.join(', ') || 'none'));
  children.push(label('Left out (' + r.nounIgnored.length + ')', r.nounIgnored.join(', ') || 'none'));
});

children.push(new Paragraph({ children: [new PageBreak()] }));
children.push(h1('Annex B. Verbs: used and left out'));
children.push(small('Each entry is the verse and the word as written in the Qur\'an. Left-out entries also show the person of the verb (3MS he, 1P we, 2MP you all, and so on).'));
D.rows.forEach(r => {
  if (!r.verbUsed.length && !r.verbIgnored.length) return;
  children.push(h3(r.tr + '  ' + r.ar));
  children.push(label('Used (' + r.verbUsed.length + ')', r.verbUsed.map(x => x[0] + ' ' + x[1]).join(';  ') || 'none'));
  children.push(label('Left out (' + r.verbIgnored.length + ')', r.verbIgnored.map(x => x[0] + ' ' + x[1] + ' (' + x[2] + ')').join(';  ') || 'none'));
});

children.push(new Paragraph({ children: [new PageBreak()] }));
children.push(h1('Annex C. Names together'));
children.push(table([3200, 900, 5260], ['Pair', 'Times', 'Verses'],
  D.pairs.map(pr => [D.tr[pr.a] + ' + ' + D.tr[pr.b], pr.count, pr.refs.join(', ')])));
children.push(h1('Annex D. Descriptions'));
children.push(table([3200, 900, 5260], ['Description', 'Times', 'Verses'],
  D.desc.map(d => [d.translit, d.count, d.refs.join(', ')])));

children.push(new Paragraph({ children: [new PageBreak()] }));
children.push(h1('Annex E. Explanations and du\'as'));
children.push(small('Explanation: al-Ghazali means the explanation is based on al-Maqsad al-Asna. Du\'a: the source of the du\'a shown on the name\'s page.'));
children.push(table([3000, 1900, 4460], ['Name', 'Explanation', 'Du\'a'], DU.map(r => [r.name, r.exp, r.dua])));
children.push(h2('Du\'as to be added'));
children.push(p(DU.filter(r => r.dua === 'To be added').map(r => r.name).join(', ') + '.'));
children.push(h2('Explanations to be added'));
children.push(p(DU.filter(r => r.exp === 'To be added').map(r => r.name).join(', ') + '.'));
children.push(h2('Considered and not used'));
[
  ['al-\'Adl', 'the du\'a "\'adlun fiyya qada\'uk" (Musnad Ahmad, from Ibn Mas\'ud). Not in the hadith files used, so its text could not be checked.'],
  ['al-Bari\'', 'no du\'a found with this Name or its root said of Allah.'],
  ['al-Qa\'im', 'Jami\' at-Tirmidhi 3524 uses al-Qayyum, a different Name from the same root, so it is shown under al-Qayyum only.'],
  ['al-Qurtubi, al-Asna', 'not used for explanations because of scanning errors in the digital text.'],
  ['as-Sa\'di, Tafsir Taysir al-Karim al-Rahman (English: Explanation to the Beautiful and Perfect Names of Allah)', 'considered as a list and not added. Ibn Hajar\'s list was chosen instead.'],
].forEach(([a, b]) => children.push(bullet([{ text: a, bold: true }, ': ' + b])));

const doc = new Document({
  creator: 'Asma ul Husna app', title: 'Sources and method',
  styles: {
    default: { document: { run: { font: FONT, size: 22 } } },
    paragraphStyles: [
      { id: 'Title', name: 'Title', basedOn: 'Normal', run: { font: FONT, size: 40, bold: true, color: '1F4D3A' }, paragraph: { spacing: { before: 0, after: 200 }, keepNext: true } },
      { id: 'Heading1', name: 'Heading 1', basedOn: 'Normal', next: 'Normal', quickFormat: true, run: { font: FONT, size: 30, bold: true, color: '1F4D3A' }, paragraph: { spacing: { before: 300, after: 120 }, keepNext: true, outlineLevel: 0 } },
      { id: 'Heading2', name: 'Heading 2', basedOn: 'Normal', next: 'Normal', quickFormat: true, run: { font: FONT, size: 25, bold: true }, paragraph: { spacing: { before: 200, after: 80 }, keepNext: true, outlineLevel: 1 } },
      { id: 'Heading3', name: 'Heading 3', basedOn: 'Normal', next: 'Normal', quickFormat: true, run: { font: FONT, size: 21, bold: true, color: '1F4D3A' }, paragraph: { spacing: { before: 160, after: 40 }, keepNext: true, outlineLevel: 2 } },
    ],
  },
  numbering: { config: [{ reference: 'b', levels: [{ level: 0, format: LevelFormat.BULLET, text: '•', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 540, hanging: 270 } } } }] }] },
  sections: [{
    properties: { page: { size: { width: 12240, height: 15840 }, margin: { top: 1440, bottom: 1440, left: 1440, right: 1440 } } },
    footers: { default: new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER, children: [new TextRun({ children: ['Page ', PageNumber.CURRENT], font: FONT, size: 16 })] })] }) },
    children,
  }],
});
Packer.toBuffer(doc).then(b => fs.writeFileSync(process.argv[2] || 'out.docx', b));
