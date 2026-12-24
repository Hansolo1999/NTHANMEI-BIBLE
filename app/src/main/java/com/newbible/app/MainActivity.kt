package com.newbible.app
import androidx.compose.foundation.interaction.MutableInteractionSource



import android.os.Bundle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.newbible.app.data.AppPreferences
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.newbible.app.data.CatholicBookCatalog
import com.newbible.app.data.EnglishBookNames

private val Olive = Color(0xFF858C65)
private val Ink: Color @Composable get() = MaterialTheme.colorScheme.onBackground
private val Paper: Color @Composable get() = MaterialTheme.colorScheme.background
private val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val Line: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
private val Glass: Color @Composable get() = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NewBibleApp() }
    }
}

@Composable
fun NewBibleApp() {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val darkMode by preferences.darkMode.collectAsState(initial = false)
    val scope = rememberCoroutineScope()
    val hazeState = rememberHazeState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedBook by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var selectedChapter by remember { mutableIntStateOf(0) }

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme(
            primary = Color(0xFFA8B18A),
            background = Color(0xFF171914),
            surface = Color(0xFF22251F),
            onBackground = Color(0xFFECEDE7),
            onSurface = Color(0xFFECEDE7),
            onSurfaceVariant = Color(0xFFAAADA1),
            outlineVariant = Color(0xFF3A3D34)
        ) else lightColorScheme(
            primary = Olive,
            background = Color.White,
            surface = Color.White,
            onBackground = Color(0xFF20211D),
            onSurface = Color(0xFF20211D),
            onSurfaceVariant = Color(0xFF898A81),
            outlineVariant = Color(0xFFECEDE7)
        )
    ) {
        Box(Modifier.fillMaxSize().background(Paper)) {
            Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
                when (selectedTab) {
                    0 -> HomeScreen()
                    1 -> when {
                        selectedBook == null -> BibleLibraryScreen { selectedBook = it }
                        selectedChapter == 0 -> ChapterSelectionScreen(
                            book = selectedBook!!,
                            onBack = { selectedBook = null },
                            onChapterClick = { selectedChapter = it }
                        )
                        else -> BibleReaderScreen(
                            book = selectedBook!!,
                            chapter = selectedChapter,
                            onBack = { selectedChapter = 0 }
                        )
                    }
                    4 -> SettingsScreen(
                        darkMode = darkMode,
                        onDarkModeChange = {
                            scope.launch { preferences.setDarkMode(it) }
                        }
                    )
                    else -> PlaceholderScreen(
                        listOf("Home", "Bible", "Search", "Library", "Settings")[selectedTab]
                    )
                }
            }
            FloatingNavigation(
                hazeState = hazeState,
                selectedTab = selectedTab,
                onSelect = {
                    selectedTab = it
                    selectedBook = null
                    selectedChapter = 0
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
@Composable
fun FloatingNavigation(
    hazeState: HazeState,
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = listOf("Home", "Bible", "Search", "Library", "Settings")
    val icons = listOf("⌂", "▤", "⌕", "♡", "⚙")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 17.dp, vertical = 14.dp)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color.White.copy(alpha = 0.10f),
                    tints = listOf(HazeTint(Color.White.copy(alpha = 0.12f))),
                    blurRadius = 24.dp,
                    noiseFactor = 0.08f
                )
            )
            .background(
                Color.White.copy(alpha = 0.12f),
                RoundedCornerShape(28.dp)
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp)),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            val selected = selectedTab == index
            val tint by animateColorAsState(
                if (selected) Olive else Muted,
                label = "navigationTint"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 3.dp)
                    .background(
                        if (selected) Olive.copy(alpha = 0.13f)
                        else Color.Transparent,
                        RoundedCornerShape(17.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(index) }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(icons[index], fontSize = 21.sp, color = tint)
                Text(
                    label,
                    fontSize = 9.sp,
                    color = tint,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 25.dp)
            .padding(top = 34.dp, bottom = 35.dp),
        verticalArrangement = Arrangement.spacedBy(30.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "N T H A N M E I",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = Olive
                )
                Text(
                    "A Bible for every day",
                    fontSize = 11.sp,
                    color = Muted
                )
            }

            Box(
                modifier = Modifier
                    .size(43.dp)
                    .background(Olive.copy(alpha = 0.10f), CircleShape)
                    .border(1.dp, Olive.copy(alpha = 0.13f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("☼", fontSize = 23.sp, color = Olive)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                "Find a moment\nof stillness.",
                fontSize = 39.sp,
                lineHeight = 46.sp,
                fontFamily = FontFamily.Serif,
                color = Ink
            )
            Text(
                "Spend a little time with the Word.",
                fontSize = 14.sp,
                color = Muted
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            SectionLabel("DAILY SCRIPTURE")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(25.dp))
                    .background(
                        Color(0xFFF5F6F0),
                        RoundedCornerShape(25.dp)
                    )
                    .border(
                        1.dp,
                        Color.White,
                        RoundedCornerShape(25.dp)
                    )
                    .padding(23.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(19.dp)) {
                    Text(
                        "TODAY'S READING",
                        fontSize = 9.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold,
                        color = Olive
                    )

                    Text(
                        "Make space for the words that matter.",
                        fontSize = 25.sp,
                        lineHeight = 33.sp,
                        fontFamily = FontFamily.Serif,
                        color = Ink
                    )

                    HorizontalDivider(color = Olive.copy(alpha = 0.18f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Scripture text coming soon",
                            fontSize = 11.sp,
                            color = Muted
                        )
                        Text("✦", fontSize = 18.sp, color = Olive)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionLabel("YOUR JOURNEY")

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Glass, RoundedCornerShape(22.dp))
                    .border(1.dp, Line, RoundedCornerShape(22.dp))
                    .padding(19.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Continue reading",
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Serif,
                        color = Ink
                    )
                    Text(
                        "Choose a book to begin",
                        fontSize = 12.sp,
                        color = Muted
                    )
                }

                Text("→", fontSize = 25.sp, color = Olive)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            SectionLabel("EXPLORE")

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExploreCard("The Bible", "73 books", Modifier.weight(1f))
                ExploreCard("Reading plans", "Coming soon", Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ExploreCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFFF8F8F5), RoundedCornerShape(20.dp))
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(title, fontSize = 17.sp, fontFamily = FontFamily.Serif, color = Ink)
        Text(subtitle, fontSize = 11.sp, color = Muted)
    }
}

