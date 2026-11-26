package com.example.messenger.ui.main

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Фоны профиля — точь-в-точь как в Telegram.
 *
 * Цвета взяты из официальной таблицы «Profile accent colors» (core.telegram.org/bots/api):
 * для каждого фона — 1 или 2 цвета для светлой темы и столько же для тёмной.
 * id совпадает с идентификатором цвета в Telegram (0–15).
 */
@Immutable
data class ProfileColor(val id: Int, val light: List<Color>, val dark: List<Color>) {
    private fun set(dark: Boolean) = if (dark) this.dark else this.light

    /** Цвет краёв фона (в Telegram — bgColor1). */
    fun edge(dark: Boolean): Color = set(dark)[0]

    /** Цвет центра фона, за аватаром (в Telegram — bgColor2; у одноцветных — тот же). */
    fun center(dark: Boolean): Color = set(dark).getOrElse(1) { set(dark)[0] }

    /** Есть ли второй цвет (тогда кружок в выборе делится по диагонали). */
    fun twoColors(dark: Boolean): Boolean = set(dark).size > 1
}

private fun c(hex: Long) = Color(0xFF000000 or hex)

val ProfileColors: List<ProfileColor> = listOf(
    ProfileColor(0, listOf(c(0xBA5650)), listOf(c(0x9C4540))),
    ProfileColor(1, listOf(c(0xC27C3E)), listOf(c(0x945E2C))),
    ProfileColor(2, listOf(c(0x956AC8)), listOf(c(0x715099))),
    ProfileColor(3, listOf(c(0x49A355)), listOf(c(0x33713B))),
    ProfileColor(4, listOf(c(0x3E97AD)), listOf(c(0x387E87))),
    ProfileColor(5, listOf(c(0x5A8FBB)), listOf(c(0x477194))),
    ProfileColor(6, listOf(c(0xB85378)), listOf(c(0x944763))),
    ProfileColor(7, listOf(c(0x7F8B95)), listOf(c(0x435261))),
    ProfileColor(8, listOf(c(0xC9565D), c(0xD97C57)), listOf(c(0x994343), c(0xAC583E))),
    ProfileColor(9, listOf(c(0xCF7244), c(0xCC9433)), listOf(c(0x8F552F), c(0xA17232))),
    ProfileColor(10, listOf(c(0x9662D4), c(0xB966B6)), listOf(c(0x634691), c(0x9250A2))),
    ProfileColor(11, listOf(c(0x3D9755), c(0x89A650)), listOf(c(0x296A43), c(0x5F8F44))),
    ProfileColor(12, listOf(c(0x3D95BA), c(0x50AD98)), listOf(c(0x306C7C), c(0x3E987E))),
    ProfileColor(13, listOf(c(0x538BC2), c(0x4DA8BD)), listOf(c(0x38618C), c(0x458BA1))),
    ProfileColor(14, listOf(c(0xB04F74), c(0xD1666D)), listOf(c(0x884160), c(0xA65259))),
    ProfileColor(15, listOf(c(0x637482), c(0x7B8A97)), listOf(c(0x53606E), c(0x384654))),
)

fun profileColorById(id: Int): ProfileColor? = ProfileColors.firstOrNull { it.id == id }
