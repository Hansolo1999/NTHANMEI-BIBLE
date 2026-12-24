package com.newbible.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.newbible.app.data.CatholicBookCatalog
import com.newbible.app.data.EnglishBookNames

private val Olive = Color(0xFF858C65)
private val Ink = Color(0xFF20211D)
private val Paper = Color.White
private val Muted = Color(0xFF858585)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NewBibleApp() }
    }
}

@Composable
fun NewBibleApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedBook by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var selectedChapter by remember { mutableIntStateOf(0) }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Olive,
            background = Paper,
            surface = Paper,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        Scaffold(
            containerColor = Paper,
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White.copy(alpha = 0.90f),
                    tonalElevation = 0.dp
                ) {
                    val tabs = listOf("Home", "Bible", "Search", "Library", "Settings")
                    val icons = listOf("⌂", "▤", "⌕", "♡", "⚙")

                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Text(icons[index], fontSize = 21.sp) },
                            label = { Text(tab, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Olive,
                                selectedTextColor = Olive,
                                indicatorColor = Olive.copy(alpha = 0.12f),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (selectedTab) {
                    0 -> HomeScreen()
                    1 -> when {
                        selectedBook == null -> BibleLibraryScreen(
                            onBookClick = { selectedBook = it }
                        )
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
                    else -> PlaceholderScreen(tabsName(selectedTab))
                }
            }
        }
    }
}

private fun tabsName(index: Int) =
    listOf("Home", "Bible", "Search", "Library", "Settings")[index]

@Composable
fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(horizontal = 24.dp)
            .padding(top = 32.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("NEW BIBLE", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("☼", fontSize = 23.sp, color = Olive)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Good day.", fontSize = 34.sp, fontFamily = FontFamily.Serif, color = Ink)
            Text("Take a moment with Scripture.", fontSize = 14.sp, color = Muted)
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionLabel("TODAY'S VERSE")
            Text(
                "In the beginning God created the heaven and the earth.",
                fontSize = 27.sp,
                lineHeight = 38.sp,
                fontFamily = FontFamily.Serif,
                color = Ink
            )
            Text("GENESIS 1:1", fontSize = 11.sp, letterSpacing = 1.5.sp, color = Muted)
        }

        HorizontalDivider(color = Color(0xFFEAEAE5))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("CONTINUE READING")
            Text("Genesis", fontSize = 23.sp, fontFamily = FontFamily.Serif)
            Text("Chapter 1", fontSize = 13.sp, color = Muted)
        }
    }
}

@Composable
fun BibleLibraryScreen(onBookClick: (Pair<String, Int>) -> Unit) {
    val books = CatholicBookCatalog.books
    val names = EnglishBookNames.names

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("The Bible", fontSize = 34.sp, fontFamily = FontFamily.Serif, color = Ink)
            Spacer(Modifier.height(6.dp))
            Text("Catholic edition · 73 books", fontSize = 13.sp, color = Muted)
            Spacer(Modifier.height(28.dp))
        }

        item { SectionLabel("OLD TESTAMENT · 46 BOOKS") }

        items(books.take(46).zip(names.take(46))) { (book, name) ->
            BookRow(name, book.chapterCount) { onBookClick(name to book.chapterCount) }
        }

        item {
            Spacer(Modifier.height(18.dp))
            SectionLabel("NEW TESTAMENT · 27 BOOKS")
        }

        items(books.drop(46).zip(names.drop(46))) { (book, name) ->
            BookRow(name, book.chapterCount) { onBookClick(name to book.chapterCount) }
        }
    }
}

@Composable
fun BookRow(name: String, chapters: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(name, fontSize = 17.sp, fontFamily = FontFamily.Serif, color = Ink)
        Text("$chapters chapters", fontSize = 12.sp, color = Muted)
    }
    HorizontalDivider(color = Color(0xFFEAEAE5))
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.8.sp,
        color = Olive
    )
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize().background(Paper),
        contentAlignment = Alignment.Center
    ) {
        Text(title, fontSize = 30.sp, fontFamily = FontFamily.Serif)
    }
}


@Composable
fun ChapterSelectionScreen(
    book: Pair<String, Int>,
    onBack: () -> Unit,
    onChapterClick: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(24.dp)
    ) {
        Text(
            "‹  All books",
            color = Olive,
            fontSize = 15.sp,
            modifier = Modifier.clickable(onClick = onBack)
        )

        Spacer(Modifier.height(30.dp))

        Text(
            book.first,
            fontSize = 34.sp,
            fontFamily = FontFamily.Serif,
            color = Ink
        )

        Text(
            "${book.second} chapters",
            color = Muted,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(28.dp))

        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(book.second) { index ->
                Surface(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clickable { onChapterClick(index + 1) },
                    shape = RoundedCornerShape(14.dp),
                    color = Olive.copy(alpha = 0.10f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "${index + 1}",
                            fontSize = 19.sp,
                            fontFamily = FontFamily.Serif,
                            color = Ink
                        )
                    }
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
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(24.dp)
    ) {
        Text(
            "‹  Chapters",
            color = Olive,
            fontSize = 15.sp,
            modifier = Modifier.clickable(onClick = onBack)
        )

        Spacer(Modifier.height(36.dp))

        Text(
            book.first,
            fontSize = 17.sp,
            color = Muted
        )

        Text(
            "Chapter $chapter",
            fontSize = 36.sp,
            fontFamily = FontFamily.Serif,
            color = Ink
        )

        Spacer(Modifier.height(28.dp))
        HorizontalDivider(color = Color(0xFFEAEAE5))
        Spacer(Modifier.height(28.dp))

        Text(
            "Scripture text is not available yet.",
            fontSize = 17.sp,
            fontFamily = FontFamily.Serif,
            color = Ink
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Import a licensed Bible translation to read this chapter offline.",
            fontSize = 13.sp,
            color = Muted,
            lineHeight = 20.sp
        )
    }
}
