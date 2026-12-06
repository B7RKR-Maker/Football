@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.clubfirst.football

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.time.LocalDate

private const val HERO = "https://images.unsplash.com/photo-1522778119026-d647f0596c20?w=1400&auto=format&fit=crop"
private const val ACTION = "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?w=1200&auto=format&fit=crop"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        setContent { ClubFirstApp() }
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

private suspend fun fetchText(url: String): String = withContext(Dispatchers.IO) {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 12000
        readTimeout = 15000
        setRequestProperty("User-Agent", "ClubFirst-Android/0.3 (personal football companion)")
        setRequestProperty("Accept", "text/csv,application/rss+xml,application/xml,text/xml,*/*")
    }
    try {
        if (connection.responseCode !in 200..299) error("Source returned HTTP ${connection.responseCode}")
        connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally { connection.disconnect() }
}

private suspend fun fetchCached(context: Context, key: String, url: String): String {
    val prefs = context.getSharedPreferences("clubfirst_data", Context.MODE_PRIVATE)
    return runCatching { fetchText(url).also { prefs.edit().putString(key, it).apply() } }
        .getOrElse { prefs.getString(key, "").orEmpty() }
}

private fun csvRows(raw: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var i = 0
    while (i < raw.length) {
        val ch = raw[i]
        when {
            ch == '"' && quoted && i + 1 < raw.length && raw[i + 1] == '"' -> { field.append('"'); i++ }
            ch == '"' -> quoted = !quoted
            ch == ',' && !quoted -> { row.add(field.toString().trim()); field.setLength(0) }
            (ch == '\n' || ch == '\r') && !quoted -> {
                row.add(field.toString().trim()); field.setLength(0)
                if (row.any { it.isNotBlank() }) rows.add(row)
                row = mutableListOf()
                if (ch == '\r' && i + 1 < raw.length && raw[i + 1] == '\n') i++
            }
            else -> field.append(ch)
        }
        i++
    }
    row.add(field.toString().trim())
    if (row.any { it.isNotBlank() }) rows.add(row)
    return rows
}

private fun parseMatches(raw: String, results: Boolean): List<MatchRecord> {
    val rows = csvRows(raw)
    if (rows.size < 2) return emptyList()
    val header = rows.first().mapIndexed { index, value -> value.trim().lowercase(Locale.UK) to index }.toMap()
    fun value(row: List<String>, key: String): String = row.getOrNull(header[key] ?: -1)?.trim().orEmpty()
    fun int(row: List<String>, key: String): Int? = value(row, key).takeIf { it.isNotBlank() }?.toIntOrNull()
    return rows.drop(1).mapNotNull { row ->
        val home = value(row, "home")
        val away = value(row, "away")
        if (home.isBlank() || away.isBlank()) return@mapNotNull null
        MatchRecord(
            date = value(row, "date"), time = value(row, "time"), home = home, away = away,
            homeGoals = if (results) int(row, "ft_home") else null,
            awayGoals = if (results) int(row, "ft_away") else null,
            gameweek = value(row, "gw"),
            shotsHome = int(row, "home_shots"), shotsAway = int(row, "away_shots"),
            cornersHome = int(row, "home_corners"), cornersAway = int(row, "away_corners"),
            yellowHome = int(row, "home_yellow"), yellowAway = int(row, "away_yellow"),
            redHome = int(row, "home_red"), redAway = int(row, "away_red"),
            goalMinutes = value(row, "goal_minutes")
        )
    }
}

private suspend fun loadCompetition(context: Context, competition: Competition): Pair<List<MatchRecord>, List<MatchRecord>> {
    val base = "https://raw.githubusercontent.com/oladeeayo/open-matchday/master/data/${competition.folder}"
    val results = runCatching { parseMatches(fetchCached(context, "${competition.id}_results", "$base/results_${FootballCatalog.SEASON}.csv"), true) }.getOrDefault(emptyList())
    val fixtures = runCatching { parseMatches(fetchCached(context, "${competition.id}_fixtures", "$base/fixtures_${FootballCatalog.SEASON}.csv"), false) }.getOrDefault(emptyList())
    return results to fixtures
}

