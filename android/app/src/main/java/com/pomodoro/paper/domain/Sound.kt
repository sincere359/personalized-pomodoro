package com.pomodoro.paper.domain

import com.pomodoro.paper.R

data class SoundDef(val id: String, val name: String, val rawRes: Int)

val SOUNDS: List<SoundDef> = listOf(
    SoundDef("white", "白噪音", R.raw.amb_white),
    SoundDef("rain", "雨声", R.raw.amb_rain),
    SoundDef("thunder", "雷雨", R.raw.amb_thunder),
    SoundDef("cafe", "咖啡店", R.raw.amb_cafe),
    SoundDef("forest", "森林鸟鸣", R.raw.amb_forest),
    SoundDef("ocean", "海浪", R.raw.amb_ocean),
    SoundDef("stream", "溪流", R.raw.amb_stream),
    SoundDef("fire", "篝火", R.raw.amb_fire),
    SoundDef("keys", "键盘敲击", R.raw.amb_keys),
    SoundDef("pages", "翻书声", R.raw.amb_pages),
    SoundDef("wind", "风声", R.raw.amb_wind),
    SoundDef("night", "夜晚虫鸣", R.raw.amb_night),
)

val ALERT_SOUNDS: List<Pair<String, Int>> = listOf(
    "内置 1" to R.raw.alert_1,
    "内置 2" to R.raw.alert_2,
    "内置 3" to R.raw.alert_3,
    "系统铃声" to 0,
)

fun soundName(id: String): String = SOUNDS.firstOrNull { it.id == id }?.name ?: id
