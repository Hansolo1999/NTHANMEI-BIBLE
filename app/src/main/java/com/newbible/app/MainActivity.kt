package com.newbible.app

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.newbible.app.data.CatholicBookCatalog
import com.newbible.app.data.EnglishBookNames
import com.newbible.app.data.VerseEntity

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


private object NavScrollState {
    val visible = mutableStateOf(true)
}

@Composable
private fun NavHideOnScrollValue(value: Int) {
    var last by remember { mutableIntStateOf(0) }
    LaunchedEffect(value) {
        val d = value - last
        if (d > 15) NavScrollState.visible.value = false
        else if (d < -15) NavScrollState.visible.value = true
        if (kotlin.math.abs(d) > 15) last = value
    }
}

@Composable
private fun NavHideOnScrollIndex(index: Int, offset: Int) {
    var last by remember { mutableIntStateOf(0) }
    LaunchedEffect(index, offset) {
        val current = index * 100000 + offset
        val d = current - last
        if (d > 15) NavScrollState.visible.value = false
        else if (d < -15) NavScrollState.visible.value = true
        if (kotlin.math.abs(d) > 15) last = current
    }
}

@Composable
fun NewBibleApp() {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val database = remember { BibleDatabase.getInstance(context) }
    LaunchedEffect(database) {
        BibleDatabaseSeeder.initialize(database, context, preferences)
    }
    val darkMode by preferences.darkMode.collectAsState(initial = false)
    val scope = rememberCoroutineScope()
    val hazeState = rememberHazeState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedBook by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var selectedChapter by remember { mutableIntStateOf(0) }
    var selectedVerse by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedTab, selectedBook, selectedChapter) { NavScrollState.visible.value = true }

    BackHandler(
        enabled = selectedTab != 0 || selectedBook != null || selectedChapter != 0
    ) {
        when {
            selectedTab == 1 && selectedChapter != 0 -> {
                selectedChapter = 0
                selectedVerse = 0
            }
            selectedTab == 1 && selectedBook != null -> selectedBook = null
            selectedTab != 0 -> {
                selectedTab = 0
                selectedBook = null
                selectedChapter = 0
                selectedVerse = 0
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
            primary = Color(0xFF6D6450),
            background = Color(0xFFF3EEE1),
            surface = Color(0xFFE7E0CF),
            surfaceVariant = Color(0xFFE7E0CF),
            onBackground = Color(0xFF2F2A20),
            onSurface = Color(0xFF2F2A20),
            onSurfaceVariant = Color(0xFF8C816B),
            outlineVariant = Color(0xFFC9C0A8)
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Paper, contentColor = Ink) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
                    when (selectedTab) {
                        0 -> HomeScreen(
                            darkMode = darkMode,
                            database = database,
                            onOpenBible = { selectedTab = 1 },
                            onOpenSettings = { selectedTab = 3 },
                            onToggleTheme = {
                                scope.launch { preferences.setDarkMode(!darkMode) }
                            },
                            onOpenVerse = { book, ch, verse ->
                                selectedBook = book
                                selectedChapter = ch
                                selectedVerse = verse
                                selectedTab = 1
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
                                    selectedVerse = 0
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
                                initialVerse = selectedVerse,
                                database = database,
                                onChapterChange = { newCh ->
                                    selectedChapter = newCh
                                    selectedVerse = 0
                                },
                                onBack = {
                                    selectedChapter = 0
                                    selectedVerse = 0
                                }
                            )
                        }
                        2 -> LibraryScreen(
                            database = database,
                            onOpenChapter = { book, chapter ->
                                selectedBook = book
                                selectedChapter = chapter
                                selectedVerse = 0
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
                    AnimatedVisibility(
                        visible = NavScrollState.visible.value,
                        enter = fadeIn(animationSpec = tween(220)),
                        exit = fadeOut(animationSpec = tween(220)),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
                    ) {
                        FloatingNavigation(
                            hazeState = hazeState,
                            darkMode = darkMode,
                            selectedTab = selectedTab,
                            onSelect = {
                                selectedTab = it
                                selectedBook = null
                                selectedChapter = 0
                            }
                        )
                    }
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
    val haptic = LocalHapticFeedback.current
    val labels = listOf("Home", "Books", "Library")
    val icons = listOf("⌂", "☰", "♡")

    val dockColor = if (darkMode) Color(0xFF292D25) else Color(0xFFE2DAC8)
    val activeColor = if (darkMode) Color(0xFF454B38) else Color(0xFFC9C0A8)

    val barScale = remember { Animatable(1f) }
    var tapCounter by remember { mutableIntStateOf(0) }
    LaunchedEffect(tapCounter) {
        if (tapCounter > 0) {
            barScale.animateTo(0.94f, animationSpec = tween(70))
            barScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.30f, stiffness = 500f))
        }
    }
    val activeText = if (darkMode) Color(0xFFECEDE7) else Color(0xFF2F2A20)
    val mutedText = if (darkMode) Color(0xFFAAADA1) else Color(0xFF8C816B)

    Column(
        modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = barScale.value
                    scaleY = barScale.value
                }
                .shadow(
                    14.dp,
                    CircleShape,
                    ambientColor = if (darkMode) Color.Black.copy(alpha = 0.25f)
                    else Color(0x386E5F41),
                    spotColor = if (darkMode) Color.Black.copy(alpha = 0.25f)
                    else Color(0x386E5F41)
                )
                .clip(CircleShape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = if (darkMode) Color(0xCC1F2318) else Color(0xCCE8DDBE),
                        tints = emptyList(),
                        blurRadius = 28.dp,
                        noiseFactor = 0.14f
                    )
                )
                .border(
                    1.dp,
                    if (darkMode) Color.White.copy(alpha = 0.04f)
                    else Color(0x80FFFCF2),
                    CircleShape
                )
                .padding(5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, label ->
                val selected = selectedTab == index
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.85f else 1f,
                    animationSpec = spring(
                        dampingRatio = 0.30f,
                        stiffness = 520f
                    ),
                    label = "organicNavPress"
                )
                val tint = if (selected) activeText else mutedText
                val pillColor = when {
                    selected && pressed && darkMode -> Color(0xFF252920)
                    selected && pressed -> Color(0xFFB8AE95)
                    selected -> activeColor
                    else -> Color.Transparent
                }

                Column(
                    Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationY = if (pressed) 3.dp.toPx() else 0f
                        }
                        .clip(CircleShape)
                        .background(pillColor)
                        .border(
                            1.dp,
                            if (selected && pressed) {
                                if (darkMode) Color.Black.copy(alpha = 0.22f)
                                else Color(0xFF786D55).copy(alpha = 0.22f)
                            } else Color.Transparent,
                            CircleShape
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            tapCounter++
                            onSelect(index)
                        }
                        .padding(top = 10.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(icons[index], fontSize = 15.sp, color = tint)
                    Text(
                        label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = tint
                    )
                }
            }
        }

    }
}

