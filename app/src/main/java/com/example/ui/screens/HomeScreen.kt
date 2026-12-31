package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MemberProfile
import com.example.data.ResearchPaper
import com.example.ui.AppDestination
import com.example.ui.components.LionBrandBadge
import com.example.ui.components.ResearchStatusBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.PetrolTealDarkMode

@Composable
fun HomeScreen(
    profile: MemberProfile,
    sectionsCount: Int,
    papersCount: Int,
    libraryCount: Int,
    notesCount: Int,
    unreadNotifs: Int,
    recentPublished: List<ResearchPaper>,
    onNavigate: (AppDestination) -> Unit,
    onOpenResearch: (ResearchPaper) -> Unit,
) {
    val bannerPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_scholarly_banner) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Brand Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(DarkSurface),
            ) {
                AsyncImage(
                    model = R.drawable.img_scholarly_banner,
                    contentDescription = "خلفية حُماة المنهج",
                    placeholder = bannerPreview,
                    error = bannerPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(166.dp),
                    alpha = 0.8f,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(166.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A1D1B).copy(alpha = 0.85f), Color.Black.copy(alpha = 0.5f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LionBrandBadge(size = 52.dp)
                            Column {
                                Text(
                                    text = "حُماة المنهج",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                )
                                Text(
                                    text = "مرحباً، ${profile.displayName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        StatusPill(
                            label = profile.roleEnum.arabicLabel,
                            textColor = PetrolTealDarkMode,
                            containerColor = Color.Black.copy(alpha = 0.45f),
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    // Search trigger bar
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(AppDestination.Search) }
                            .testTag("home_search_bar"),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Text(
                                "ابحث في الكتب والبحوث والروايات والأقسام...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile("الأقسام والخانات", sectionsCount.toString(), Modifier.weight(1f)) {
                    onNavigate(AppDestination.Sections)
                }
                MetricTile("البحوث", papersCount.toString(), Modifier.weight(1f)) {
                    onNavigate(AppDestination.Research)
                }
                MetricTile("المصادر", libraryCount.toString(), Modifier.weight(1f)) {
                    onNavigate(AppDestination.Library)
                }
                MetricTile("ملاحظاتي", notesCount.toString(), Modifier.weight(1f)) {
                    onNavigate(AppDestination.Notes)
                }
            }
        }

        // Primary Dark Workspaces Banner Row
        item {
            Text(
                "مساحات العمل العلمية",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkFeatureCard(
                    title = "الأقسام والخانات",
                    subtitle = "هيكل شجري غير محدود",
                    icon = Icons.Outlined.AccountTree,
                    modifier = Modifier.weight(1f).testTag("home_card_sections"),
                    onClick = { onNavigate(AppDestination.Sections) },
                )
                DarkFeatureCard(
                    title = "البحوث والاستدلالات",
                    subtitle = "محرر أكاديمي ومراجع",
                    icon = Icons.Outlined.EditNote,
                    modifier = Modifier.weight(1f).testTag("home_card_research"),
                    onClick = { onNavigate(AppDestination.Research) },
                )
            }
        }

        // Core Modules Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LightModuleCard(
                        title = "المكتبة العلمية",
                        subtitle = "مكتبة عامة وخاصة",
                        icon = Icons.Outlined.LocalLibrary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppDestination.Library) },
                    )
                    LightModuleCard(
                        title = "المساعد العلمي",
                        subtitle = "إجابات موثّقة بالمصادر",
                        icon = Icons.Outlined.AutoAwesome,
                        modifier = Modifier.weight(1f).testTag("home_card_ai"),
                        onClick = { onNavigate(AppDestination.AiAssistant) },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LightModuleCard(
                        title = "المفضلة والملاحظات",
                        subtitle = "علامات خاصة بالباحث",
                        icon = Icons.Outlined.BookmarkBorder,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppDestination.Notes) },
                    )
                    LightModuleCard(
                        title = "الإشعارات",
                        subtitle = if (unreadNotifs > 0) "$unreadNotifs إشعار غير مقروء" else "لا توجد تنبيهات جديدة",
                        icon = Icons.Outlined.Notifications,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppDestination.Notifications) },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LightModuleCard(
                        title = "الملف العلمي",
                        subtitle = "الخصوصية وحصة التخزين",
                        icon = Icons.Outlined.Person,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppDestination.Profile) },
                    )
                    if (profile.isSupervisorOrAbove) {
                        LightModuleCard(
                            title = if (profile.isAdmin) "لوحة المدير العام" else "لوحة المشرف",
                            subtitle = if (profile.isAdmin) "إحصائيات وصلاحيات شاملة" else "إدارة الأقسام والمراجعة",
                            icon = if (profile.isAdmin) Icons.Outlined.AdminPanelSettings else Icons.Outlined.SupervisorAccount,
                            highlighted = true,
                            modifier = Modifier.weight(1f).testTag("home_card_admin"),
                            onClick = {
                                onNavigate(if (profile.isAdmin) AppDestination.AdminPanel else AppDestination.SupervisorPanel)
                            },
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        if (profile.isAdmin) {
            item {
                OutlinedSupervisorShortcut(onClick = { onNavigate(AppDestination.SupervisorPanel) })
            }
        }

        // Latest Published Research
        if (recentPublished.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("أحدث البحوث المنشورة", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "عرض الكل",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onNavigate(AppDestination.Research) }.padding(8.dp),
                    )
                }
            }
            items(recentPublished.take(4), key = { it.id }) { paper ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenResearch(paper) },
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
                                paper.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            ResearchStatusBadge(paper.statusEnum)
                        }
                        Text(
                            "${paper.authorName} • ${paper.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DarkFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, PetrolTealDarkMode.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PetrolTealDarkMode.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = PetrolTealDarkMode, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LightModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun OutlinedSupervisorShortcut(onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.SupervisorAccount, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("فتح لوحة المشرف (متابعة الأقسام والمرفقات وسجل النشاط)", style = MaterialTheme.typography.titleSmall)
        }
    }
}