@Composable
fun BibleLibraryScreen(onBookClick: (Pair<String, Int>) -> Unit) {
    val books = CatholicBookCatalog.books
    val names = EnglishBookNames.names

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("The Bible", fontSize = 36.sp, fontFamily = FontFamily.Serif)
            Text("Catholic edition · 73 books", fontSize = 13.sp, color = Muted)
            Spacer(Modifier.height(25.dp))
        }

        item { SectionLabel("OLD TESTAMENT · 46 BOOKS") }

        items(46) { index ->
            BookRow(names[index], books[index].chapterCount) {
                onBookClick(names[index] to books[index].chapterCount)
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            SectionLabel("NEW TESTAMENT · 27 BOOKS")
        }

        items(27) { index ->
            val position = index + 46
            BookRow(names[position], books[position].chapterCount) {
                onBookClick(names[position] to books[position].chapterCount)
            }
        }
    }
}

@Composable
fun BookRow(name: String, chapters: Int, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(name, fontSize = 17.sp, fontFamily = FontFamily.Serif)
            Text("$chapters chapters  →", fontSize = 11.sp, color = Muted)
        }
        HorizontalDivider(color = Line)
    }
}

@Composable
fun ChapterSelectionScreen(
    book: Pair<String, Int>,
    onBack: () -> Unit,
    onChapterClick: (Int) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("‹  All books", color = Olive, modifier = Modifier.clickable(onClick = onBack))
        Spacer(Modifier.height(30.dp))
        Text(book.first, fontSize = 35.sp, fontFamily = FontFamily.Serif)
        Text("${book.second} chapters", fontSize = 13.sp, color = Muted)
        Spacer(Modifier.height(25.dp))

        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(book.second) { index ->
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .background(Olive.copy(alpha = 0.10f), RoundedCornerShape(15.dp))
                        .clickable { onChapterClick(index + 1) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("${index + 1}", fontSize = 20.sp, fontFamily = FontFamily.Serif)
                }
            }
        }
    }
}

@Composable
fun BibleReaderScreen(
    book: Pair<String, Int>,
    chapter: Int,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(25.dp)
    ) {
        Text("‹  Chapters", color = Olive, modifier = Modifier.clickable(onClick = onBack))
        Spacer(Modifier.height(35.dp))
        Text(book.first, fontSize = 17.sp, color = Muted)
        Text("Chapter $chapter", fontSize = 38.sp, fontFamily = FontFamily.Serif)
        Spacer(Modifier.height(25.dp))
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(25.dp))
        Text(
            "Scripture text is not available yet.",
            fontSize = 18.sp,
            fontFamily = FontFamily.Serif
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Import a licensed Bible translation to read this chapter offline.",
            fontSize = 13.sp,
            color = Muted,
            lineHeight = 21.sp
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        color = Olive
    )
}

@Composable
fun SettingsScreen(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Text("Settings", fontSize = 34.sp, fontFamily = FontFamily.Serif, color = Ink)
        Spacer(Modifier.height(32.dp))
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Dark theme", fontSize = 16.sp, color = Ink)
                Text("Use a darker appearance", fontSize = 13.sp, color = Muted)
            }
            Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
        }
    }
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, fontSize = 32.sp, fontFamily = FontFamily.Serif)
    }
}
