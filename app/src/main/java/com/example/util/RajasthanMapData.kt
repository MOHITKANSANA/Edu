package com.example.util

/**
 * Stylized 7-division Rajasthan interactive map coordinates (normalized 0..1)
 * paired with authentic forts, rivers, fairs, minerals, and quiz prompts.
 */
data class RajasthanDivision(
    val id: String,
    val name: String,
    val colorHex: Long,
    val centerX: Float,
    val centerY: Float,
    val polygon: List<Pair<Float, Float>>,
    val tagline: String,
    val fortsAndSites: String,
    val riversAndLakes: String,
    val economyAndFairs: String
)

data class MapQuizPrompt(
    val question: String,
    val answerDivisionId: String,
    val explanation: String
)

object RajasthanMapData {

    val divisions: List<RajasthanDivision> = listOf(
        RajasthanDivision(
            id = "bikaner",
            name = "Bikaner",
            colorHex = 0xFFD99527,
            centerX = 0.36f, centerY = 0.22f,
            polygon = listOf(0.24f to 0.14f, 0.50f to 0.06f, 0.56f to 0.26f, 0.35f to 0.34f, 0.20f to 0.28f),
            tagline = "Thar Gateway & Canal Belt",
            fortsAndSites = "Junagarh Fort, Karni Mata Temple (Deshnok), Kalibangan (Indus site)",
            riversAndLakes = "Ghaggar River, Indira Gandhi Canal, Gajner & Kolayat Lakes",
            economyAndFairs = "Gypsum, Lignite, Camel Festival & Kapil Muni Fair"
        ),
        RajasthanDivision(
            id = "jodhpur",
            name = "Jodhpur",
            colorHex = 0xFF38BDF8,
            centerX = 0.22f, centerY = 0.48f,
            polygon = listOf(0.05f to 0.38f, 0.20f to 0.28f, 0.35f to 0.34f, 0.42f to 0.56f, 0.24f to 0.68f, 0.08f to 0.54f),
            tagline = "Sun City & Marwar Heritage",
            fortsAndSites = "Mehrangarh Fort, Jaisalmer Fort (Sonar), Pokhran, Osian Temples",
            riversAndLakes = "Luni River, Kaylana Lake, Pachpadra Salt Basin",
            economyAndFairs = "Oil & Gas (Barmer), Desert Festival, Marwar Utsav & Sandstone"
        ),
        RajasthanDivision(
            id = "jaipur",
            name = "Jaipur",
            colorHex = 0xFFF2B84B,
            centerX = 0.62f, centerY = 0.34f,
            polygon = listOf(0.56f to 0.20f, 0.72f to 0.24f, 0.74f to 0.44f, 0.55f to 0.44f, 0.49f to 0.34f),
            tagline = "Pink City & Capital Division",
            fortsAndSites = "Amer Fort, Hawa Mahal, Jantar Mantar (UNESCO), Sariska Tiger Reserve",
            riversAndLakes = "Banganga, Sabi, Sambhar Salt Lake (largest inland)",
            economyAndFairs = "Gems & Jewelry, Copper (Khetri), Teej & Gangaur Festivals"
        ),
        RajasthanDivision(
            id = "bharatpur",
            name = "Bharatpur",
            colorHex = 0xFF10B981,
            centerX = 0.82f, centerY = 0.40f,
            polygon = listOf(0.72f to 0.24f, 0.91f to 0.34f, 0.94f to 0.48f, 0.74f to 0.50f, 0.74f to 0.44f),
            tagline = "Eastern Plains & Bird Sanctuary",
            fortsAndSites = "Lohagarh Fort, Keoladeo National Park (UNESCO), Ranthambore Fort",
            riversAndLakes = "Chambal, Gambhiri, Banganga Rivers",
            economyAndFairs = "Mustard Oil, Brij Holi, Karauli Kaila Devi Fair"
        ),
        RajasthanDivision(
            id = "ajmer",
            name = "Ajmer",
            colorHex = 0xFF8B5CF6,
            centerX = 0.48f, centerY = 0.50f,
            polygon = listOf(0.35f to 0.34f, 0.49f to 0.34f, 0.55f to 0.44f, 0.58f to 0.60f, 0.42f to 0.56f),
            tagline = "Heart of Rajasthan",
            fortsAndSites = "Taragarh Fort, Brahma Temple (Pushkar), Adhai Din Ka Jhonpra, Dargah Sharif",
            riversAndLakes = "Luni origin (Nag Pahar), Anasagar & Pushkar Lakes",
            economyAndFairs = "Makrana Marble (Nagaur), Pushkar Camel Fair, Urs Festival"
        ),
        RajasthanDivision(
            id = "udaipur",
            name = "Udaipur",
            colorHex = 0xFFEC4899,
            centerX = 0.42f, centerY = 0.76f,
            polygon = listOf(0.24f to 0.68f, 0.42f to 0.56f, 0.58f to 0.60f, 0.56f to 0.88f, 0.36f to 0.90f, 0.24f to 0.78f),
            tagline = "Lake City & Mewar Valour",
            fortsAndSites = "Chittorgarh Fort, Kumbhalgarh Fort, City Palace, Haldighati, Ranakpur",
            riversAndLakes = "Banas, Mahi, Pichola, Fateh Sagar & Jaisamand (Dhebar) Lakes",
            economyAndFairs = "Lead-Zinc (Zawar), Marble, Beneshwar Tribal Fair"
        ),
        RajasthanDivision(
            id = "kota",
            name = "Kota",
            colorHex = 0xFF14B8A6,
            centerX = 0.70f, centerY = 0.68f,
            polygon = listOf(0.58f to 0.60f, 0.74f to 0.50f, 0.88f to 0.64f, 0.78f to 0.82f, 0.58f to 0.78f),
            tagline = "Hadoti Plateau & Chambal Belt",
            fortsAndSites = "Gagron Water Fort (UNESCO), Bundi Taragarh, Garh Palace",
            riversAndLakes = "Chambal, Kali Sindh, Parbati Rivers (perennial belt)",
            economyAndFairs = "Kota Stone, Education Hub, Thermal Power, Dussehra Fair"
        )
    )

