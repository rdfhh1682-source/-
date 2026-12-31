package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MemberProfile
import com.example.data.ProfilePrivacy
import com.example.ui.components.LionBrandBadge
import com.example.ui.components.MembershipStatusBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.StorageQuotaCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: MemberProfile,
    email: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (displayName: String, username: String, specialty: String, bio: String, privacy: ProfilePrivacy) -> Unit,
    onSignOut: () -> Unit,
) {
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var specialty by remember(profile.specialty) { mutableStateOf(profile.specialty) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var privacy by remember(profile.privacy) { mutableStateOf(profile.privacyEnum) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع") }
                    Text("الملف الشخصي العلمي", style = MaterialTheme.typography.titleLarge)
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LionBrandBadge(size = 64.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(profile.roleEnum.arabicLabel, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            MembershipStatusBadge(profile.statusEnum)
                        }
                    }
                }
            }

            StorageQuotaCard(usedMb = profile.storageUsedMb, quotaMb = profile.storageQuotaMb)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الصلاحيات المفعّلة لحسابك", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (profile.canCreateOrEditSections) StatusPill("إنشاء وتحرير الأقسام", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                        if (profile.canSoftDeleteSections) StatusPill("سلة المحذوفات", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                        if (profile.canReview) StatusPill("مراجعة ونشر البحوث", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                        if (profile.canEditPublicLibrary) StatusPill("إدارة المكتبة العامة", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                        if (profile.canUseAi) StatusPill("المساعد العلمي", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                        StatusPill("قراءة وتصدير والبحث", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تعديل البيانات والخصوصية", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("الاسم العلمي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("اسم المستخدم / الكنية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("التخصص العلمي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("السيرة العلمية المختصرة") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Text("مستوى خصوصية الملف:", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProfilePrivacy.entries.forEach { p ->
                            FilterChip(selected = privacy == p, onClick = { privacy = p }, label = { Text(p.arabicLabel) })
                        }
                    }
                    Button(
                        onClick = { onSave(displayName, username, specialty, bio, privacy) },
                        enabled = !isBusy && displayName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_button"),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ التعديلات")
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
