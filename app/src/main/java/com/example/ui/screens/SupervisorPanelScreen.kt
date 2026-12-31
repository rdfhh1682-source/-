package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.MemberProfile
import com.example.data.SectionNode
import com.example.ui.AppDestination
import com.example.ui.components.StatusPill
import com.example.util.formatTimestampArabic

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupervisorPanelScreen(
    profile: MemberProfile,
    sections: List<SectionNode>,
    auditLogs: List<AuditLog>,
    onBack: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
) {
    val mySections = sections.filter { it.authorId == profile.userId && !it.softDeleted }
    val myLogs = auditLogs.filter { it.actorId == profile.userId }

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
                        Text("لوحة تحكم المشرف", style = MaterialTheme.typography.titleLarge)
                        Text("أعمالك، صلاحياتك الممنوحة، وسجل نشاطك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("صلاحيات الإشراف النشطة", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (profile.canCreateOrEditSections) StatusPill("إنشاء الخانات والتحرير", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            if (profile.canSoftDeleteSections) StatusPill("سلة المحذوفات", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            if (profile.canReview) StatusPill("مراجعة البحوث", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            if (profile.canEditPublicLibrary) StatusPill("المكتبة العامة", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { onNavigate(AppDestination.Sections) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إدارة الأقسام")
                    }
                    OutlinedButton(onClick = { onNavigate(AppDestination.Library) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.LocalLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("المكتبة العامة")
                    }
                }
            }

            item {
                Text("الأقسام والخانات التي أنشأتها (${mySections.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (mySections.isEmpty()) {
                item { Text("لم تقم بإنشاء خانات علمية بعد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(mySections.take(15), key = { it.id }) { sec ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(sec.title, style = MaterialTheme.typography.titleSmall)
                            Text("${sec.typeEnum.arabicLabel} • ${sec.attachmentLabels.size} مرفق • إصدار ${sec.versionCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text("سجل نشاطك (${myLogs.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (myLogs.isEmpty()) {
                item { Text("لا يوجد نشاط مسجّل بعد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(myLogs.take(30), key = { it.id }) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            Text(formatTimestampArabic(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
