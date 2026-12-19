package com.kaftan.game

import java.util.Locale

/** Calanka dal kasta (laba xaraf ISO, tusaale "SO"). */
fun flagOf(code: String): String {
    val a = Character.toChars(0x1F1E6 + (code[0] - 'A'))
    val b = Character.toChars(0x1F1E6 + (code[1] - 'A'))
    return String(a) + String(b)
}

/** Calamada dhamaan dalalka adduunka (Soomaaliya ugu horreysa). */
val FLAGS: List<String> by lazy {
    val codes = Locale.getISOCountries().filter { it.length == 2 }
    val sorted = codes.sortedBy { Locale("", it).getDisplayCountry(Locale.ENGLISH) }
    val list = ArrayList<String>()
    list.add(flagOf("SO"))
    for (c in sorted) {
        if (c != "SO") list.add(flagOf(c))
    }
    list
}
