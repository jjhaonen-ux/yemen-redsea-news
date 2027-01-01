package com.jjhaonen.yemennews.domain

/** The ids match region_id in feed.json (backend/rules.json). */
data class Region(val id: String, val name: String, val sea: Boolean = false)

val REGIONS: List<Region> = listOf(
    Region("red_sea", "البحر الأحمر", sea = true),
    Region("bab_el_mandeb", "باب المندب", sea = true),
    Region("gulf_of_aden", "خليج عدن", sea = true),
    Region("sanaa_city", "صنعاء"),
    Region("sanaa", "محافظة صنعاء"),
    Region("aden", "عدن"),
    Region("taiz", "تعز"),
    Region("al_hudaydah", "الحديدة"),
    Region("marib", "مأرب"),
    Region("hadramawt", "حضرموت"),
    Region("al_mahrah", "المهرة"),
    Region("socotra", "سقطرى"),
    Region("shabwah", "شبوة"),
    Region("abyan", "أبين"),
    Region("lahij", "لحج"),
    Region("al_dhale", "الضالع"),
    Region("ibb", "إب"),
    Region("dhamar", "ذمار"),
    Region("al_bayda", "البيضاء"),
    Region("al_jawf", "الجوف"),
    Region("saadah", "صعدة"),
    Region("hajjah", "حجة"),
    Region("al_mahwit", "المحويت"),
    Region("raymah", "ريمة"),
    Region("amran", "عمران"),
)

val SEA_IDS: Set<String> = REGIONS.filter { it.sea }.map { it.id }.toSet()
fun regionName(id: String): String = REGIONS.firstOrNull { it.id == id }?.name ?: id
