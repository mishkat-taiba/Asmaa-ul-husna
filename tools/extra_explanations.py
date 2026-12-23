"""Explanations of four Names that al-Ghazali does not treat separately in al-Maqsad al-Asna.

Sources (OpenITI digital texts):
  al-Khattabi (d. 388 AH), Sha'n al-Du'a (0388AbuSulaymanKhattabi.ShanDuca): al-Ahad p. 83, ar-Rabb pp. 99-100, al-Mani' p. 93-94.
  al-Bayhaqi (d. 458 AH), al-Asma' wa al-Sifat (0458Bayhaqi.AsmaWaSifat), quoting al-Halimi: ar-Rabb, al-Mu'ti and
  al-Mani' (on report 128), Dhu al-Fadl and the report naming al-Mun'im al-Mufdil (150, called munqati' by al-Bayhaqi).
The Arabic is quoted from those books; words between classical passages are kept to a minimum. Awaiting the Mufti's review."""
KH, KH_AR = "al-Khattabi, Sha'n al-Du'a", 'الخطابي، شأن الدعاء'
BY, BY_AR = "al-Bayhaqi, al-Asma' wa al-Sifat", 'البيهقي، الأسماء والصفات'

E = {
 'ahad': dict(
  en="Al-Ahad, the One, is He who is unique in what He is, and no one shares in it with Him. Al-Khattabi explains how it differs from al-Wahid: al-Wahid is the One who is single in His Essence, with no other beside Him. Al-Ahad is the One who is single in meaning, so that no one has a share in it.",
  src="Based on " + KH + ".",
  ar='الفرق بين الواحد والأحد أن الواحد هو المنفرد بالذات لا يضامه آخر، والأحد هو المنفرد بالمعنى لا يشاركه فيه أحد.',
  src_ar=KH_AR + '.'),
 'rabb': dict(
  en="Ar-Rabb, the Lord, is the One who brings everything He creates to the full measure He has set for it. Al-Halimi gives the example of a human being: a drop, then a clot, then flesh and bone, then a living child, small and weak, whom Allah raises stage by stage. Everything He created is like this, and He sustains it. Al-Khattabi reports two more meanings: the Master, and the Owner of all things.",
  src="Based on al-Halimi, as quoted in " + BY + ", and " + KH + ".",
  ar='قال الحليمي في معنى الرب: هو المبلغ كل ما أبدع حد كماله الذي قدره له.\n\nوقال الخطابي: قد روي عن غير واحد من أهل التفسير أن معنى الرب: السيد. وقيل: إن الرب: المالك، وعلى هذا تستقيم الإضافة على العموم.',
  src_ar=BY_AR + '، عن الحليمي؛ ' + KH_AR + '.'),
 'munim': dict(
  en="Al-Mun'im, the Bestower of Blessings, is the One from whom every blessing comes. The Qur'an says: 'Whatever blessing you have, it is from Allah' (16:53). Al-Halimi uses this word to explain Dhu al-Fadl, the Possessor of Bounty: He is the One who bestows what He is not obliged to give.",
  src="Based on Qur'an 16:53 and al-Halimi, as quoted in " + BY + ".",
  ar='قال الله تعالى: ﴿وَمَا بِكُمْ مِنْ نِعْمَةٍ فَمِنَ اللَّهِ﴾.\n\nوقال الحليمي في معنى ذي الفضل: وهو المنعم بما لا يلزمه.',
  src_ar='سورة النحل 16:53؛ ' + BY_AR + '، عن الحليمي.'),
 'muti': dict(
  en="Al-Mu'ti, the Giver, is the One who places His blessings within His servants' reach. The name is paired with al-Mani', the Withholder. Al-Khattabi explains that Allah owns both giving and withholding. His withholding is not miserliness. It is wisdom, and His giving is generosity and mercy.",
  src="Based on al-Halimi, as quoted in " + BY + ", and " + KH + ".",
  ar='قال الحليمي: فالمعطي هو الممكن من نعمه، والمانع هو الحائل دون نعمه.\n\nوقال الخطابي: فهو سبحانه يملك المنع والعطاء، وليس منعه الشيء بخلا به، لكن منعه حكمة، وعطاؤه جود ورحمة.',
  src_ar=BY_AR + '، عن الحليمي؛ ' + KH_AR + '.'),
}
# For Home in Arabic: the first paragraph, as it stands.
LEAD_AR = {k: x['ar'].split('\n')[0] for k, x in E.items()}
