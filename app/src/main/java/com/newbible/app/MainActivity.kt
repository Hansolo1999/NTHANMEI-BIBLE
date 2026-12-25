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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.newbible.app.data.AppPreferences
import com.newbible.app.data.BibleDatabase
import com.newbible.app.data.BibleDatabaseSeeder
import com.newbible.app.data.ReadingHistoryEntity
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.newbible.app.data.CatholicBookCatalog
import com.newbible.app.data.EnglishBookNames

private val Olive = Color(0xFF858C65)
private val Accent: Color @Composable get() = MaterialTheme.colorScheme.primary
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
    val database = remember { BibleDatabase.getInstance(context) }
    LaunchedEffect(database) {
        BibleDatabaseSeeder.initialize(database)
    }
    val darkMode by preferences.darkMode.collectAsState(initial = false)
    val scope = rememberCoroutineScope()
    val hazeState = rememberHazeState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedBook by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var selectedChapter by remember { mutableIntStateOf(0) }

    BackHandler(
        enabled = selectedTab != 0 || selectedBook != null || selectedChapter != 0
    ) {
        when {
            selectedTab == 1 && selectedChapter != 0 -> selectedChapter = 0
            selectedTab == 1 && selectedBook != null -> selectedBook = null
            selectedTab != 0 -> {
                selectedTab = 0
                selectedBook = null
                selectedChapter = 0
            }
        }
    }

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme(
            primary = Color(0xFFA8B18A),
            background = Color(0xFF171914),
            surface = Color(0xFF22251F),
            surfaceVariant = Color(0xFF292D25),
            onBackground = Color(0xFFECEDE7),
            onSurface = Color(0xFFECEDE7),
            onSurfaceVariant = Color(0xFFAAADA1),
            outlineVariant = Color(0xFF3A3D34)
        ) else lightColorScheme(
            primary = Olive,
            background = Color(0xFFF1F2EC),
            surface = Color.White,
            surfaceVariant = Color(0xFFF5F6F0),
            onBackground = Color(0xFF20211D),
            onSurface = Color(0xFF20211D),
            onSurfaceVariant = Color(0xFF898A81),
            outlineVariant = Color(0xFFECEDE7)
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Paper, contentColor = Ink) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
                    when (selectedTab) {
                        0 -> HomeScreen(
                            darkMode = darkMode,
                            onOpenBible = { selectedTab = 1 },
                            onOpenSettings = { selectedTab = 3 },
                            onToggleTheme = {
                                scope.launch { preferences.setDarkMode(!darkMode) }
                            }
                        )
                        1 -> when {
                            selectedBook == null -> BibleLibraryScreen(onBookClick = { book ->
                                selectedBook = book
                            })
                            selectedChapter == 0 -> ChapterSelectionScreen(
                                book = selectedBook!!,
                                onBack = { selectedBook = null },
                                onChapterClick = { chapter ->
                                    selectedChapter = chapter
                                    val index = EnglishBookNames.names.indexOf(selectedBook!!.first)
                                    if (index >= 0) {
                                        scope.launch {
                                            val dao = database.bibleDao()
                                            val bookId = CatholicBookCatalog.books[index].id
                                            dao.removeChapterHistory("NRSV-CE", bookId, chapter)
                                            dao.addReadingHistory(
                                                ReadingHistoryEntity(
                                                    translationId = "NRSV-CE",
                                                    bookId = bookId,
                                                    chapter = chapter
                                                )
                                            )
                                        }
                                    }
                                }
                            )
                            else -> BibleReaderScreen(
                                book = selectedBook!!,
                                chapter = selectedChapter,
                                onBack = { selectedChapter = 0 }
                            )
                        }
                        2 -> LibraryScreen(
                            database = database,
                            onOpenChapter = { book, chapter ->
                                selectedBook = book
                                selectedChapter = chapter
                                selectedTab = 1
                            }
                        )
                        3 -> SettingsScreen(
                            darkMode = darkMode,
                            onDarkModeChange = {
                                scope.launch { preferences.setDarkMode(it) }
                            }
                        )
                        else -> PlaceholderScreen(
                            listOf("Home", "Books", "Library", "Settings")[selectedTab]
                        )
                    }
                }
                if (selectedTab != 3) {
                    FloatingNavigation(
                        hazeState = hazeState,
                        darkMode = darkMode,
                        selectedTab = selectedTab,
                        onSelect = {
                            selectedTab = it
                            selectedBook = null
                            selectedChapter = 0
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
                    )
                }
            }
        }
    }
}
@Composable
fun FloatingNavigation(
    hazeState: HazeState,
    darkMode: Boolean,
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val labels = listOf("Home", "Books", "Library")
    val icons = listOf("⌂", "▤", "♡")
    val shape = RoundedCornerShape(36.dp)

    val glass = scheme.surface.copy(alpha = if (darkMode) 0.30f else 0.015f)
    val edge = Color.White.copy(alpha = if (darkMode) 0.22f else 0.14f)
    val barBounce = remember { Animatable(0f) }

    LaunchedEffect(selectedTab) {
        barBounce.snapTo(-1f)
        barBounce.animateTo(0.45f, spring(dampingRatio = 0.35f, stiffness = 300f))
        barBounce.animateTo(0f, spring(dampingRatio = 0.30f, stiffness = 420f))
    }

    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = 1f + barBounce.value * 0.035f
                scaleY = 1f + barBounce.value * 0.025f
                translationY = -barBounce.value * 3f
            }
            .padding(horizontal = 17.dp, vertical = 12.dp)
            .shadow(28.dp, shape)
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = scheme.surface.copy(alpha = if (darkMode) 1f else 0.18f),
                    tints = listOf(HazeTint(glass)),
                    blurRadius = 50.dp,
                    noiseFactor = 0.08f
                )
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (darkMode) 0.20f else 0.08f),
                        glass,
                        scheme.primary.copy(alpha = if (darkMode) 0.38f else 0.02f)
                    )
                )
            )
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (darkMode) 0.10f else 0.14f),
                        Color.Transparent,
                        Color.White.copy(alpha = if (darkMode) 0f else 0.06f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(edge, scheme.onSurface.copy(alpha = 0.08f))
                ),
                shape
            )
            .padding(horizontal = 7.dp, vertical = 7.dp)
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(64.dp)
        ) {
            val slotWidth = maxWidth / labels.size
            val indicatorStretch = remember { Animatable(1f) }

            LaunchedEffect(selectedTab) {
                indicatorStretch.snapTo(0.84f)
                indicatorStretch.animateTo(
                    1.13f,
                    spring(dampingRatio = 0.38f, stiffness = 280f)
                )
                indicatorStretch.animateTo(
                    1f,
                    spring(dampingRatio = 0.32f, stiffness = 420f)
                )
            }

            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedTab,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = 320f
                ),
                label = "glassSelection"
            )

            Box(
                Modifier
                    .offset(x = indicatorOffset)
                    .graphicsLayer {
                        scaleX = indicatorStretch.value
                    }
                    .width(slotWidth)
                    .height(60.dp)
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 2.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (darkMode) 0.20f else 0.78f),
                                scheme.primary.copy(alpha = if (darkMode) 0.42f else 0.30f),
                                scheme.primary.copy(alpha = if (darkMode) 0.25f else 0.18f)
                            )
                        ),
                        CircleShape
                    )
                    .border(
                        1.dp,
                        scheme.primary.copy(alpha = if (darkMode) 0.55f else 0.45f),
                        CircleShape
                    )
            )

            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = selectedTab == index
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 1.16f else if (selected) 1.02f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.48f,
                            stiffness = 380f
                        ),
                        label = "navigationPress"
                    )
                    val lift by animateDpAsState(
                        targetValue = if (pressed) 7.dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = 0.5f,
                            stiffness = 400f
                        ),
                        label = "navigationLift"
                    )
                    val pressGlow by animateFloatAsState(
                        targetValue = if (pressed) 1f else 0f,
                        animationSpec = spring(stiffness = 350f),
                        label = "navigationGlow"
                    )
                    val tint by animateColorAsState(
                        if (selected) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.65f),
                        label = "navigationTint"
                    )

                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationY = -lift.toPx()
                            }
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = pressGlow * 0.48f),
                                        scheme.primary.copy(alpha = pressGlow * 0.22f),
                                        Color.White.copy(alpha = pressGlow * 0.12f)
                                    )
                                ),
                                RoundedCornerShape(24.dp)
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = pressGlow * 0.65f),
                                RoundedCornerShape(24.dp)
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(
                                    HapticFeedbackType.KeyboardTap
                                )
                                onSelect(index)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(icons[index], fontSize = if (selected) 25.sp else 22.sp, color = tint)
                        Text(
                            label,
                            fontSize = if (selected) 12.sp else 10.sp,
                            color = tint,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(darkMode: Boolean, onOpenBible: () -> Unit, onOpenSettings: () -> Unit, onToggleTheme: () -> Unit) {
    val scheme = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 44.dp, bottom = 115.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "NTHANMEI BIBLE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = Accent
                )

            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onOpenSettings() }
                        .background(scheme.surfaceVariant, CircleShape)
                        .border(1.dp, Line, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⚙", fontSize = 21.sp, color = Accent)
                }
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onToggleTheme() }
                        .background(scheme.surfaceVariant, CircleShape)
                        .border(1.dp, Line, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (darkMode) "☾" else "☼", fontSize = 23.sp, color = Accent)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            SectionLabel("DAILY SCRIPTURE")
            Box(
                Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                scheme.surfaceVariant,
                                scheme.surface,
                                scheme.surfaceVariant
                            )
                        ),
                        RoundedCornerShape(28.dp)
                    )
                    .border(1.dp, Line, RoundedCornerShape(28.dp))
                    .padding(23.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "TODAY'S READING",
                            fontSize = 10.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold,
                            color = Accent
                        )
                        Text("✦", fontSize = 20.sp, color = Accent)
                    }
                    Text(
                        "Make space for the words that matter.",
                        fontSize = 27.sp,
                        lineHeight = 35.sp,
                        fontFamily = FontFamily.Serif,
                        color = Ink
                    )
                    HorizontalDivider(color = Line)
                    Text(
                        "Scripture text coming soon",
                        fontSize = 12.sp,
                        color = Muted
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            SectionLabel("YOUR JOURNEY")
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceVariant, RoundedCornerShape(23.dp))
                    .border(1.dp, Line, RoundedCornerShape(23.dp))
                    .clickable { onOpenBible() }
                    .padding(19.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Continue reading", fontSize = 19.sp, fontFamily = FontFamily.Serif, color = Ink)
                    Text("Choose a book to begin", fontSize = 12.sp, color = Muted)
                }
                Text("→", fontSize = 23.sp, color = Accent)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            SectionLabel("EXPLORE")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExploreCard("The Bible", "73 books", Modifier.weight(1f), onOpenBible)
                ExploreCard("Reading plans", "Coming soon", Modifier.weight(1f))
            }
        }
    }
}
}

