package com.clubfirst.football

data class Competition(
    val id: String, val name: String, val country: String, val tier: String,
    val folder: String, val colour: Long, val officialUrl: String
)

object FootballCatalog {
    const val SEASON = "2627"
    const val DATA_SOURCE = "https://github.com/oladeeayo/open-matchday"
    val competitions = listOf(
        Competition("epl","Premier League","England","1st tier","ENG_1_premier-league",0xFF6C3CCB,"https://www.premierleague.com/"),
        Competition("champ","Championship","England","2nd tier","ENG_2_championship",0xFF7B4BC4,"https://www.efl.com/"),
        Competition("league1","League One","England","3rd tier","ENG_3_league-one",0xFFDA291C,"https://www.efl.com/"),
        Competition("league2","League Two","England","4th tier","ENG_4_league-two",0xFFDA291C,"https://www.efl.com/"),
        Competition("laliga","LaLiga","Spain","1st tier","ESP_1_la-liga",0xFFFF4B44,"https://www.laliga.com/en-GB"),
        Competition("segunda","LaLiga 2","Spain","2nd tier","ESP_2_segunda-division",0xFFFF4B44,"https://www.laliga.com/en-GB"),
        Competition("bundesliga","Bundesliga","Germany","1st tier","GER_1_bundesliga",0xFFD20515,"https://www.bundesliga.com/en/bundesliga"),
        Competition("bundesliga2","2. Bundesliga","Germany","2nd tier","GER_2_2-bundesliga",0xFFD20515,"https://www.bundesliga.com/en/2bundesliga"),
        Competition("seriea","Serie A","Italy","1st tier","ITA_1_serie-a",0xFF1673C9,"https://en.legaseriea.it/"),
        Competition("serieb","Serie B","Italy","2nd tier","ITA_2_serie-b",0xFF1673C9,"https://en.legaseriea.it/"),
        Competition("ligue1","Ligue 1","France","1st tier","FRA_1_ligue-1",0xFF132C55,"https://www.ligue1.com/"),
        Competition("ligue2","Ligue 2","France","2nd tier","FRA_2_ligue-2",0xFF132C55,"https://www.ligue1.com/"),
        Competition("eredivisie","Eredivisie","Netherlands","1st tier","NED_1_eredivisie",0xFFE66B22,"https://eredivisie.eu/"),
        Competition("primeira","Primeira Liga","Portugal","1st tier","POR_1_primeira-liga",0xFF16834A,"https://www.ligaportugal.pt/"),
        Competition("belgian","Belgian Pro League","Belgium","1st tier","BEL_1_pro-league",0xFF202020,"https://www.proleague.be/"),
        Competition("turkey","Süper Lig","Türkiye","1st tier","TUR_1_super-lig",0xFFE32636,"https://www.tff.org/"),
        Competition("greece","Super League","Greece","1st tier","GRE_1_super-league",0xFF1A4B91,"https://www.slgr.gr/en/"),
        Competition("ucl","Champions League","Europe","Continental","UEFA_1_champions-league",0xFF192B65,"https://www.uefa.com/uefachampionsleague/"),
        Competition("uel","Europa League","Europe","Continental","UEFA_2_europa-league",0xFFF36B21,"https://www.uefa.com/uefaeuropaleague/"),
        Competition("uecl","Conference League","Europe","Continental","UEFA_3_conference-league",0xFF2C8B62,"https://www.uefa.com/uefaconferenceleague/")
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
) {
    val played: Boolean get() = homeGoals != null && awayGoals != null
}

data class TableRow(
    val team: String, val played: Int, val won: Int, val drawn: Int, val lost: Int,
    val goalsFor: Int, val goalsAgainst: Int, val points: Int
) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}

data class ScorerRecord(val name: String, val club: String, val goals: Int)
data class NewsStory(val title: String, val summary: String, val url: String, val date: String, val image: String? = null, val source: String = "BBC Sport")
