package com.clubfirst.football

data class Competition(
    val id: String, val name: String, val country: String, val tier: String,
    val folder: String, val colour: Long, val officialUrl: String = ""
)

object FootballCatalog {
    const val SEASON = "2627"
    const val DATA_SOURCE = "https://github.com/oladeeayo/open-matchday"
    val competitions = listOf(
        Competition("epl","Premier League","England","1st tier","ENG_1_premier-league",0xFF6C3CCB,"https://www.premierleague.com/"),
        Competition("laliga","La Liga","Spain","1st tier","ESP_1_la-liga",0xFFFF4B44,"https://www.laliga.com/en-GB"),
        Competition("bundesliga","Bundesliga","Germany","1st tier","GER_1_bundesliga",0xFFD20515,"https://www.bundesliga.com/en/bundesliga"),
        Competition("seriea","Serie A","Italy","1st tier","ITA_1_serie-a",0xFF1673C9,"https://en.legaseriea.it/"),
        Competition("ligue1","Ligue 1","France","1st tier","FRA_1_ligue-1",0xFF132C55,"https://www.ligue1.com/"),
        Competition("ucl","Champions League","Europe","Continental","UEFA_1_champions-league",0xFF192B65,"https://www.uefa.com/uefachampionsleague/"),
        Competition("uel","Europa League","Europe","Continental","UEFA_1_europa-league",0xFFF36B21,"https://www.uefa.com/uefaeuropaleague/"),
        Competition("uecl","Conference League","Europe","Continental","UEFA_1_conference-league",0xFF2C8B62,"https://www.uefa.com/uefaconferenceleague/"),
        Competition("champ","Championship","England","2nd tier","ENG_2_championship",0xFF7B4BC4,"https://www.efl.com/"),
        Competition("league1","League One","England","3rd tier","ENG_3_league-one",0xFFDA291C,"https://www.efl.com/"),
        Competition("league2","League Two","England","4th tier","ENG_4_league-two",0xFFDA291C,"https://www.efl.com/"),
        Competition("national","National League","England","5th tier","ENG_5_national-league",0xFF263746),
        Competition("nationalnorth","National League North","England","6th tier","ENG_6_national-league-north",0xFF263746),
        Competition("nationalsouth","National League South","England","6th tier","ENG_6_national-league-south",0xFF263746),
        Competition("northernprem","Northern Premier League","England","7th tier","ENG_7_northern-premier-league",0xFF263746),
        Competition("eflcup","EFL Cup","England","Cup","ENG_CUP_efl-cup",0xFFDA291C,"https://www.efl.com/"),
        Competition("facup","FA Cup","England","Cup","ENG_CUP_fa-cup",0xFFDA291C,"https://www.thefa.com/"),
        Competition("scotland","Scottish Premiership","Scotland","1st tier","SCO_1_premiership",0xFF2457A7,"https://spfl.co.uk/"),
        Competition("scotchamp","Scottish Championship","Scotland","2nd tier","SCO_2_championship",0xFF2457A7,"https://spfl.co.uk/"),
        Competition("scotleague1","Scottish League One","Scotland","3rd tier","SCO_3_league-one",0xFF2457A7,"https://spfl.co.uk/"),
        Competition("scotleague2","Scottish League Two","Scotland","4th tier","SCO_4_league-two",0xFF2457A7,"https://spfl.co.uk/"),
        Competition("scotcup","Scottish Cup","Scotland","Cup","SCO_CUP_scottish-cup",0xFF2457A7,"https://www.scottishfa.co.uk/"),
        Competition("scotleaguecup","Scottish League Cup","Scotland","Cup","SCO_CUP_league-cup",0xFF2457A7,"https://spfl.co.uk/"),
        Competition("bundesliga2","2. Bundesliga","Germany","2nd tier","GER_2_2-bundesliga",0xFFD20515,"https://www.bundesliga.com/en/2bundesliga"),
        Competition("bundesliga3","3. Liga","Germany","3rd tier","GER_3_3-liga",0xFFD20515,"https://www.dfb.de/"),
        Competition("segunda","Segunda División","Spain","2nd tier","ESP_2_segunda-division",0xFFFF4B44,"https://www.laliga.com/en-GB"),
        Competition("copa","Copa del Rey","Spain","Cup","ESP_CUP_copa-del-rey",0xFFFF4B44,"https://rfef.es/"),
        Competition("serieb","Serie B","Italy","2nd tier","ITA_2_serie-b",0xFF1673C9,"https://en.legaseriea.it/"),
        Competition("coppa","Coppa Italia","Italy","Cup","ITA_CUP_coppa-italia",0xFF1673C9,"https://en.legaseriea.it/"),
        Competition("ligue2","Ligue 2","France","2nd tier","FRA_2_ligue-2",0xFF132C55,"https://www.ligue1.com/"),
        Competition("dfbpokal","DFB-Pokal","Germany","Cup","GER_CUP_dfb-pokal",0xFFD20515,"https://www.dfb.de/"),
        Competition("eredivisie","Eredivisie","Netherlands","1st tier","NED_1_eredivisie",0xFFE66B22,"https://eredivisie.eu/"),
        Competition("eerste","Eerste Divisie","Netherlands","2nd tier","NED_2_eerste-divisie",0xFFE66B22,"https://keukenkampioendivisie.nl/"),
        Competition("knvb","KNVB Beker","Netherlands","Cup","NED_CUP_knvb-beker",0xFFE66B22,"https://www.knvb.com/"),
        Competition("primeira","Primeira Liga","Portugal","1st tier","POR_1_primeira-liga",0xFF16834A,"https://www.ligaportugal.pt/"),
        Competition("portugal2","Liga Portugal 2","Portugal","2nd tier","POR_2_liga-portugal-2",0xFF16834A,"https://www.ligaportugal.pt/"),
        Competition("taca","Taça de Portugal","Portugal","Cup","POR_CUP_taca-de-portugal",0xFF16834A,"https://www.fpf.pt/"),
        Competition("belgian","Belgian Pro League","Belgium","1st tier","BEL_1_pro-league",0xFF202020,"https://www.proleague.be/"),
        Competition("belgian2","Challenger Pro League","Belgium","2nd tier","BEL_2_challenger-pro-league",0xFF202020,"https://www.proleague.be/"),
        Competition("turkey","Süper Lig","Türkiye","1st tier","TUR_1_super-lig",0xFFE32636,"https://www.tff.org/"),
        Competition("turkey2","1. Lig","Türkiye","2nd tier","TUR_2_1-lig",0xFFE32636,"https://www.tff.org/"),
        Competition("greece","Super League Greece","Greece","1st tier","GRE_1_super-league",0xFF1A4B91,"https://www.slgr.gr/en/"),
        Competition("greece2","Super League 2","Greece","2nd tier","GRE_2_super-league-2",0xFF1A4B91,"https://www.slgr.gr/en/"),
        Competition("swiss","Swiss Super League","Switzerland","1st tier","SUI_1_super-league",0xFFD71920),
        Competition("swisscup","Swiss Cup","Switzerland","Cup","SUI_CUP_swiss-cup",0xFFD71920),
        Competition("austria","Austrian Bundesliga","Austria","1st tier","AUT_1_bundesliga",0xFFD71920),
        Competition("austriacup","OFB Cup","Austria","Cup","AUT_CUP_ofb-cup",0xFFD71920),
        Competition("denmark","Danish Superliga","Denmark","1st tier","DEN_1_superliga",0xFFCC2027),
        Competition("sweden","Allsvenskan","Sweden","1st tier","SWE_1_allsvenskan",0xFF1765A8),
        Competition("norway","Eliteserien","Norway","1st tier","NOR_1_eliteserien",0xFF174D35),
        Competition("romania","Liga I","Romania","1st tier","ROU_1_liga-1",0xFFCE2028),
        Competition("ireland","League of Ireland Premier Division","Ireland","1st tier","IRE_1_premier-division",0xFF16834A),
        Competition("poland","Ekstraklasa","Poland","1st tier","POL_1_ekstraklasa",0xFFCE2028),
        Competition("poland2","I Liga","Poland","2nd tier","POL_2_division-1",0xFFCE2028),
        Competition("wales","Cymru Premier","Wales","1st tier","WAL_1_cymru-premier",0xFFCE2028),
        Competition("croatia","HNL","Croatia","1st tier","CRO_1_hnl",0xFFCE2028),
        Competition("czech","Chance Liga","Czech Republic","1st tier","CZE_1_chance-liga",0xFF174D8C),
        Competition("ukraine","Ukrainian Premier League","Ukraine","1st tier","UKR_1_premier-league",0xFF1A4B91),
        Competition("finland","Veikkausliiga","Finland","1st tier","FIN_1_veikkausliiga",0xFF1A4B91),
        Competition("brazil","Brasileirão Série A","Brazil","1st tier","BRA_1_serie-a",0xFF16834A),
        Competition("brazil2","Brasileirão Série B","Brazil","2nd tier","BRA_2_serie-b",0xFF16834A),
        Competition("argentina","Liga Profesional","Argentina","1st tier","ARG_1_liga-profesional",0xFF75AADB),
        Competition("argentina2","Primera Nacional","Argentina","2nd tier","ARG_2_primera-nacional",0xFF75AADB),
        Competition("mexico","Liga MX","Mexico","1st tier","MEX_1_liga-mx",0xFF16834A),
        Competition("mexico2","Liga de Expansión MX","Mexico","2nd tier","MEX_2_liga-expansion",0xFF16834A),
        Competition("mls","Major League Soccer","United States","1st tier","USA_1_mls",0xFF202020,"https://www.mlssoccer.com/"),
        Competition("usl","USL Championship","United States","2nd tier","USA_2_usl-championship",0xFF202020),
        Competition("japan","J1 League","Japan","1st tier","JPN_1_j1-league",0xFF174D8C),
        Competition("australia","A-Leagues","Australia","1st tier","AUS_1_a-league",0xFF174D8C),
        Competition("china","Chinese Super League","China","1st tier","CHN_1_super-league",0xFFDE2929),
        Competition("saudi","Saudi Pro League","Saudi Arabia","1st tier","SAU_1_pro-league",0xFF16834A),
        Competition("colombia","Categoría Primera A","Colombia","1st tier","COL_1_primera-a",0xFF75AADB),
        Competition("chile","Primera División","Chile","1st tier","CHI_1_primera-division",0xFF75AADB),
        Competition("southafrica","South African Premiership","South Africa","1st tier","RSA_1_premiership",0xFF16834A),
        Competition("india","Indian Super League","India","1st tier","IND_1_super-league",0xFF16834A),
        Competition("egypt","Egyptian Premier League","Egypt","1st tier","EGY_1_premier-league",0xFFCE2028),
        Competition("morocco","Botola Pro","Morocco","1st tier","MAR_1_botola-pro",0xFFCE2028),
        Competition("korea","K League 1","South Korea","1st tier","KOR_1_k-league-1",0xFF174D8C),
        Competition("thailand","Thai League 1","Thailand","1st tier","THA_1_thai-league-1",0xFF174D8C),
        Competition("indonesia","Liga 1","Indonesia","1st tier","IDN_1_liga-1",0xFFCE2028)
    )
}

data class MatchRecord(
    val date: String, val time: String, val home: String, val away: String,
    val homeGoals: Int? = null, val awayGoals: Int? = null,
    val gameweek: String = "", val shotsHome: Int? = null, val shotsAway: Int? = null,
    val cornersHome: Int? = null, val cornersAway: Int? = null,
    val yellowHome: Int? = null, val yellowAway: Int? = null,
    val redHome: Int? = null, val redAway: Int? = null,
    val goalMinutes: String = ""
) { val played: Boolean get() = homeGoals != null && awayGoals != null }

data class TableRow(val team: String, val played: Int, val won: Int, val drawn: Int, val lost: Int, val goalsFor: Int, val goalsAgainst: Int, val points: Int, val form: String = "") {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}
data class ScorerRecord(val name: String, val club: String, val goals: Int, val matches: Int = 0)
data class NewsStory(val title: String, val summary: String, val url: String, val date: String, val image: String? = null, val source: String = "BBC Sport")