@Composable
fun ExploreCard(title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(
        modifier
            .clickable { onClick() }
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(23.dp))
            .border(1.dp, Line, RoundedCornerShape(23.dp))
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontSize = 17.sp, fontFamily = FontFamily.Serif, color = Ink)
        Text(subtitle, fontSize = 11.sp, color = Muted)
    }
}

@Composable
fun BibleLibraryScreen(onBookClick: (Pair<String, Int>) -> Unit) {
    val books = CatholicBookCatalog.books
    val names = EnglishBookNames.names
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    var searchExpanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp)
            .padding(top = 52.dp, bottom = 105.dp)
    ) {
        Text("SCRIPTURE", fontSize = 10.sp, letterSpacing = 2.sp, color = Accent, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("The Bible", fontSize = 38.sp, fontFamily = FontFamily.Serif, color = Ink)
            Text(
                if (searchExpanded) "×" else "⌕",
                fontSize = 28.sp,
                color = Ink,
                modifier = Modifier.clickable {
                    searchExpanded = !searchExpanded
                    if (!searchExpanded) query = ""
                }.padding(8.dp)
            )
        }
        Text("Catholic edition · 73 books", fontSize = 13.sp, color = Muted)
        if (searchExpanded) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search books") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }
        Spacer(Modifier.height(24.dp))

        androidx.compose.foundation.lazy.LazyColumn(
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                SectionLabel("OLD TESTAMENT · 46 BOOKS")
            }
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(scheme.surfaceVariant)
                        .border(1.dp, Line, shape)
                        .padding(horizontal = 17.dp)
                ) {
                    repeat(46) { index ->
                        if (query.isBlank() || names[index].contains(query.trim(), ignoreCase = true)) {
                            BookRow(names[index], books[index].chapterCount) {
                                onBookClick(names[index] to books[index].chapterCount)
                            }
                        }
                    }
                }
            }
            item {
                SectionLabel("NEW TESTAMENT · 27 BOOKS")
            }
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(scheme.surfaceVariant)
                        .border(1.dp, Line, shape)
                        .padding(horizontal = 17.dp)
                ) {
                    repeat(27) { index ->
                        val position = index + 46
                        if (query.isBlank() || names[position].contains(query.trim(), ignoreCase = true)) {
                            BookRow(names[position], books[position].chapterCount) {
                                onBookClick(names[position] to books[position].chapterCount)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookRow(name: String, chapters: Int, onClick: () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(name, fontSize = 16.sp, fontFamily = FontFamily.Serif, color = Ink)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$chapters chapters", fontSize = 11.sp, color = Muted)
                Spacer(Modifier.width(8.dp))
                Text("›", fontSize = 21.sp, color = Accent)
            }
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
    val scheme = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp)
            .padding(top = 41.dp, bottom = 110.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                fontSize = 32.sp,
                color = Accent,
                modifier = Modifier.clickable(onClick = onBack)
            )
            Spacer(Modifier.width(12.dp))
            Text("All books", fontSize = 15.sp, color = Muted)
        }

        Spacer(Modifier.height(30.dp))
        Text("BIBLE", fontSize = 10.sp, letterSpacing = 2.sp, color = Accent, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(book.first, fontSize = 36.sp, fontFamily = FontFamily.Serif, color = Ink)
        Text("${book.second} chapters", fontSize = 13.sp, color = Muted)
        Spacer(Modifier.height(25.dp))

        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(book.second) { index ->
                Box(
                    Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(19.dp))
                        .background(scheme.surfaceVariant)
                        .border(1.dp, Line, RoundedCornerShape(19.dp))
                        .clickable { onChapterClick(index + 1) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${index + 1}",
                        fontSize = 21.sp,
                        fontFamily = FontFamily.Serif,
                        color = Ink
                    )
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
    val scheme = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 25.dp)
            .padding(top = 41.dp, bottom = 115.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "‹",
                fontSize = 32.sp,
                color = Accent,
                modifier = Modifier.clickable(onClick = onBack)
            )
            Spacer(Modifier.width(12.dp))
            Text("Chapters", fontSize = 15.sp, color = Muted)
        }

        Spacer(Modifier.height(45.dp))
        Text(
            "THE HOLY BIBLE",
            fontSize = 10.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold,
            color = Accent
        )
        Spacer(Modifier.height(12.dp))
        Text(
            book.first,
            fontSize = 23.sp,
            color = Muted,
            fontFamily = FontFamily.Serif
        )
        Text(
            "Chapter $chapter",
            fontSize = 42.sp,
            lineHeight = 49.sp,
            color = Ink,
            fontFamily = FontFamily.Serif
        )

        Spacer(Modifier.height(25.dp))
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(35.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(scheme.surfaceVariant)
                .border(1.dp, Line, RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "SCRIPTURE UNAVAILABLE",
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Accent
                )
                Text(
                    "This chapter is waiting for its words.",
                    fontSize = 23.sp,
                    lineHeight = 31.sp,
                    fontFamily = FontFamily.Serif,
                    color = Ink
                )
                Text(
                    "Import a licensed Bible translation to read this chapter offline.",
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                    color = Muted
                )
            }
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        color = Accent
    )
}