@Composable
fun HomeScreen(
    darkMode: Boolean,
    database: BibleDatabase,
    onOpenBible: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenVerse: (Pair<String, Int>, Int, Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val books = CatholicBookCatalog.books
    val names = EnglishBookNames.names
    var selBookName by remember { mutableStateOf("Genesis") }
    var selChapter by remember { mutableIntStateOf(1) }
    var selVerse by remember { mutableIntStateOf(1) }
    var verseCount by remember { mutableIntStateOf(1) }
    val selBookIdx = names.indexOf(selBookName)
    val selChapterCount = if (selBookIdx >= 0) books[selBookIdx].chapterCount else 1
    LaunchedEffect(selBookName, selChapter) {
        val idx = names.indexOf(selBookName)
        if (idx >= 0) {
            verseCount = database.bibleDao().getVerseCount(
                "RONGMEI-CATHOLIC",
                books[idx].id,
                selChapter
            ).coerceAtLeast(1)
            if (selVerse > verseCount) selVerse = 1
        }
    }
    val pebbleShape = RoundedCornerShape(
        topStart = 19.dp,
        topEnd = 16.dp,
        bottomEnd = 20.dp,
        bottomStart = 17.dp
    )
    val dividerColor = if (darkMode) Line.copy(alpha = 0.65f)
        else Color(0xFFD4CBB8)

    val homeScroll = rememberScrollState()
    NavHideOnScrollValue(homeScroll.value)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(homeScroll)
            .padding(horizontal = 22.dp)
            .padding(top = 44.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "NTHANMEI BIBLE",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.2.sp,
                color = Muted
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(width = 40.dp, height = 38.dp)
                        .shadow(3.dp, pebbleShape)
                        .clip(pebbleShape)
                        .background(scheme.surfaceVariant)
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("⚙", fontSize = 18.sp, color = Accent)
                }

                Box(
                    Modifier
                        .size(width = 40.dp, height = 38.dp)
                        .shadow(3.dp, pebbleShape)
                        .clip(pebbleShape)
                        .background(scheme.surfaceVariant)
                        .clickable { onToggleTheme() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (darkMode) "☾" else "☼",
                        fontSize = 21.sp,
                        color = Accent
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("QUICK JUMP")
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectorDropdown(
                    label = selBookName,
                    items = names,
                    onSelect = {
                        selBookName = it
                        selChapter = 1
                        selVerse = 1
                    },
                    modifier = Modifier.weight(1.5f)
                )
                SelectorDropdown(
                    label = "Ch. $selChapter",
                    items = (1..selChapterCount).map { it.toString() },
                    onSelect = {
                        selChapter = it.toInt()
                        selVerse = 1
                    },
                    modifier = Modifier.weight(0.8f)
                )
                SelectorDropdown(
                    label = "v. $selVerse",
                    items = (1..verseCount).map { it.toString() },
                    onSelect = {
                        selVerse = it.toInt()
                        val idx = names.indexOf(selBookName)
                        if (idx >= 0) {
                            onOpenVerse(
                                selBookName to books[idx].chapterCount,
                                selChapter,
                                it.toInt()
                            )
                        }
                    },
                    modifier = Modifier.weight(0.8f)
                )
            }
        }

        Column(
            Modifier.padding(top = 2.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionLabel("DAILY SCRIPTURE")

            Text(
                "Make space for the words that matter.",
                fontSize = 33.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Serif,
                color = Ink
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Today's reading · Scripture text coming soon",
                    fontSize = 11.sp,
                    color = Muted
                )
                Text("✦", fontSize = 14.sp, color = Accent)
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = dividerColor
        )

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SectionLabel("EXPLORE")

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        "Reading plans",
                        fontSize = 22.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                    Text(
                        "Coming soon",
                        fontSize = 12.sp,
                        color = Muted
                    )
                }

                Text("→", fontSize = 21.sp, color = Accent)
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = dividerColor
            )
        }
        Spacer(Modifier.height(120.dp))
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
            .padding(top = 52.dp)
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

        val bookListState = androidx.compose.foundation.lazy.rememberLazyListState()
        NavHideOnScrollIndex(bookListState.firstVisibleItemIndex, bookListState.firstVisibleItemScrollOffset)
        androidx.compose.foundation.lazy.LazyColumn(
            state = bookListState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp),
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
            .padding(top = 41.dp)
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

        val chapGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        NavHideOnScrollIndex(chapGridState.firstVisibleItemIndex, chapGridState.firstVisibleItemScrollOffset)
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            state = chapGridState,
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp),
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
    initialVerse: Int,
    database: BibleDatabase,
    onChapterChange: (Int) -> Unit,
    onBack: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var verses by remember(book, chapter) {
        mutableStateOf<List<VerseEntity>>(emptyList())
    }

    LaunchedEffect(database, book, chapter) {
        val index = EnglishBookNames.names.indexOf(book.first)
        verses = if (index >= 0) {
            database.bibleDao().getChapter(
                "RONGMEI-CATHOLIC",
                CatholicBookCatalog.books[index].id,
                chapter
            )
        } else {
            emptyList()
        }
    }

    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    var fontScale by rememberSaveable { mutableFloatStateOf(1f) }
    var fontScaleLoaded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        fontScale = preferences.readerFontScale.first()
        fontScaleLoaded = true
    }
    LaunchedEffect(fontScale, fontScaleLoaded) {
        if (!fontScaleLoaded) return@LaunchedEffect
        delay(250)
        preferences.setReaderFontScale(fontScale)
    }
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        fontScale = (fontScale * zoomChange).coerceIn(
            AppPreferences.READER_MIN_FONT_SCALE,
            AppPreferences.READER_MAX_FONT_SCALE
        )
    }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    NavHideOnScrollIndex(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)

    LaunchedEffect(verses, initialVerse) {
        if (verses.isNotEmpty() && initialVerse > 0) {
            val idx = verses.indexOfFirst { it.verse >= initialVerse }
            if (idx >= 0) {
                listState.scrollToItem(idx + 1)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    androidx.compose.foundation.lazy.LazyColumn(
        state = listState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp),
        modifier = Modifier
            .fillMaxSize()
            .transformable(state = transformState, canPan = { false })
            .padding(horizontal = 25.dp)
    ) {
        item {
            Column {
                Spacer(Modifier.height(41.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "‹",
                        fontSize = 32.sp,
                        color = Accent,
                        modifier = Modifier.clickable(onClick = onBack)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Chapters", fontSize = 15.sp, color = Muted)
                    Spacer(Modifier.weight(1f))
                    ReaderZoomControl(
                        fontScale = fontScale,
                        onScaleChange = { fontScale = it }
                    )
                }
                Spacer(Modifier.height(45.dp))
                Text(
                    book.first,
                    fontSize = 23.sp,
                    color = Muted,
                    fontFamily = FontFamily.Serif
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    chapter.toString(),
                    fontSize = 64.sp,
                    lineHeight = 70.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    fontFamily = FontFamily.Serif
                )
                Spacer(Modifier.height(25.dp))
                HorizontalDivider(color = Line)
                Spacer(Modifier.height(35.dp))
            }
        }

        if (verses.isNotEmpty()) {
            items(verses) { verse ->
                Column(Modifier.padding(vertical = 1.dp)) {
                    if (!verse.heading.isNullOrBlank()) {
                        Spacer(Modifier.height((30f * fontScale).dp))
                        Row(
                            modifier = Modifier.height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(Accent)
                            )
                            Column {
                                Text(
                                    verse.heading,
                                    fontSize = (18f * fontScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Ink,
                                    fontFamily = FontFamily.Serif,
                                    modifier = Modifier.padding(bottom = (4f * fontScale).dp)
                                )
                                if (!verse.ref.isNullOrBlank()) {
                                    Text(
                                        verse.ref,
                                        fontSize = (13f * fontScale).sp,
                                        fontStyle = FontStyle.Italic,
                                        color = Muted,
                                        fontFamily = FontFamily.Serif,
                                        modifier = Modifier.padding(bottom = (8f * fontScale).dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height((4f * fontScale).dp))
                    } else if (!verse.ref.isNullOrBlank()) {
                        Text(
                            verse.ref,
                            fontSize = (13f * fontScale).sp,
                            fontStyle = FontStyle.Italic,
                            color = Muted,
                            fontFamily = FontFamily.Serif,
                            modifier = Modifier.padding(bottom = (8f * fontScale).dp)
                        )
                    }
                    Text(
                        buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontSize = (11f * fontScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Accent,
                                    baselineShift = BaselineShift.Superscript
                                )
                            ) {
                                append(verse.verse.toString())
                            }
                            append("  ")
                            append(verse.text)
                        },
                        fontSize = (18f * fontScale).sp,
                        lineHeight = (30f * fontScale).sp,
                        color = Ink,
                        fontFamily = FontFamily.Serif
                    )
                }
            }
        } else {
            item {
                Text(
                    "This chapter is not available yet.",
                    fontSize = (16f * fontScale).sp,
                    lineHeight = (25f * fontScale).sp,
                    color = Muted
                )
            }
        }
    }

    // Floating chevrons
    val canPrev = chapter > 1
    val canNext = chapter < book.second
    AnimatedVisibility(
        visible = NavScrollState.visible.value,
        enter = fadeIn(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(220)),
        modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
    ) {
        if (canPrev) {
            FloatingChevron(
                symbol = "‹",
                onClick = { onChapterChange(chapter - 1) }
            )
        }
    }
    AnimatedVisibility(
        visible = NavScrollState.visible.value,
        enter = fadeIn(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(220)),
        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
    ) {
        if (canNext) {
            FloatingChevron(
                symbol = "›",
                onClick = { onChapterChange(chapter + 1) }
            )
        }
    }
    }
}

@Composable
fun ReaderZoomControl(
    fontScale: Float,
    onScaleChange: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Glass)
            .border(1.dp, Line, CircleShape)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZoomStepButton(
            label = "A−",
            enabled = fontScale > AppPreferences.READER_MIN_FONT_SCALE + 0.001f
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
            onScaleChange(
                (fontScale - 0.1f).coerceAtLeast(AppPreferences.READER_MIN_FONT_SCALE)
            )
        }
        Text(
            text = "${(fontScale * 100).roundToInt()}%",
            fontSize = 11.sp,
            color = Muted,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(
                    enabled = kotlin.math.abs(fontScale - 1f) > 0.01f
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    onScaleChange(1f)
                }
                .padding(horizontal = 6.dp, vertical = 7.dp)
        )
        ZoomStepButton(
            label = "A+",
            enabled = fontScale < AppPreferences.READER_MAX_FONT_SCALE - 0.001f
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
            onScaleChange(
                (fontScale + 0.1f).coerceAtMost(AppPreferences.READER_MAX_FONT_SCALE)
            )
        }
    }
}

@Composable
private fun ZoomStepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (enabled) Ink else Muted.copy(alpha = 0.45f),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    )
}

@Composable
fun FloatingChevron(symbol: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier
            .size(42.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(scheme.surfaceVariant)
            .border(1.dp, Line, CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, fontSize = 26.sp, color = scheme.onSurface)
    }
}

@Composable
fun SelectorDropdown(
    label: String,
    items: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, Line, RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text("▾", fontSize = 11.sp, color = Accent)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 280.dp)
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item, fontSize = 14.sp, color = Ink) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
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
            .padding(top = 46.dp),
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
        Spacer(Modifier.height(120.dp))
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
    val libScroll = rememberScrollState()
    NavHideOnScrollValue(libScroll.value)
    Column(
        Modifier.fillMaxSize().verticalScroll(libScroll).padding(horizontal = 22.dp, vertical = 30.dp),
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
