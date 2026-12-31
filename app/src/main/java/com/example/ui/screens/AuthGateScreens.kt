package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MemberProfile
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.LionBrandBadge
import com.example.ui.components.MembershipStatusBadge
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.PetrolGreen
import com.example.ui.theme.PetrolTealDarkMode

@Composable
fun SignInGateScreen(
    initialCode: String = "",
    onCodeChange: (String) -> Unit = {},
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var entryCode by remember(initialCode) { mutableStateOf(initialCode) }

    val bannerPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_scholarly_banner) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
    ) {
        AsyncImage(
            model = R.drawable.img_scholarly_banner,
            contentDescription = null,
            placeholder = bannerPreview,
            error = bannerPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.55f,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.35f),
                            DarkBackground.copy(alpha = 0.85f),
                            DarkBackground,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LionBrandBadge(size = 96.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = "حُماة المنهج",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "منصة علمية متكاملة للبحوث والمكتبات والاستدلالات والأقسام المنهجية وإدارة الباحثين",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.84f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF14191D).copy(alpha = 0.92f),
                border = BorderStroke(1.dp, PetrolTealDarkMode.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = null, tint = PetrolTealDarkMode, modifier = Modifier.size(18.dp))
                        Text(
                            text = "التسجيل بالدعوات والأكواد المعتمدة",
                            style = MaterialTheme.typography.titleSmall,
                            color = PetrolTealDarkMode,
                        )
                    }
                    Text(
                        text = "أدخل كود الدعوة الصادر من المدير العام (عضو، مشرف، أو مدير إداري) ثم تابع التحقق بهويتك عبر Google لتفعيل صلاحياتك تلقائياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.76f),
                        textAlign = TextAlign.Center,
                    )

                    OutlinedTextField(
                        value = entryCode,
                        onValueChange = {
                            val cleaned = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' }
                            entryCode = cleaned
                            onCodeChange(cleaned)
                        },
                        label = { Text("كود الدخول / الدعوة (اختياري)", color = Color.White.copy(alpha = 0.78f)) },
                        placeholder = { Text("مثال: ADM-XXXX أو SUP-XXXX", color = Color.White.copy(alpha = 0.45f)) },
                        leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, tint = PetrolTealDarkMode) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signin_invite_code_input"),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = PetrolTealDarkMode,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            cursorColor = PetrolTealDarkMode,
                        ),
                    )

                    Text(
                        text = "ملاحظة: حساب المدير العام المعتمد يدخل مباشرةً عبر Google دون الحاجة لإدخال كود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = PetrolTealDarkMode.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                    )

                    if (errorMessage != null) {
                        Surface(
                            color = Color(0xFF4F1418),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = Color(0xFFFFD8D9),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                },
                            )
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PetrolGreen,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (entryCode.isNotBlank()) "متابعة التفعيل بالكود عبر Google"
                                else "تسجيل الدخول بحساب Google",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "مجاني بالكامل • سحابي • عربي • موثّق المصادر",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
fun OnboardingInviteScreen(
    suggestedName: String,
    userEmail: String,
    isBusy: Boolean,
    initialInviteCode: String = "",
    feedbackMessage: String? = null,
    onSubmit: (displayName: String, username: String, specialty: String, bio: String, inviteCode: String) -> Unit,
    onSignOut: () -> Unit,
) {
    var displayName by remember { mutableStateOf(suggestedName) }
    var username by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var inviteCode by remember(initialInviteCode) { mutableStateOf(initialInviteCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LionBrandBadge(size = 64.dp)
        Text("بوابة الدعوة والتوثيق الإداري", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            "مرحباً بك في منصة حُماة المنهج ($userEmail). إذا كان لديك كود دعوة من المدير العام (عضو أو مشرف)، فسيتم تفعيل حسابك وصلاحياتك فوراً.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (!feedbackMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().testTag("onboarding_feedback_banner"),
            ) {
                Text(
                    text = feedbackMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it.uppercase() },
                    label = { Text("رمز الدعوة (عضو أو مشرف)") },
                    placeholder = { Text("مثال: SUP-AB12 أو MBR-XY34") },
                    supportingText = {
                        Text(
                            if (inviteCode.isNotBlank()) "سيتم التحقق من الكود وتفعيل العضوية تلقائياً."
                            else "اتركه فارغاً فقط إذا كنت تريد إرسال طلب مراجعة يدوي للإدارة."
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("invite_code_input"),
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("الاسم العلمي الكامل *") },
                    leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("display_name_input"),
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("اسم المستخدم / الكنية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = { Text("التخصص العلمي") },
                    placeholder = { Text("مثال: أصول الفقه، الحديث، العقيدة، التاريخ...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("نبذة موجزة عن اهتماماتك البحثية") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { onSubmit(displayName, username, specialty, bio, inviteCode.trim()) },
                    enabled = !isBusy && displayName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_membership_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(20.dp), Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            if (inviteCode.isNotBlank()) "تفعيل العضوية بكود الدعوة"
                            else "إرسال طلب مراجعة بدون كود"
                        )
                    }
                }
            }
        }

        OutlinedButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_onboarding_button")) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تسجيل الخروج")
        }
    }
}

@Composable
fun MembershipStatusGateScreen(
    profile: MemberProfile,
    onSignOut: () -> Unit,
    isSuspended: Boolean,
    isBusy: Boolean = false,
    initialInviteCode: String = "",
    feedbackMessage: String? = null,
    onRedeemInvite: (String) -> Unit = {},
) {
    var pendingInviteCode by remember(initialInviteCode) { mutableStateOf(initialInviteCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LionBrandBadge(size = 72.dp)
        Spacer(Modifier.height(16.dp))
        Icon(
            imageVector = if (isSuspended) Icons.Outlined.Block else Icons.Outlined.HourglassTop,
            contentDescription = null,
            tint = if (isSuspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (isSuspended) "تم تعليق العضوية مؤقتاً" else "طلبك قيد المراجعة الإدارية",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        MembershipStatusBadge(profile.statusEnum)
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (isSuspended) {
                "يرجى التواصل مع الإدارة العامة لمنصة حُماة المنهج لمراجعة حالة الحساب."
            } else {
                "أهلاً ${profile.displayName}. تم استلام طلب التوثيق الخاص بك بنجاح" +
                    (if (profile.inviteCodeUsed.isNotBlank()) " برمز الدعوة (${profile.inviteCodeUsed})" else "") +
                    "، وسيتم فتح جميع الأقسام فور اعتماد المدير العام أو إدخال كود دعوة فعّال."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (!feedbackMessage.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).testTag("status_gate_feedback_banner"),
            ) {
                Text(
                    text = feedbackMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (!isSuspended) {
            Spacer(Modifier.height(20.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "لديك كود دعوة من المدير العام؟",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = pendingInviteCode,
                        onValueChange = { pendingInviteCode = it.uppercase() },
                        label = { Text("أدخل كود العضو أو المشرف") },
                        leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pending_invite_code_input"),
                    )
                    Button(
                        onClick = { onRedeemInvite(pendingInviteCode.trim()) },
                        enabled = !isBusy && pendingInviteCode.trim().length >= 4,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("redeem_pending_invite_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(Modifier.size(20.dp), Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("تفعيل بالكود")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    "بمجرد اعتماد الإدارة أو تفعيل الكود ستُفتح هذه الشاشة تلقائياً دون الحاجة لإعادة التشغيل.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        OutlinedButton(onClick = onSignOut) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تسجيل الخروج")
        }
    }
}