@Composable
fun SettingsScreen(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(23.dp)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 46.dp, bottom = 115.dp),
        verticalArrangement = Arrangement.spacedBy(25.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("PREFERENCES", fontSize = 10.sp, letterSpacing = 2.sp, color = Accent, fontWeight = FontWeight.Bold)
            Text("Settings", fontSize = 38.sp, fontFamily = FontFamily.Serif, color = Ink)
            Text("Make the app feel like yours.", fontSize = 13.sp, color = Muted)
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("APPEARANCE")
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(scheme.surfaceVariant)
                    .border(1.dp, Line, shape)
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .background(scheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (darkMode) "☾" else "☼", fontSize = 21.sp, color = Accent)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Dark appearance", fontSize = 15.sp, color = Ink)
                        Text("Adjust the app theme", fontSize = 12.sp, color = Muted)
                    }
                }
                Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("BIBLE")
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(scheme.surfaceVariant)
                    .border(1.dp, Line, shape)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("Translation", fontSize = 15.sp, color = Ink)
                Text("NRSV-CE", fontSize = 13.sp, color = Muted)
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Line)
                Text("73 books · Catholic canon", fontSize = 13.sp, color = Muted)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("ABOUT")
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(scheme.surfaceVariant)
                    .border(1.dp, Line, shape)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("NTHANMEI BIBLE", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)

                Text("Version 1.0", fontSize = 11.sp, color = Muted)
            }
        }
    }
}

