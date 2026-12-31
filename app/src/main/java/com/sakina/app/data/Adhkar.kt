package com.sakina.app.data

/** ذكر واحد: إما نص مكتوب، أو آيات تُقرأ من ملف المصحف نفسه (عشان دقة النص القرآني). */
data class Dhikr(
    val id: String,
    val text: String? = null,
    val quran: List<Triple<Int, Int, Int>> = emptyList(), // سورة، من آية، إلى آية
    val count: Int = 1,
    val virtue: String? = null,
)

data class AdhkarSection(val id: String, val title: String, val tint: String, val items: List<Dhikr>)

object Adhkar {
    private val kursi = Triple(2, 255, 255)
    private val ikhlas = Triple(112, 1, 4)
    private val falaq = Triple(113, 1, 5)
    private val nas = Triple(114, 1, 6)
    private val baqarahEnd = Triple(2, 285, 286)

    private const val SAYYID = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ"
    private const val BISMILLAH_LA_YADURR = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ"
    private const val RADITU = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا"
    private const val YA_HAYY = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ"
    private const val HASBI = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ"
    private const val TAHLEEL = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ"
    const val SALAWAT_SHORT = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ"
    const val SALAWAT_IBRAHIMIYYA = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ"
    const val DUA_AFTER_ADHAN = "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ"

