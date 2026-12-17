package com.kaftan.game

enum class Category(val en: String, val so: String) {
    GENERAL("General knowledge", "Aqoon guud"),
    SOMALIA("Somalia", "Soomaaliya"),
    WORDS("English ↔ Somali", "Ereyada"),
    SCIENCE("Science & Tech", "Sayniska")
}

class Question(
    val category: Category,
    private val qEn: String,
    private val qSo: String,
    private val oEn: List<String>,
    private val oSo: List<String>,
    val correct: Int
) {
    fun text(so: Boolean): String = if (so) qSo else qEn
    fun options(so: Boolean): List<String> = if (so) oSo else oEn
}

private fun q(c: Category, qEn: String, qSo: String, oEn: String, oSo: String, correct: Int): Question {
    val en = oEn.split("|")
    val so = if (oSo.isBlank()) en else oSo.split("|")
    return Question(c, qEn, qSo, en, so, correct)
}

private val G = Category.GENERAL
private val S = Category.SOMALIA
private val W = Category.WORDS
private val T = Category.SCIENCE

val ALL_QUESTIONS: List<Question> = listOf(
    // ---- Aqoon guud ----
    q(G, "What is the capital of France?", "Magaalo madaxda Faransiiska waa?", "Paris|London|Rome|Madrid", "", 0),
    q(G, "How many days are in a week?", "Toddobaadka immisa maalmood ayuu leeyahay?", "5|6|7|8", "", 2),
    q(G, "Which is the largest ocean?", "Badweynta ugu weyn waa?", "Pacific|Atlantic|Indian|Arctic", "Baasifik|Atlantik|Hindi|Arktik", 0),
    q(G, "What is 7 × 8?", "7 × 8 waa immisa?", "54|56|58|64", "", 1),
    q(G, "Which is the largest land animal?", "Xayawaanka ugu weyn dhulka waa?", "Elephant|Lion|Giraffe|Camel", "Maroodi|Libaax|Geri|Geel", 0),
    q(G, "How many continents are there?", "Immisa qaaradood ayaa dunida ku jirta?", "5|6|7|8", "", 2),
    q(G, "Which planet is closest to the Sun?", "Meeraha ugu dhow Qorraxda waa?", "Mercury|Venus|Earth|Mars", "Mercury|Venus|Dhulka|Mars", 0),
    q(G, "How many minutes are in an hour?", "Saacaddu immisa daqiiqo ayay leedahay?", "30|60|100|120", "", 1),
    q(G, "At what temperature (°C) does water boil?", "Biyuhu heerkulkee (°C) ayay karkaraan?", "50|90|100|150", "", 2),
    q(G, "How many letters are in the English alphabet?", "Alifbeetada Ingiriisiga immisa xaraf ayay leedahay?", "24|26|28|30", "", 1),

    // ---- Soomaaliya ----
    q(S, "What is the capital of Somalia?", "Magaalo madaxda Soomaaliya waa?", "Mogadishu|Hargeisa|Kismayo|Baidoa", "Muqdisho|Hargeysa|Kismaayo|Baydhabo", 0),
    q(S, "Which ocean is on the east side of Somalia?", "Badweynta Soomaaliya bariga kaga taal waa?", "Indian Ocean|Atlantic Ocean|Pacific Ocean|Arctic Ocean", "Badweynta Hindi|Badweynta Atlantik|Badweynta Baasifik|Badweynta Arktik", 0),
    q(S, "Which country has the longest coastline on mainland Africa?", "Waddanka xeebta ugu dheer leh ee dhul-weynaha Afrika waa?", "Somalia|Egypt|South Africa|Morocco", "Soomaaliya|Masar|Koonfur Afrika|Marooko", 0),
    q(S, "What is the currency of Somalia?", "Lacagta Soomaaliya waa?", "Somali shilling|Dollar|Birr|Rupee", "Shilin Soomaali|Doolar|Birr|Rubiyad", 0),
    q(S, "Which river flows through Somalia?", "Wabigee ayaa Soomaaliya dhex maraya?", "Jubba|Nile|Congo|Niger", "Jubba|Niil|Koongo|Nayjar", 0),
    q(S, "What is the highest mountain in Somalia?", "Buurta ugu dheer Soomaaliya waa?", "Shimbiris|Kilimanjaro|Everest|Mount Kenya", "", 0),
    q(S, "What is the background colour of the Somali flag?", "Calanka Soomaaliya asalkiisu waa midabkee?", "Light blue|Red|Green|Black", "Buluug khafiif ah|Casaan|Cagaar|Madow", 0),
    q(S, "How many points does the star on the Somali flag have?", "Xiddigta calanka Soomaaliya immisa geeso ayay leedahay?", "4|5|6|7", "", 1),
    q(S, "Somalia is in which part of Africa?", "Soomaaliya waxay ku taal qaybta Afrika ee la yiraahdo?", "Horn of Africa|West Africa|North Africa|Southern Africa", "Geeska Afrika|Galbeedka Afrika|Waqooyiga Afrika|Koonfurta Afrika", 0),
    q(S, "Which city is in the north of Somalia?", "Magaaladee ayaa waqooyiga Soomaaliya ku taal?", "Hargeisa|Kismayo|Baidoa|Merca", "Hargeysa|Kismaayo|Baydhabo|Marka", 0),

    // ---- Ereyada English <-> Soomaali ----
    q(W, "What is \"water\" in Somali?", "Ereyga \"water\" Af-Soomaali waa?", "Biyo|Dab|Dhul|Cirro", "", 0),
    q(W, "What is \"fire\" in Somali?", "Ereyga \"fire\" Af-Soomaali waa?", "Dab|Biyo|Caano|Guri", "", 0),
    q(W, "What is \"house\" in Somali?", "Ereyga \"house\" Af-Soomaali waa?", "Guri|Buug|Qalin|Albaab", "", 0),
    q(W, "What is \"book\" in Somali?", "Ereyga \"book\" Af-Soomaali waa?", "Buug|Qalin|Miis|Guri", "", 0),
    q(W, "What is \"milk\" in Somali?", "Ereyga \"milk\" Af-Soomaali waa?", "Caano|Biyo|Cunto|Shaah", "", 0),
    q(W, "What is \"food\" in Somali?", "Ereyga \"food\" Af-Soomaali waa?", "Dab|Biyo|Caano|Cunto", "", 3),
    q(W, "What is \"door\" in Somali?", "Ereyga \"door\" Af-Soomaali waa?", "Guri|Daaqad|Albaab|Miis", "", 2),
    q(W, "What is \"sun\" in Somali?", "Ereyga \"sun\" Af-Soomaali waa?", "Dayax|Qorrax|Xiddig|Cirro", "", 1),
    q(W, "What is \"moon\" in Somali?", "Ereyga \"moon\" Af-Soomaali waa?", "Qorrax|Xiddig|Roob|Dayax", "", 3),
    q(W, "What does \"Geel\" mean in English?", "Ereyga \"Geel\" Ingiriis ahaan waa?", "Camel|Cow|Goat|Horse", "", 0),

    // ---- Sayniska iyo tiknoolajiyada ----
    q(T, "What is the chemical formula of water?", "Qaaciddada kimikada ee biyaha waa?", "H2O|CO2|O2|NaCl", "", 0),
    q(T, "Which planet do we live on?", "Meeraha aan ku nool nahay waa?", "Earth|Mars|Venus|Jupiter", "Dhulka|Mars|Venus|Jupiter", 0),
    q(T, "Which gas do plants absorb from the air?", "Gaaska dhirtu hawada ka nuugto waa?", "CO2|O2|N2|H2", "", 0),
    q(T, "What is the fastest of these?", "Kuwan midkee ayaa ugu dhakhsaha badan?", "Light|Sound|Car|Plane", "Iftiinka|Codka|Baabuur|Diyaarad", 0),
    q(T, "How many bones does an adult human have?", "Dadka waaweyn lafo immisa ayay leeyihiin?", "106|206|306|406", "", 1),
    q(T, "Which part is the brain of a computer?", "Qaybta maskaxda kombuyuutarka ah waa?", "CPU|Screen|Mouse|Keyboard", "CPU|Shaashad|Mouse|Kiiboodh", 0),
    q(T, "Which planet is called the Red Planet?", "Meeraha loo yaqaan \"Meeraha Casaanka ah\" waa?", "Mars|Venus|Jupiter|Saturn", "", 0),
    q(T, "At what temperature (°C) does water freeze?", "Biyuhu heerkulkee (°C) ayay baraf noqdaan?", "0|10|32|100", "", 0),
    q(T, "Who invented the telephone?", "Yaa hindisay telefoonka?", "Alexander Graham Bell|Edison|Newton|Tesla", "", 0),
    q(T, "How many bits are in one byte?", "Hal byte immisa bit ayuu leeyahay?", "4|8|16|32", "", 1)
)