@Composable
fun BibleSearchScreen(onBookClick: (Pair<String, Int>) -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) {
        EnglishBookNames.names.mapIndexedNotNull { index, name ->
            if (name.contains(query.trim(), ignoreCase = true)) {
                name to CatholicBookCatalog.books[index].chapterCount
            } else null
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 30.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("EXPLORE", fontSize = 11.sp, letterSpacing = 2.sp, color = Muted)
            Text("Search the Bible", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search books") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp)
        )

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            results.forEach { (name, chapters) ->
                BookRow(name, chapters) {
                    onBookClick(name to chapters)
                }
            }
            if (results.isEmpty()) {
                Text("No books found.", color = Muted, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
fun LibraryScreen(database: BibleDatabase, onOpenChapter: (Pair<String, Int>, Int) -> Unit) {
    val scope = rememberCoroutineScope()
    var history by remember { mutableStateOf<List<ReadingHistoryEntity>>(emptyList()) }
    var bookmarkCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(database) {
        history = database.bibleDao().getReadingHistory()
        bookmarkCount = database.bibleDao().getBookmarks().size
    }

    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 30.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("YOUR SPACE", fontSize = 11.sp, letterSpacing = 2.sp, color = Muted)
            Text("Library", fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text("Your saved passages and reading journey.", fontSize = 14.sp, color = Muted)
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("BOOKMARKS")
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .background(scheme.surfaceVariant).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("$bookmarkCount saved passages", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Ink)
                Text("Saved Scripture passages will appear here.", fontSize = 13.sp, color = Muted)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("RECENTLY READ")
                if (history.isNotEmpty()) {
                    Text(
                        "Clear",
                        color = Accent,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            scope.launch {
                                database.bibleDao().clearReadingHistory()
                                history = emptyList()
                            }
                        }
                    )
                }
            }
            if (history.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(scheme.surfaceVariant).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Your reading journey starts here", fontSize = 15.sp, color = Ink)
                    Text("Chapters you open will appear here.", fontSize = 13.sp, color = Muted)
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(scheme.surfaceVariant).padding(horizontal = 18.dp)
                ) {
                    history.forEachIndexed { index, entry ->
                        val bookIndex = CatholicBookCatalog.books.indexOfFirst { it.id == entry.bookId }
                        val bookName = EnglishBookNames.names.getOrNull(bookIndex) ?: entry.bookId
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                val book = CatholicBookCatalog.books.getOrNull(bookIndex)
                                val name = EnglishBookNames.names.getOrNull(bookIndex)
                                if (book != null && name != null) {
                                    onOpenChapter(name to book.chapterCount, entry.chapter)
                                }
                            }.padding(vertical = 15.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(bookName, fontSize = 15.sp, color = Ink, fontWeight = FontWeight.Medium)
                                Text("Chapter ${entry.chapter}", fontSize = 12.sp, color = Muted)
                            }
                            Text("›", fontSize = 24.sp, color = Muted)
                        }
                        if (index != history.lastIndex) HorizontalDivider(color = Line)
                    }
                }
            }
        }
        Spacer(Modifier.height(100.dp))
    }
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, fontSize = 32.sp, fontFamily = FontFamily.Serif)
    }
}