    val sections: List<AdhkarSection> = listOf(
        AdhkarSection(
            "morning", "أذكار الصباح", "gold", listOf(
                Dhikr("m_kursi", quran = listOf(kursi), virtue = "آية الكرسي"),
                Dhikr("m_ikhlas", quran = listOf(ikhlas), count = 3, virtue = "المعوّذات ثلاث مرات تكفيك من كل شيء — رواه أبو داود والترمذي"),
                Dhikr("m_falaq", quran = listOf(falaq), count = 3),
                Dhikr("m_nas", quran = listOf(nas), count = 3),
                Dhikr("m_asbahna", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ", virtue = "رواه مسلم"),
                Dhikr("m_bika", "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ", virtue = "رواه الترمذي"),
                Dhikr("m_sayyid", SAYYID, virtue = "سيد الاستغفار — من قاله موقنًا به فمات من يومه دخل الجنة. رواه البخاري"),
                Dhikr("m_bism", BISMILLAH_LA_YADURR, count = 3, virtue = "لم يضرّه شيء — رواه أبو داود والترمذي"),
                Dhikr("m_radit", RADITU, count = 3),
                Dhikr("m_hayy", YA_HAYY),
                Dhikr("m_afini", "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ", count = 3),
                Dhikr("m_hasbi", HASBI, count = 7),
                Dhikr("m_tahleel", TAHLEEL, count = 10),
                Dhikr("m_subhan", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", count = 100, virtue = "حُطّت خطاياه وإن كانت مثل زبد البحر — متفق عليه"),
                Dhikr("m_istighfar", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", count = 100),
                Dhikr("m_salawat", SALAWAT_SHORT, count = 10),
            )
        ),
        AdhkarSection(
            "evening", "أذكار المساء", "indigo", listOf(
                Dhikr("e_kursi", quran = listOf(kursi)),
                Dhikr("e_baqarah", quran = listOf(baqarahEnd), virtue = "من قرأ الآيتين من آخر سورة البقرة في ليلة كفتاه — متفق عليه"),
                Dhikr("e_ikhlas", quran = listOf(ikhlas), count = 3),
                Dhikr("e_falaq", quran = listOf(falaq), count = 3),
                Dhikr("e_nas", quran = listOf(nas), count = 3),
                Dhikr("e_amsayna", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ", virtue = "رواه مسلم"),
                Dhikr("e_bika", "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ", virtue = "رواه الترمذي"),
                Dhikr("e_sayyid", SAYYID, virtue = "سيد الاستغفار — رواه البخاري"),
                Dhikr("e_kalimat", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", count = 3, virtue = "رواه مسلم"),
                Dhikr("e_bism", BISMILLAH_LA_YADURR, count = 3),
                Dhikr("e_radit", RADITU, count = 3),
                Dhikr("e_hayy", YA_HAYY),
                Dhikr("e_hasbi", HASBI, count = 7),
                Dhikr("e_subhan", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", count = 100),
                Dhikr("e_salawat", SALAWAT_SHORT, count = 10),
            )
        ),
        AdhkarSection(
            "after_prayer", "أذكار بعد الصلاة", "emerald", listOf(
                Dhikr("p_istighfar", "أَسْتَغْفِرُ اللَّهَ", count = 3, virtue = "رواه مسلم"),
                Dhikr("p_salam", "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ", virtue = "رواه مسلم"),
                Dhikr("p_tahleel", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ", virtue = "متفق عليه"),
                Dhikr("p_subhan", "سُبْحَانَ اللَّهِ", count = 33),
                Dhikr("p_hamd", "الْحَمْدُ لِلَّهِ", count = 33),
                Dhikr("p_akbar", "اللَّهُ أَكْبَرُ", count = 33),
                Dhikr("p_tamam", TAHLEEL, virtue = "تمام المائة — رواه مسلم"),
                Dhikr("p_kursi", quran = listOf(kursi), virtue = "رواه النسائي"),
                Dhikr("p_ikhlas", quran = listOf(ikhlas)),
                Dhikr("p_falaq", quran = listOf(falaq)),
                Dhikr("p_nas", quran = listOf(nas)),
                Dhikr("p_aini", "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", virtue = "رواه أبو داود والنسائي"),
            )
        ),
        AdhkarSection(
            "sleep", "أذكار النوم", "silver", listOf(
                Dhikr("s_bismika", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا", virtue = "رواه البخاري"),
                Dhikr("s_kursi", quran = listOf(kursi), virtue = "لا يزال عليك من الله حافظ — رواه البخاري"),
                Dhikr("s_baqarah", quran = listOf(baqarahEnd)),
                Dhikr("s_ikhlas", quran = listOf(ikhlas), count = 3, virtue = "يجمع كفّيه وينفث فيهما ويمسح بهما جسده — رواه البخاري"),
                Dhikr("s_falaq", quran = listOf(falaq), count = 3),
                Dhikr("s_nas", quran = listOf(nas), count = 3),
                Dhikr("s_wadatu", "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ", virtue = "متفق عليه"),
                Dhikr("s_qini", "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ", count = 3, virtue = "رواه أبو داود"),
                Dhikr("s_subhan", "سُبْحَانَ اللَّهِ", count = 33),
                Dhikr("s_hamd", "الْحَمْدُ لِلَّهِ", count = 33),
                Dhikr("s_akbar", "اللَّهُ أَكْبَرُ", count = 34, virtue = "خير لكما من خادم — متفق عليه"),
            )
        ),
        AdhkarSection(
            "quran_duas", "أدعية من القرآن", "coral",
            listOf(
                Triple(2, 127, 127), Triple(2, 201, 201), Triple(2, 250, 250), Triple(2, 286, 286), Triple(3, 8, 8),
                Triple(3, 16, 16), Triple(3, 147, 147), Triple(3, 193, 194), Triple(7, 23, 23), Triple(7, 126, 126),
                Triple(14, 40, 41), Triple(17, 80, 80), Triple(18, 10, 10), Triple(20, 25, 28), Triple(20, 114, 114),
                Triple(21, 83, 83), Triple(21, 87, 87), Triple(23, 97, 98), Triple(23, 118, 118), Triple(25, 65, 66),
                Triple(25, 74, 74), Triple(27, 19, 19), Triple(28, 24, 24), Triple(46, 15, 15), Triple(59, 10, 10)
            ).mapIndexed { i, r -> Dhikr("q_$i", quran = listOf(r)) }
        ),
    )

    fun section(id: String) = sections.firstOrNull { it.id == id }

    /** أذكار قصيرة للتذكير والمسبحة والويدجت. */
    val short: List<Pair<String, String>> = listOf(
        "subhan_bihamdih" to "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
        "subhan_azim" to "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
        "la_ilaha" to "لَا إِلَهَ إِلَّا اللَّهُ",
        "istighfar" to "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
        "hawqala" to "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        "baqiyat" to "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ",
        "salawat_1" to SALAWAT_SHORT,
        "salawat_2" to SALAWAT_IBRAHIMIYYA,
    )
    val defaultReminderIds = listOf("subhan_bihamdih", "la_ilaha", "istighfar", "hawqala", "baqiyat")

    fun shortText(id: String): String =
        if (id.startsWith("custom:")) id.removePrefix("custom:") else short.firstOrNull { it.first == id }?.second ?: id

    val tasbeehChips = listOf("سُبْحَانَ اللَّهِ", "الْحَمْدُ لِلَّهِ", "اللَّهُ أَكْبَرُ", "لَا إِلَهَ إِلَّا اللَّهُ", "أَسْتَغْفِرُ اللَّهَ", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", SALAWAT_SHORT)
}