private suspend fun loadScorers(context: Context, competition: Competition): List<ScorerRecord> = withContext(Dispatchers.IO) {
    val url = "https://raw.githubusercontent.com/oladeeayo/open-matchday/master/data/${competition.folder}/goals_${FootballCatalog.SEASON}.csv"
    runCatching {
        val rows = csvRows(fetchCached(context, "${competition.id}_goals", url))
        if (rows.size < 2) return@runCatching emptyList()
        val h = rows.first().mapIndexed { i, s -> s.lowercase(Locale.UK) to i }.toMap()
        fun v(row: List<String>, key: String) = row.getOrNull(h[key] ?: -1).orEmpty()
        rows.drop(1).mapNotNull { row ->
            val name = v(row, "scorer").trim()
            if (name.isBlank()) null else ScorerRecord(name, v(row, "home") + " vs " + v(row, "away"), 1)
        }.groupBy { it.name }.map { (name, list) -> ScorerRecord(name, list.map { it.club }.distinct().take(4).joinToString(" · "), list.size, list.map { it.club }.distinct().size) }.sortedByDescending { it.goals }
    }.getOrDefault(emptyList())
}

private suspend fun loadNews(context: Context): List<NewsStory> = withContext(Dispatchers.IO) {
    runCatching {
        val raw = fetchCached(context, "bbc_football_rss", "https://feeds.bbci.co.uk/sport/football/rss.xml")
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(raw.reader())
        val out = mutableListOf<NewsStory>()
        var title = ""; var link = ""; var desc = ""; var date = ""; var inside = ""; var imageUrl: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && out.size < 35) {
            when (event) {
                XmlPullParser.START_TAG -> { inside = parser.name; if (parser.name.endsWith("thumbnail") || parser.name.endsWith("content")) imageUrl = parser.getAttributeValue(null, "url") }
                XmlPullParser.TEXT -> when (inside) {
                    "title" -> title += parser.text
                    "link" -> link += parser.text
                    "description" -> desc += parser.text
                    "pubDate" -> date += parser.text
                }
                XmlPullParser.END_TAG -> if (parser.name == "item") {
                    if (title.isNotBlank() && link.startsWith("http")) out.add(NewsStory(title, desc.replace(Regex("<[^>]*>"), "").take(220), link, date, imageUrl))
                    title = ""; link = ""; desc = ""; date = ""; imageUrl = null
                }
            }
            event = parser.next()
        }
        out
    }.getOrDefault(emptyList())
}

private fun buildTable(matches: List<MatchRecord>): List<TableRow> {
    data class MutableRow(var p: Int = 0, var w: Int = 0, var d: Int = 0, var l: Int = 0, var gf: Int = 0, var ga: Int = 0, var pts: Int = 0)
    val table = mutableMapOf<String, MutableRow>()
    val form = mutableMapOf<String, MutableList<Char>>()
    fun team(name: String) = table.getOrPut(name) { MutableRow() }
    matches.filter { it.played }.sortedBy { it.date }.forEach { m ->
        val hg = m.homeGoals ?: return@forEach
        val ag = m.awayGoals ?: return@forEach
        val h = team(m.home); val a = team(m.away)
        h.p++; a.p++; h.gf += hg; h.ga += ag; a.gf += ag; a.ga += hg
        when {
            hg > ag -> { h.w++; h.pts += 3; a.l++; form.getOrPut(m.home) { mutableListOf() }.add('W'); form.getOrPut(m.away) { mutableListOf() }.add('L') }
            hg < ag -> { a.w++; a.pts += 3; h.l++; form.getOrPut(m.home) { mutableListOf() }.add('L'); form.getOrPut(m.away) { mutableListOf() }.add('W') }
            else -> { h.d++; a.d++; h.pts++; a.pts++; form.getOrPut(m.home) { mutableListOf() }.add('D'); form.getOrPut(m.away) { mutableListOf() }.add('D') }
        }
    }
    return table.map { (name, r) -> TableRow(name, r.p, r.w, r.d, r.l, r.gf, r.ga, r.pts, form[name]?.takeLast(5)?.joinToString("") ?: "") }
        .sortedWith(compareByDescending<TableRow> { it.points }.thenByDescending { it.goalDifference }.thenByDescending { it.goalsFor })
}

