package com.eva.inc.pandora.unofficial.ui.main

import com.eva.inc.pandora.unofficial.R

/** Виды (скины) машины с главного экрана — как SkinTypes в оригинальном Pandora. */
enum class CarSkin(val key: String, val title: String, val res: Int?) {
    NOSKIN("noskin", "Без скина", null),
    SEDAN("sedan", "Седан", R.drawable.skin_sedan),
    SUV("suv", "SUV", R.drawable.skin_cross),
    ELECTRO("electro", "Электромобиль", R.drawable.skin_electro),
    ELECTRO_T("electro_t", "Электромобиль T", R.drawable.skin_electro_t),
    LEAF("leaf", "Leaf", R.drawable.skin_leaf),
    MOTO("moto", "Мотоцикл", R.drawable.skin_moto),
    MOTO_SPORT("moto_sport", "Спортбайк", R.drawable.skin_moto_sport),
    SEDAN_2D("sedan_2d", "Седан (2D)", R.drawable.skin_sedan2d),
    SUV_2D("suv_2d", "SUV (2D)", R.drawable.skin_suv2d),
    MAZDA_CX5("mazda_cx5", "Mazda CX5", R.drawable.skin_mazda),
    VAN("van", "Van", R.drawable.skin_multivan),
    LC300("lc300", "LC 300", R.drawable.skin_tlc),
    BOAT("boat", "Лодка", R.drawable.skin_boat),
    VX("vx", "Exeed VX", R.drawable.skin_vx),
    TLX("tlx", "Exeed TLX", R.drawable.skin_tlx),
    LX("lx", "Exeed LX", R.drawable.skin_lx),
    M5("m5", "Aito M5", R.drawable.skin_m5),
    M7("m7", "Aito M7", R.drawable.skin_m7),
    M9("m9", "Aito M9", R.drawable.skin_m9),
    ZEEKR("zeekr", "Zeekr", R.drawable.skin_zeekr),
    ZEEKR_001("zeekr_001", "Zeekr 001", R.drawable.skin_zeekr001),
    VW_ID4("vw_id4", "Volkswagen ID4", R.drawable.skin_vwid4);

    companion object {
        fun byKey(key: String?): CarSkin = entries.firstOrNull { it.key == key } ?: SEDAN
    }
}