    val quizzes: List<MapQuizPrompt> = listOf(
        MapQuizPrompt("Tap the division home to Kalibangan Indus site & Karni Mata Temple.", "bikaner", "Bikaner division hosts Kalibangan (Hanumangarh) and Deshnok Karni Mata Temple."),
        MapQuizPrompt("Tap the division containing Keoladeo UNESCO Bird Sanctuary & Lohagarh Fort.", "bharatpur", "Bharatpur division is famous for Lohagarh (Iron Fort) and Keoladeo National Park."),
        MapQuizPrompt("Tap the division where the only major Brahma Temple in Pushkar sits.", "ajmer", "Ajmer division includes Pushkar Lake, Brahma Temple, and Dargah Sharif."),
        MapQuizPrompt("Tap the division with India's largest inland saltwater lake — Sambhar.", "jaipur", "Jaipur division borders Sambhar Lake, Amer Fort, and Jantar Mantar."),
        MapQuizPrompt("Tap the division famous for Kumbhalgarh, Chittorgarh & Zawar Lead-Zinc mines.", "udaipur", "Udaipur (Mewar) division features UNESCO hill forts and Jaisamand Lake."),
        MapQuizPrompt("Tap the division home to Mehrangarh Fort & Jaisalmer Sonar Qila.", "jodhpur", "Jodhpur (Marwar) division includes Mehrangarh, Jaisalmer, and Barmer oil basin."),
        MapQuizPrompt("Tap the division known as Hadoti with Gagron Water Fort & perennial Chambal.", "kota", "Kota division covers the Hadoti plateau, Gagron Fort, and Kota Stone.")
    )
}