@Composable
private fun ClubFirstApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("clubfirst", Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf("Home") }
    var competition by remember { mutableStateOf(FootballCatalog.competitions.firstOrNull { it.id == prefs.getString("competition", "epl") } ?: FootballCatalog.competitions.first()) }
    var results by remember { mutableStateOf(emptyList<MatchRecord>()) }
    var fixtures by remember { mutableStateOf(emptyList<MatchRecord>()) }
    var scorers by remember { mutableStateOf(emptyList<ScorerRecord>()) }
    var news by remember { mutableStateOf(emptyList<NewsStory>()) }
    var loading by remember { mutableStateOf(false) }
    var reloadToken by remember { mutableIntStateOf(0) }
    var dataError by remember { mutableStateOf("") }
    var newsLoading by remember { mutableStateOf(false) }
    var selectedTeam by remember { mutableStateOf("") }
    var selectedPlayer by remember { mutableStateOf<ScorerRecord?>(null) }
    var search by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var savedTeams by remember { mutableStateOf(prefs.getStringSet("savedTeams", emptySet())?.toSet() ?: emptySet()) }
    var dark by remember { mutableStateOf(true) }

    LaunchedEffect(competition.id, reloadToken) {
        loading = true; dataError = ""
        val loaded = loadCompetition(context, competition)
        results = loaded.first; fixtures = loaded.second
        scorers = loadScorers(context, competition)
        if (results.isEmpty() && fixtures.isEmpty()) dataError = "This competition's data file is currently unavailable. Try another competition or refresh later."
        loading = false
    }
    LaunchedEffect(page) {
        if (page == "News" && news.isEmpty()) { newsLoading = true; news = loadNews(context); newsLoading = false }
    }

    val accent = Color(0xFFB7F36B)
    val scheme = if (dark) darkColorScheme(primary = accent, secondary = Color(0xFFB7F36B), background = Color(0xFF080D13), surface = Color(0xFF121B25), surfaceVariant = Color(0xFF1B2936), onSurface = Color(0xFFF3F6F8)) else lightColorScheme(primary = Color(0xFF315D18), secondary = Color(0xFF315D18), background = Color(0xFFF2F4F5), surface = Color.White)
    MaterialTheme(colorScheme = scheme, shapes = Shapes(medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(26.dp))) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("CLUBFIRST", color = accent, fontWeight = FontWeight.Black, letterSpacing = 2.4.sp)
                            Text("THE WORLD OF FOOTBALL", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                        }
                        IconButton(onClick = { searchOpen = !searchOpen; search = "" }) { Icon(Icons.Default.Search, "Search football") }
                        IconButton(onClick = { dark = !dark }) { Icon(Icons.Default.DarkMode, "Toggle theme") }
                    }
                    if (searchOpen) OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), placeholder = { Text("Search leagues, clubs and players") }, leadingIcon = { Icon(Icons.Default.Search, null) }, trailingIcon = { IconButton(onClick = { search = ""; searchOpen = false }) { Icon(Icons.Default.Close, null) } }, singleLine = true)
                }
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    listOf("Home" to Icons.Default.Home, "Explore" to Icons.Default.Public, "Matches" to Icons.Default.SportsSoccer, "Players" to Icons.Default.Person, "News" to Icons.Default.Newspaper).forEach { (name, icon) ->
                        NavigationBarItem(selected = page == name, onClick = { page = name }, icon = { Icon(icon, null) }, label = { Text(name) })
                    }
                }
            }
        ) { padding ->
            val modifier = Modifier.padding(padding)
            if (searchOpen && search.isNotBlank()) {
                SearchResults(search, competition, results, fixtures, onCompetition = { competition = it; prefs.edit().putString("competition", it.id).apply(); page = "Matches"; searchOpen = false }, onTeam = { selectedTeam = it; page = "Club"; searchOpen = false }, modifier = modifier)
            } else when (page) {
                "Home" -> HomeScreen(competition, results, fixtures, loading, dataError, savedTeams, onCompetition = { competition = it; prefs.edit().putString("competition", it.id).apply(); page = "Matches" }, onTeam = { selectedTeam = it; page = "Club" }, onNavigate = { page = it }, modifier = modifier)
                "Explore" -> ExploreScreen(competition, onSelect = { competition = it; prefs.edit().putString("competition", it.id).apply(); page = "Matches" }, modifier = modifier)
                "Matches" -> MatchesScreen(competition, results, fixtures, loading, dataError, onTeam = { selectedTeam = it; page = "Club" }, onRefresh = { reloadToken++ }, modifier = modifier)
                "Players" -> PlayersScreen(competition, scorers, loading, onPlayer = { selectedPlayer = it }, modifier = modifier)
                "News" -> NewsScreen(news, newsLoading, onOpen = { openUrl(context, it) }, modifier = modifier)
                "Club" -> ClubScreen(selectedTeam, competition, results, fixtures, savedTeams.contains(selectedTeam), onSave = {
                    val next = savedTeams.toMutableSet()
                    if (next.contains(selectedTeam)) next.remove(selectedTeam) else next.add(selectedTeam)
                    savedTeams = next; prefs.edit().putStringSet("savedTeams", next).apply()
                }, onOpen = { openUrl(context, it) }, modifier = modifier)
            }
            selectedPlayer?.let { player -> AlertDialog(onDismissRequest = { selectedPlayer = null }, title = { Text(player.name) }, text = { Text("Recorded goals in ${competition.name}: ${player.goals}\nMatches with a recorded goal: ${player.matches}\nMatch examples: ${player.club}\n\nThis profile only shows scorer information supplied by the dataset; it does not invent age, position or career statistics.") }, confirmButton = { TextButton(onClick = { selectedPlayer = null }) { Text("Close") } }) }
        }
    }
}

