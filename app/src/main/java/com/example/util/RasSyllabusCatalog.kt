package com.example.util

data class SyllabusTopic(
    val id: String,
    val paper: String,
    val unit: String,
    val title: String
)

/**
 * Authentic RPSC RAS Prelims & Mains syllabus topic catalog for live progress tracking.
 */
object RasSyllabusCatalog {

    val papers: List<String> = listOf(
        "Prelims GK",
        "Mains GS-I",
        "Mains GS-II",
        "Mains GS-III",
        "Mains GS-IV"
    )

    val topics: List<SyllabusTopic> = listOf(
        // Prelims GK & GS
        SyllabusTopic("pre_raj_hist_1", "Prelims GK", "Rajasthan History", "Major Landmarks, Dynasties & Administrative System"),
        SyllabusTopic("pre_raj_hist_2", "Prelims GK", "Rajasthan History", "1857 Revolt, Peasant & Tribal Movements, Praja Mandal"),
        SyllabusTopic("pre_raj_art_1", "Prelims GK", "Rajasthan Art & Culture", "Forts, Monuments, Paintings & Handicrafts"),
        SyllabusTopic("pre_raj_art_2", "Prelims GK", "Rajasthan Art & Culture", "Folk Dances, Music, Saints, Fairs & Festivals"),
        SyllabusTopic("pre_raj_art_3", "Prelims GK", "Rajasthan Art & Culture", "Rajasthani Language, Dialects & Literature"),
        SyllabusTopic("pre_ind_hist_1", "Prelims GK", "Indian History", "Indus Valley, Vedic, Mauryan & Gupta Era"),
        SyllabusTopic("pre_ind_hist_2", "Prelims GK", "Indian History", "Bhakti & Sufi Movements, Mughal Administration"),
        SyllabusTopic("pre_ind_hist_3", "Prelims GK", "Indian History", "Indian National Movement (1857–1947)"),
        SyllabusTopic("pre_raj_geo_1", "Prelims GK", "Rajasthan Geography", "Physiographic Regions, Rivers, Lakes & Climate"),
        SyllabusTopic("pre_raj_geo_2", "Prelims GK", "Rajasthan Geography", "Soils, Natural Vegetation, Minerals & Energy"),
        SyllabusTopic("pre_ind_geo_1", "Prelims GK", "World & India Geography", "Mountains, Plateaus, Monsoon & Biodiversity"),
        SyllabusTopic("pre_polity_1", "Prelims GK", "Polity & Governance", "Constitution, Fundamental Rights, DPSP & Amendments"),
        SyllabusTopic("pre_polity_2", "Prelims GK", "Rajasthan Polity", "Governor, CM, Vidhan Sabha, RPSC & Panchayati Raj"),
        SyllabusTopic("pre_econ_1", "Prelims GK", "Economy", "Budget, Inflation, GST, RBI & Rajasthan Economic Review"),
        SyllabusTopic("pre_sci_1", "Prelims GK", "Science & Tech", "Space, Defence, Biotech, AI & Diseases"),
        SyllabusTopic("pre_reas_1", "Prelims GK", "Reasoning & Maths", "Series, Coding, Syllogism, Percentage & DI"),
        SyllabusTopic("pre_curr_1", "Prelims GK", "Current Affairs", "Rajasthan & National Schemes, Sports & Awards"),

        // Mains GS-I (History, Economy, Sociology/Mgmt/Accounting)
        SyllabusTopic("m1_his_1", "Mains GS-I", "History", "Rajasthan Heritage, Architecture & Social Reform"),
        SyllabusTopic("m1_his_2", "Mains GS-I", "History", "Modern India: Colonial Rule to Integration of States"),
        SyllabusTopic("m1_his_3", "Mains GS-I", "History", "World History: Renaissance, Industrial & World Wars"),
        SyllabusTopic("m1_eco_1", "Mains GS-I", "Economy", "Indian Agriculture, Infrastructure & Inclusive Growth"),
        SyllabusTopic("m1_eco_2", "Mains GS-I", "Economy", "Rajasthan Economy: Flagship Schemes, Tourism & MSME"),
        SyllabusTopic("m1_eco_3", "Mains GS-I", "Economy", "Global Economy: WTO, IMF, World Bank & Trade"),
        SyllabusTopic("m1_soc_1", "Mains GS-I", "Sociology", "Social Values, Caste, Class & Social Issues in Rajasthan"),
        SyllabusTopic("m1_mgt_1", "Mains GS-I", "Management", "Marketing, HR Motivation, Leadership & Conflict Mgmt"),
        SyllabusTopic("m1_acc_1", "Mains GS-I", "Accounting & Auditing", "Financial Ratios, Working Capital & Social Audit"),

        // Mains GS-II (Ethics, Science & Tech, Geography)
        SyllabusTopic("m2_eth_1", "Mains GS-II", "Administrative Ethics", "Ethics in Public Service, Integrity & Impartiality"),
        SyllabusTopic("m2_eth_2", "Mains GS-II", "Administrative Ethics", "Gita Nishkama Karma, Gandhi & Western Thinkers"),
        SyllabusTopic("m2_eth_3", "Mains GS-II", "Administrative Ethics", "Emotional Intelligence & Case Studies"),
        SyllabusTopic("m2_sci_1", "Mains GS-II", "Science & Tech", "Chemistry & Physics in Daily Life, Optics & Nuclear"),
        SyllabusTopic("m2_sci_2", "Mains GS-II", "Science & Tech", "Biotechnology, Genetics, Immunology & Public Health"),
        SyllabusTopic("m2_sci_3", "Mains GS-II", "Science & Tech", "Space Programme (ISRO), IT, Cyber Security & AI"),
        SyllabusTopic("m2_geo_1", "Mains GS-II", "Earth Science", "Plate Tectonics, Earthquakes, Volcanoes & Landforms"),
        SyllabusTopic("m2_geo_2", "Mains GS-II", "India & Raj Geography", "Drainage, Agriculture, Population & Desertification"),
        SyllabusTopic("m2_geo_3", "Mains GS-II", "Environment", "Climate Change, Conservation & UNESCO Heritage Sites"),

        // Mains GS-III (Polity, Public Admin, Sports/Yoga/Law)
        SyllabusTopic("m3_pol_1", "Mains GS-III", "Indian Political System", "Constitutional Framework, Federalism & Judiciary"),
        SyllabusTopic("m3_pol_2", "Mains GS-III", "International Relations", "India's Foreign Policy, Neighbours, G20 & UN"),
        SyllabusTopic("m3_pol_3", "Mains GS-III", "Rajasthan Politics", "Coalition Politics, State Commissions & Urban Bodies"),
        SyllabusTopic("m3_pa_1", "Mains GS-III", "Public Administration", "Hierarchy, Span of Control, Delegation & Good Governance"),
        SyllabusTopic("m3_pa_2", "Mains GS-III", "Public Administration", "District Administration, Collector, SDM & Citizen Charter"),
        SyllabusTopic("m3_pa_3", "Mains GS-III", "Public Administration", "Right to Information, Lokayukta & E-Governance"),
        SyllabusTopic("m3_sp_1", "Mains GS-III", "Sports & Yoga", "Rajasthan Sports Policies, Awards, Yoga & First Aid"),
        SyllabusTopic("m3_beh_1", "Mains GS-III", "Behaviour", "Intelligence, Personality, Learning & Stress Management"),
        SyllabusTopic("m3_law_1", "Mains GS-III", "Law", "IPC/BNS Concepts, Tort, Land Revenue & Rights Laws"),

        // Mains GS-IV (General Hindi & General English)
        SyllabusTopic("m4_hin_1", "Mains GS-IV", "General Hindi — Grammar", "Sandhi, Upsarg, Pratyay, Paryayvachi & Vilom Shabd"),
        SyllabusTopic("m4_hin_2", "Mains GS-IV", "General Hindi — Grammar", "Vakyansh ke liye Ek Shabd, Muhavare & Vakya Shuddhi"),
        SyllabusTopic("m4_hin_3", "Mains GS-IV", "General Hindi — Drafting", "Sankshepan, Pallavan, Official Letters & Circulars"),
        SyllabusTopic("m4_hin_4", "Mains GS-IV", "General Hindi — Composition", "Nibandh Writing (Social, Culture & Rajasthan Themes)"),
        SyllabusTopic("m4_eng_1", "Mains GS-IV", "General English — Grammar", "Articles, Prepositions, Tenses, Voice & Narration"),
        SyllabusTopic("m4_eng_2", "Mains GS-IV", "General English — Vocab", "Synonyms, Antonyms, One-Word & Idioms/Phrases"),
        SyllabusTopic("m4_eng_3", "Mains GS-IV", "General English — Writing", "Comprehension, Precis, Translation & Formal Letter"),
        SyllabusTopic("m4_eng_4", "Mains GS-IV", "General English — Writing", "Paragraph / Elaboration & Report Drafting")
    )
}
