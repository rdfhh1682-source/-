package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NoteTargetType
import com.example.data.SearchHit
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusHighlightLight
import com.example.util.highlightArabicMatches

@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    hits: List<SearchHit>,
    onBack: () -> Unit,
    onOpenHit: (SearchHit) -> Unit,
) {
    var filterType by remember { mutableStateOf<NoteTargetType?>(null) }
    val filteredHits = remember(hits, filterType) {
        if (filterType == null) hits else hits.filter { it.targetType == filterType }
    }
    val totalOccurrences = remember(filteredHits) { filteredHits.sumOf { it.occurrenceCount } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع") }
                    Column {
                        Text("محرك البحث العلمي", style = MaterialTheme.typography.titleLarge)
                        Text("بحث ذكي يراعي الهمزات والتشكيل مع تمييز النتائج وعدد التكرار", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("ابحث في الكتب، البحوث، الروايات، والأقسام...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("global_search_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("الكل") })
                    FilterChip(selected = filterType == NoteTargetType.SECTION, onClick = { filterType = NoteTargetType.SECTION }, label = { Text("الأقسام") })
                    FilterChip(selected = filterType == NoteTargetType.RESEARCH, onClick = { filterType = NoteTargetType.RESEARCH }, label = { Text("البحوث") })
                    FilterChip(selected = filterType == NoteTargetType.LIBRARY, onClick = { filterType = NoteTargetType.LIBRARY }, label = { Text("المكتبة") })
                }
                if (query.isNotBlank()) {
                    Text(
                        text = "عُثر على ${filteredHits.size} نتيجة • إجمالي مرات التكرار: $totalOccurrences",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (query.isBlank()) {
                EmptyStateView(
                    icon = Icons.Outlined.Search,
                    title = "ابدأ البحث المنهجي",
                    subtitle = "اكتب كلمة أو عبارة علمية؛ سيتجاهل المحرك التشكيل والفروق الشكلية للهمزات ويعرض جميع النتائج مميّزة مع عدد التكرار.",
                )
            } else if (filteredHits.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Search,
                    title = "لا توجد نتائج مطابقة لـ «$query»",
                    subtitle = "جرّب استخدام مفردات أعم أو إزالة الفلتر المحدد.",
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredHits, key = { "${it.targetType}_${it.targetId}" }) { hit ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenHit(hit) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = highlightArabicMatches(hit.title, query, StatusHighlightLight, Color.Black),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(
                                        label = "${hit.occurrenceCount} تكرار",
                                        textColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    )
                                }
                                Text(hit.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = highlightArabicMatches(hit.excerpt, query, StatusHighlightLight, Color.Black),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(20.dp)) }
                }
            }
        }
    }
}