@Composable private fun HomeScreen(
    competition: Competition, results: List<MatchRecord>, fixtures: List<MatchRecord>, loading: Boolean, error: String, savedTeams: Set<String>,
    onCompetition: (Competition) -> Unit, onTeam: (String) -> Unit, onNavigate: (String) -> Unit, modifier: Modifier
) {
    val table = remember(results) { buildTable(results) }
    val today = LocalDate.now().toString()
    val upcoming = remember(fixtures, today) { fixtures.filter { it.date >= today }.sortedBy { it.date }.take(4) }
    val recent = remember(results) { results.filter { it.played }.sortedByDescending { it.date }.take(4) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(245.dp)) {
                AsyncImage(HERO, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Color(0x99060B12)))
                Column(Modifier.align(Alignment.BottomStart).padding(22.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("FOOTBALL, WITHOUT BORDERS", color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text("Every league.\nEvery club.", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, lineHeight = 37.sp)
                    Text("Your worldwide football companion.", color = Color.White.copy(alpha = .9f))
                }
            }
        }
        if (savedTeams.isNotEmpty()) item {
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("YOUR CLUBS", "Followed teams")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(savedTeams.toList()) { team ->
                        Surface(onClick = { onTeam(team) }, color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bookmark, null, tint = Color(0xFFB7F36B), modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(team, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("YOUR FOOTBALL", "Choose a competition")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(FootballCatalog.competitions.take(10)) { comp ->
                        CompetitionChip(comp, selected = comp.id == competition.id, onClick = { onCompetition(comp) })
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { SectionHeading("MATCH CENTRE", competition.name); Text("2026/27 season · Daily dataset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    TextButton(onClick = { onNavigate("Matches") }) { Text("See all") }
                }
                if (loading) LoadingCard("Loading fixtures and results…")
                else if (error.isNotBlank()) InfoCard(error)
                else if (upcoming.isEmpty() && recent.isEmpty()) InfoCard("No match rows are currently available for this competition.")
                else {
                    upcoming.take(2).forEach { MatchCard(it, onTeam) }
                    if (upcoming.isEmpty()) Text("No upcoming fixtures in the current data file.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("LATEST RESULTS", "Across the selected competition")
                if (recent.isEmpty()) InfoCard("Results will appear here when the source publishes them.")
                else recent.take(3).forEach { MatchCard(it, onTeam) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { SectionHeading("LEAGUE TABLE", "Calculated from completed results"); Spacer(Modifier.weight(1f)); TextButton(onClick = { onNavigate("Matches") }) { Text("Full table") } }
                if (table.isEmpty()) InfoCard("The table will calculate automatically from completed match results.")
                else table.take(5).forEachIndexed { i, row -> CompactTableRow(i + 1, row) }
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Public, null, tint = Color(0xFFB7F36B), modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("Explore 80 competitions", fontWeight = FontWeight.Bold); Text("Top divisions and European cups from across the world.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    IconButton(onClick = { onNavigate("Explore") }) { Icon(Icons.Default.ArrowForward, null) }
                }
            }
        }
        item { Text("Match data: open-matchday · refreshed daily · not live in-play data.", Modifier.padding(horizontal = 18.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable private fun ExploreScreen(selected: Competition, onSelect: (Competition) -> Unit, modifier: Modifier) {
    var filter by remember { mutableStateOf("All") }
    val groups = listOf("All", "England", "Europe", "Other")
    val filtered = FootballCatalog.competitions.filter { filter == "All" || (filter == "Europe" && it.country in listOf("Spain","Germany","Italy","France","Netherlands","Portugal","Belgium","Türkiye","Greece","Europe")) || (filter == "Other" && it.country !in listOf("England","Spain","Germany","Italy","France","Netherlands","Portugal","Belgium","Türkiye","Greece","Europe")) || (filter == "England" && it.country == "England") }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("EXPLORE", color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp); Text("Competitions", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black); Text("Browse leagues and cups. Pick one to open its fixtures, results and calculated table.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(groups) { FilterChip(selected = filter == it, onClick = { filter = it }, label = { Text(it) }) } } }
        items(filtered) { comp ->
            Card(Modifier.fillMaxWidth().clickable { onSelect(comp) }, colors = CardDefaults.cardColors(containerColor = if (comp.id == selected.id) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Color(comp.colour)), contentAlignment = Alignment.Center) { Text(comp.name.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Black) }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) { Text(comp.name, fontWeight = FontWeight.Bold); Text("${comp.country} · ${comp.tier}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Text("Competition data is provided by open-matchday. Official league links are available from each competition's detail header.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable private fun MatchesScreen(competition: Competition, results: List<MatchRecord>, fixtures: List<MatchRecord>, loading: Boolean, error: String, onTeam: (String) -> Unit, onRefresh: () -> Unit, modifier: Modifier) {
    var tab by remember(competition.id) { mutableStateOf("Fixtures") }
    val table = remember(results) { buildTable(results) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("MATCH CENTRE", color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp); Text(competition.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black); Text("2026/27 · ${competition.country}", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Refresh data") }
            }
        }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Fixtures","Results","Table").forEach { FilterChip(selected = tab == it, onClick = { tab = it }, label = { Text(it) }) } } }
        if (loading) item { LoadingCard("Getting the latest published data…") }
        else if (error.isNotBlank()) item { InfoCard(error) }
        else when (tab) {
            "Fixtures" -> {
                if (fixtures.isEmpty()) item { InfoCard("No upcoming fixtures are available in the published file yet.") }
                items(fixtures.sortedBy { it.date }) { MatchCard(it, onTeam) }
            }
            "Results" -> {
                if (results.none { it.played }) item { InfoCard("No completed results are available in the published file yet.") }
                items(results.filter { it.played }.sortedByDescending { it.date }) { MatchCard(it, onTeam) }
            }
            else -> {
                item { Text("Position is calculated locally from the completed results currently available. No standings are invented.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item { TableHeader() }
                items(table) { row -> CompactTableRow(table.indexOf(row) + 1, row, full = true) }
                if (table.isEmpty()) item { InfoCard("The table will appear when completed match results are published.") }
            }
        }
        item { Text("Source: open-matchday · daily refresh, not live scores. Detailed match statistics vary by competition.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable private fun PlayersScreen(competition: Competition, scorers: List<ScorerRecord>, loading: Boolean, onPlayer: (ScorerRecord) -> Unit, modifier: Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("PLAYER CENTRE", color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp); Text("Players & scorers", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black); Text("Goal-scorer records supplied by the current competition dataset.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { CompetitionPickerLabel(competition) }
        if (loading) item { LoadingCard("Loading scorer records…") }
        else if (scorers.isEmpty()) item { InfoCard("Player goal events are not currently supplied for ${competition.name}. Player profiles will only appear where source data is available; no player details are fabricated.") }
        items(scorers) { scorer ->
            Card(Modifier.fillMaxWidth().clickable { onPlayer(scorer) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, null) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(scorer.name, fontWeight = FontWeight.Bold); Text("${scorer.matches} matches recorded", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text("${scorer.goals} goals", color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Text("Scorer coverage varies by competition and is not a complete player database.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable private fun NewsScreen(news: List<NewsStory>, loading: Boolean, onOpen: (String) -> Unit, modifier: Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(200.dp)) {
                AsyncImage(ACTION, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Color(0x99060B12)))
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) { Text("THE BIGGER PICTURE", color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp); Text("Football news", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black) }
            }
        }
        item { Text("LATEST HEADLINES", Modifier.padding(horizontal = 18.dp), color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp) }
        if (loading) item { LoadingCard("Loading football headlines…") }
        else if (news.isEmpty()) item { InfoCard("The news feed could not be reached. Check your connection and try again later.") }
        items(news) { story ->
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onOpen(story.url) }) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (!story.image.isNullOrBlank()) AsyncImage(story.image, null, Modifier.fillMaxWidth().height(155.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                    Text(story.source.uppercase(), color = Color(0xFFB7F36B), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(story.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (story.summary.isNotBlank()) Text(story.summary, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(story.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Read full story ↗", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        item { Text("Headlines and summaries from BBC Sport RSS. Full articles remain with their publisher.", Modifier.padding(horizontal = 18.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable private fun ClubScreen(team: String, competition: Competition, results: List<MatchRecord>, fixtures: List<MatchRecord>, saved: Boolean, onSave: () -> Unit, onOpen: (String) -> Unit, modifier: Modifier) {
    val played = results.filter { it.played && (it.home == team || it.away == team) }
    val upcoming = fixtures.filter { it.date >= LocalDate.now().toString() && (it.home == team || it.away == team) }.sortedBy { it.date }
    val wins = played.count { (it.home == team && (it.homeGoals ?: 0) > (it.awayGoals ?: 0)) || (it.away == team && (it.awayGoals ?: 0) > (it.homeGoals ?: 0)) }
    val goalsFor = played.sumOf { if (it.home == team) it.homeGoals ?: 0 else it.awayGoals ?: 0 }
    val goalsAgainst = played.sumOf { if (it.home == team) it.awayGoals ?: 0 else it.homeGoals ?: 0 }
    val recentForm = played.sortedBy { it.date }.takeLast(5).joinToString("") { match ->
        val teamGoals = if (match.home == team) match.homeGoals ?: 0 else match.awayGoals ?: 0
        val opponentGoals = if (match.home == team) match.awayGoals ?: 0 else match.homeGoals ?: 0
        when { teamGoals > opponentGoals -> "W"; teamGoals < opponentGoals -> "L"; else -> "D" }
    }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(210.dp)) {
                AsyncImage(HERO, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Color(0xAA07101A)))
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) { Text(competition.name.uppercase(), color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold); Text(team.ifBlank { "Club profile" }, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black) }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Club overview", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text("Season statistics from published match records", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                IconButton(onClick = onSave) { Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, "Save club", tint = Color(0xFFB7F36B)) }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("Played", played.size.toString(), Modifier.weight(1f))
                StatBox("Wins", wins.toString(), Modifier.weight(1f))
                StatBox("Goals", goalsFor.toString(), Modifier.weight(1f))
                StatBox("GD", (goalsFor - goalsAgainst).toString(), Modifier.weight(1f))
            }
        }
        item { Text("RECENT FORM  ·  ${recentForm.ifBlank { "Not available" }}", Modifier.padding(horizontal = 18.dp), color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold) }
        item { Text("UPCOMING", Modifier.padding(horizontal = 18.dp), color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold) }
        if (upcoming.isEmpty()) item { InfoCard("No upcoming fixtures for this club are currently listed in the selected competition.") }
        items(upcoming.take(12)) { MatchCard(it) {} }
        item { Text("RECENT RESULTS", Modifier.padding(horizontal = 18.dp), color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold) }
        if (played.isEmpty()) item { InfoCard("No completed match records for this club in the current data file.") }
        items(played.sortedByDescending { it.date }.take(10)) { MatchCard(it) {} }
        if (competition.officialUrl.isNotBlank()) item { Button(onClick = { onOpen(competition.officialUrl) }, Modifier.fillMaxWidth().padding(horizontal = 18.dp)) { Text("Visit official competition website") } }
        item { Text("Club information and crests are not reproduced here without a verified, reusable source. This profile is built from the selected competition's match data.", Modifier.padding(horizontal = 18.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable private fun SearchResults(query: String, competition: Competition, results: List<MatchRecord>, fixtures: List<MatchRecord>, onCompetition: (Competition) -> Unit, onTeam: (String) -> Unit, modifier: Modifier) {
    val q = query.trim()
    val comps = FootballCatalog.competitions.filter { it.name.contains(q, true) || it.country.contains(q, true) }
    val teams = (results.flatMap { listOf(it.home, it.away) } + fixtures.flatMap { listOf(it.home, it.away) }).distinct().filter { it.contains(q, true) }.take(30)
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("SEARCH RESULTS", color = Color(0xFFB7F36B), fontWeight = FontWeight.Bold); Text("For “$q”", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black) }
        item { Text("COMPETITIONS", fontWeight = FontWeight.Bold) }
        items(comps) { c -> Card(Modifier.fillMaxWidth().clickable { onCompetition(c) }) { Text("${c.name} · ${c.country}", Modifier.padding(15.dp), fontWeight = FontWeight.SemiBold) } }
        item { Text("CLUBS IN LOADED COMPETITION", fontWeight = FontWeight.Bold) }
        items(teams) { team -> Card(Modifier.fillMaxWidth().clickable { onTeam(team) }) { Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Shield, null); Spacer(Modifier.width(12.dp)); Text(team, fontWeight = FontWeight.SemiBold) } } }
        if (comps.isEmpty() && teams.isEmpty()) item { InfoCard("No matches found. Try a competition name or a club in the currently loaded competition.") }
    }
}

@Composable private fun CompetitionChip(comp: Competition, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = .18f) else MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(comp.colour)))
            Spacer(Modifier.width(8.dp))
            Text(comp.name, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable private fun MatchCard(match: MatchRecord, onTeam: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(match.date.ifBlank { "Date TBC" }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                if (match.gameweek.isNotBlank()) Text("ROUND ${match.gameweek}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                if (match.time.isNotBlank()) Text(" · ${match.time}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(match.home, Modifier.weight(1f).clickable { onTeam(match.home) }, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (match.played) "${match.homeGoals}  –  ${match.awayGoals}" else "v", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                Text(match.away, Modifier.weight(1f).clickable { onTeam(match.away) }, textAlign = androidx.compose.ui.text.style.TextAlign.End, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (match.played && (match.shotsHome != null || match.cornersHome != null || match.yellowHome != null)) {
                Text(buildString {
                    match.shotsHome?.let { append("Shots $it–${match.shotsAway ?: "—"}   ") }
                    match.cornersHome?.let { append("Corners $it–${match.cornersAway ?: "—"}   ") }
                    match.yellowHome?.let { append("Yellow cards $it–${match.yellowAway ?: "—"}   ") }
                    match.redHome?.let { append("Red cards $it–${match.redAway ?: "—"}") }
                }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (match.goalMinutes.isNotBlank()) Text("Goal minutes: ${match.goalMinutes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable private fun TableHeader() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("#", Modifier.width(28.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Club", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf("P","W","D","L","GD","Form","Pts").forEach { Text(it, Modifier.width(when (it) { "Pts" -> 36.dp; "Form" -> 48.dp; else -> 27.dp }), textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable private fun CompactTableRow(position: Int, row: TableRow, full: Boolean = false) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(position.toString(), Modifier.width(28.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(row.team, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(row.played.toString(), Modifier.width(27.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodySmall)
        if (full) {
            Text(row.won.toString(), Modifier.width(27.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodySmall)
            Text(row.drawn.toString(), Modifier.width(27.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodySmall)
            Text(row.lost.toString(), Modifier.width(27.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodySmall)
            Text(row.goalDifference.toString(), Modifier.width(27.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodySmall)
        } else Text(row.goalDifference.toString(), Modifier.width(27.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodySmall)
        Text(row.form, Modifier.width(48.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
        Text(row.points.toString(), Modifier.width(36.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End, fontWeight = FontWeight.Black, color = Color(0xFFB7F36B))
    }
}

@Composable private fun StatBox(label: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable private fun SectionHeading(eyebrow: String, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(eyebrow, color = Color(0xFFB7F36B), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
    }
}

@Composable private fun LoadingCard(message: String) {
    Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp); Spacer(Modifier.width(12.dp)); Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
}

@Composable private fun InfoCard(message: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) { Icon(Icons.Default.Info, null, tint = Color(0xFFB7F36B)); Spacer(Modifier.width(10.dp)); Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
}

@Composable private fun CompetitionPickerLabel(competition: Competition) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) { Text("${competition.name} · 2026/27", Modifier.padding(horizontal = 12.dp, vertical = 9.dp), fontWeight = FontWeight.SemiBold) }
}
