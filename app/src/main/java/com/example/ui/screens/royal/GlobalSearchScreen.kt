package com.example.ui.screens.royal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.PyqPaper
import com.example.data.cloud.TopperCopy
import com.example.data.local.BatchEntity
import com.example.data.local.CurrentAffairEntity
import com.example.data.local.PdfResourceEntity
import com.example.data.local.QuestionEntity
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.SaffronGold
import com.example.util.FlashcardStore

private data class SearchHit(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onOpen: () -> Unit
)

@Composable
fun GlobalSearchScreen(
    batches: List<BatchEntity>,
    pdfs: List<PdfResourceEntity>,
    questions: List<QuestionEntity>,
    affairs: List<CurrentAffairEntity>,
    pyqPapers: List<PyqPaper>,
    toppersCopies: List<TopperCopy>,
    onOpenBatch: (BatchEntity) -> Unit,
    onOpenPdf: (String, String) -> Unit,
    onOpenAffairs: () -> Unit,
    onOpenTests: () -> Unit,
    onBack: () -> Unit,
    onOpenLibrary: () -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var recents by remember { mutableStateOf(FlashcardStore.loadRecentSearches(context)) }
    val categories = listOf("All", "Batches", "PDFs", "PYQs", "Toppers", "MCQs", "Affairs")

    val allHits = remember(query, category, batches, pdfs, questions, affairs, pyqPapers, toppersCopies) {
        val q = query.trim().lowercase()
        val raw = buildList {
            batches.forEach { b ->
                add(SearchHit("b_${b.id}", "Batches", b.title, "${b.targetExam} • ${b.teacherName}", Icons.Default.PlayCircleOutline, SaffronGold) { onOpenBatch(b) })
            }
            pdfs.forEach { p ->
                add(SearchHit("pdf_${p.id}", "PDFs", p.title, "${p.subject.ifBlank { p.examTag }} • ${p.pages} pages", Icons.Default.MenuBook, ElectricCyan) { onOpenLibrary() })
            }
            pyqPapers.forEach { pyq ->
                add(SearchHit("pyq_${pyq.id}", "PYQs", pyq.title, "${pyq.examName} ${pyq.year} • ${pyq.stage}", Icons.Default.MenuBook, SaffronGold) {
                    if (pyq.pdfUrl.isNotBlank()) onOpenPdf(pyq.title, pyq.pdfUrl)
                })
            }
            toppersCopies.forEach { tc ->
                add(SearchHit("top_${tc.id}", "Toppers", tc.title, "${tc.topperName} • ${tc.rankLabel} • ${tc.paper}", Icons.Default.WorkspacePremium, EmeraldNeon) {
                    if (tc.pdfUrl.isNotBlank()) onOpenPdf(tc.title, tc.pdfUrl)
                })
            }
            questions.take(120).forEach { mc ->
                add(SearchHit("mc_${mc.id}", "MCQs", mc.questionText, "${mc.subjectTag} • ${mc.examTag}", Icons.Default.Quiz, ElectricCyan) { onOpenTests() })
            }
            affairs.forEach { ca ->
                add(SearchHit("ca_${ca.id}", "Affairs", ca.headline, "${ca.category} • ${ca.date}", Icons.Default.Newspaper, EmeraldNeon) { onOpenAffairs() })
            }
        }
        raw.filter { hit ->
            (category == "All" || hit.category == category) &&
                (q.isBlank() || hit.title.lowercase().contains(q) || hit.subtitle.lowercase().contains(q))
        }.take(40)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(ObsidianSurface).padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ObsidianTextPrimary)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search batches, PDFs, PYQs, MCQs...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SaffronGold) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp).testTag("global_search_input")
            )
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                val active = cat == category
                Box(
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (active) SaffronGold else ObsidianCard)
                        .border(1.dp, if (active) SaffronGold else ObsidianBorder, RoundedCornerShape(14.dp))
                        .clickable { category = cat }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(cat, color = if (active) Color(0xFF091022) else ObsidianTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (query.isBlank() && recents.isNotEmpty()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Recent Searches", color = ObsidianTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recents) { term ->
                        Row(
                            modifier = Modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).background(ObsidianCard)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                .clickable { query = term }.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(term, color = ObsidianTextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (allHits.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No matches found for \"$query\"", color = ObsidianTextSecondary)
                    }
                }
            } else {
                items(allHits, key = { it.id }) { hit ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                if (query.isNotBlank()) recents = FlashcardStore.saveRecentSearch(context, query)
                                hit.onOpen()
                            }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(hit.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(hit.icon, contentDescription = hit.category, tint = hit.accent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hit.category.uppercase(), color = hit.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            Text(hit.title, color = ObsidianTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(hit.subtitle, color = ObsidianTextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
