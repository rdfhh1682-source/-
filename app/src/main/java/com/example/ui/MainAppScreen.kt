package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MembershipStatus
import com.example.data.NoteTargetType
import com.example.data.PlatformSettings
import com.example.data.ResearchStatus
import com.example.data.UiState
import com.example.data.performSignOut
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MembershipStatusGateScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingInviteScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SectionsScreen
import com.example.ui.screens.SupervisorPanelScreen
import com.example.ui.theme.HumatAlManhajTheme

private data class NavTabItem(
    val dest: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val PRIMARY_TABS = listOf(
    NavTabItem(AppDestination.Home, "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem(AppDestination.Sections, "الأقسام", Icons.Filled.AccountTree, Icons.Outlined.AccountTree),
    NavTabItem(AppDestination.Research, "البحوث", Icons.Filled.EditNote, Icons.Outlined.EditNote),
    NavTabItem(AppDestination.Library, "المكتبة", Icons.Filled.LocalLibrary, Icons.Outlined.LocalLibrary),
    NavTabItem(AppDestination.AiAssistant, "المساعد", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
)

@Composable
fun MainAppShell(
    viewModel: AppViewModel,
    userEmail: String,
    suggestedName: String,
    initialInviteCode: String = "",
    onInviteCodeConsumed: () -> Unit = {},
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sectionsState by viewModel.sectionsState.collectAsStateWithLifecycle()
    val myPapersState by viewModel.myPapersState.collectAsStateWithLifecycle()
    val publishedPapersState by viewModel.publishedPapersState.collectAsStateWithLifecycle()
    val sharedPapersState by viewModel.sharedPapersState.collectAsStateWithLifecycle()
    val publicLibState by viewModel.publicLibraryState.collectAsStateWithLifecycle()
    val privateLibState by viewModel.privateLibraryState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val notifsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val invitationsState by viewModel.invitationsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val revisionsState by viewModel.revisionsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiStreaming by viewModel.aiStreamingText.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val aiActive by viewModel.aiActive.collectAsStateWithLifecycle()

    var authFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            authFeedback = msg
            snackbarHostState.showSnackbar(msg)
        }
    }

    val doSignOut = {
        authFeedback = null
        performSignOut(credentialManager, scope) { onSignedOut() }
    }

    when (val ps = profileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            OnboardingInviteScreen(
                suggestedName = suggestedName,
                userEmail = userEmail,
                isBusy = isBusy,
                initialInviteCode = initialInviteCode,
                feedbackMessage = authFeedback,
                onSubmit = { name, username, spec, bio, code ->
                    authFeedback = null
                    onInviteCodeConsumed()
                    viewModel.submitMembershipRequest(name, username, spec, bio, code)
                },
                onSignOut = doSignOut,
            )
        }
        is UiState.Success -> {
            val profile = ps.data
            if (profile == null) {
                OnboardingInviteScreen(
                    suggestedName = suggestedName,
                    userEmail = userEmail,
                    isBusy = isBusy,
                    initialInviteCode = initialInviteCode,
                    feedbackMessage = authFeedback,
                    onSubmit = { name, username, spec, bio, code ->
                        authFeedback = null
                        onInviteCodeConsumed()
                        viewModel.submitMembershipRequest(name, username, spec, bio, code)
                    },
                    onSignOut = doSignOut,
                )
            } else if (profile.statusEnum == MembershipStatus.SUSPENDED) {
                MembershipStatusGateScreen(
                    profile = profile,
                    onSignOut = doSignOut,
                    isSuspended = true,
                    feedbackMessage = authFeedback,
                )
            } else if (profile.statusEnum == MembershipStatus.PENDING && !viewModel.isBootstrapAdmin) {
                MembershipStatusGateScreen(
                    profile = profile,
                    onSignOut = doSignOut,
                    isSuspended = false,
                    isBusy = isBusy,
                    initialInviteCode = initialInviteCode,
                    feedbackMessage = authFeedback,
                    onRedeemInvite = { code ->
                        authFeedback = null
                        onInviteCodeConsumed()
                        viewModel.redeemInviteCode(code)
                    },
                )
            } else {
                var currentDest by remember { mutableStateOf<AppDestination>(AppDestination.Home) }
                var initialNodeId by remember { mutableStateOf<String?>(null) }
                var initialPaperId by remember { mutableStateOf<String?>(null) }
                var initialSourceId by remember { mutableStateOf<String?>(null) }

                val sections = (sectionsState as? UiState.Success)?.data.orEmpty()
                val myPapers = (myPapersState as? UiState.Success)?.data.orEmpty()
                val publishedPapers = (publishedPapersState as? UiState.Success)?.data.orEmpty()
                val sharedPapers = (sharedPapersState as? UiState.Success)?.data.orEmpty()
                val publicLib = (publicLibState as? UiState.Success)?.data.orEmpty()
                val privateLib = (privateLibState as? UiState.Success)?.data.orEmpty()
                val notes = (notesState as? UiState.Success)?.data.orEmpty()
                val notifs = (notifsState as? UiState.Success)?.data.orEmpty()
                val members = (membersState as? UiState.Success)?.data.orEmpty()
                val invitations = (invitationsState as? UiState.Success)?.data.orEmpty()
                val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
                val settings = (settingsState as? UiState.Success)?.data ?: PlatformSettings()

                val isDarkDest = currentDest == AppDestination.Sections || currentDest == AppDestination.Research

                BackHandler(enabled = currentDest != AppDestination.Home) {
                    currentDest = AppDestination.Home
                }

                val navigate: (AppDestination) -> Unit = { dest ->
                    if (dest != AppDestination.Sections) initialNodeId = null
                    if (dest != AppDestination.Research) initialPaperId = null
                    if (dest != AppDestination.Library) initialSourceId = null
                    currentDest = dest
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail && currentDest in PRIMARY_TABS.map { it.dest }) {
                                HumatAlManhajTheme(darkTheme = isDarkDest) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                    ) {
                                        PRIMARY_TABS.forEach { tab ->
                                            val selected = currentDest == tab.dest
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigate(tab.dest) },
                                                icon = {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            if (useRail) {
                                HumatAlManhajTheme(darkTheme = isDarkDest) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                    ) {
                                        PRIMARY_TABS.forEach { tab ->
                                            val selected = currentDest == tab.dest
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { navigate(tab.dest) },
                                                icon = {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                            )
                                        }
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (currentDest) {
                                    AppDestination.Home -> HomeScreen(
                                        profile = profile,
                                        sectionsCount = sections.count { !it.softDeleted },
                                        papersCount = (myPapers + publishedPapers).distinctBy { it.id }.count { !it.softDeleted },
                                        libraryCount = (publicLib + privateLib).distinctBy { it.id }.size,
                                        notesCount = notes.size,
                                        unreadNotifs = notifs.count { !it.readFlag },
                                        recentPublished = publishedPapers.filter { it.statusEnum == ResearchStatus.PUBLISHED && !it.softDeleted },
                                        onNavigate = navigate,
                                        onOpenResearch = { p ->
                                            initialPaperId = p.id
                                            currentDest = AppDestination.Research
                                        },
                                    )
                                    AppDestination.Sections -> SectionsScreen(
                                        profile = profile,
                                        allSections = sections,
                                        revisionsState = revisionsState,
                                        isBusy = isBusy,
                                        initialNodeId = initialNodeId,
                                        onBack = { navigate(AppDestination.Home) },
                                        onSaveNode = { id, parentId, title, content, refs, type, vis, sort, atts, summary, onDone ->
                                            viewModel.saveSectionNode(id, parentId, title, content, refs, type, vis, sort, atts, summary, onDone)
                                        },
                                        onSoftDelete = { n, d -> viewModel.softDeleteSection(n, d) },
                                        onPermanentDelete = { n -> viewModel.permanentDeleteSection(n) },
                                        onLoadRevisions = { id -> viewModel.loadRevisions("sections", id) },
                                        onSaveNote = { tt, tid, title, text, fav -> viewModel.saveNote(null, tt, tid, title, text, fav) },
                                    )
                                    AppDestination.Research -> ResearchScreen(
                                        profile = profile,
                                        myPapers = myPapers,
                                        publishedPapers = publishedPapers,
                                        sharedPapers = sharedPapers,
                                        directoryMembers = members,
                                        revisionsState = revisionsState,
                                        isBusy = isBusy,
                                        initialPaperId = initialPaperId,
                                        onBack = { navigate(AppDestination.Home) },
                                        onSavePaper = { id, title, abs, body, refs, tmpl, cat, vis, shared, atts, submit, summary, onDone ->
                                            viewModel.saveResearchPaper(id, title, abs, body, refs, tmpl, cat, vis, shared, atts, submit, summary, onDone)
                                        },
                                        onDeletePaper = { p -> viewModel.deleteResearchPaper(p) },
                                        onReviewPaper = { p, st, note -> viewModel.reviewResearchPaper(p, st, note) },
                                        onLoadRevisions = { id -> viewModel.loadRevisions("research_papers", id) },
                                        onSaveNote = { tt, tid, title, text, fav -> viewModel.saveNote(null, tt, tid, title, text, fav) },
                                    )
                                    AppDestination.Library -> LibraryScreen(
                                        profile = profile,
                                        publicSources = publicLib,
                                        privateSources = privateLib,
                                        isBusy = isBusy,
                                        initialSourceId = initialSourceId,
                                        onBack = { navigate(AppDestination.Home) },
                                        onAddSource = { isPriv, title, author, type, cat, vol, sum, excerpt, pub, year, att, onDone ->
                                            viewModel.addLibrarySource(isPriv, title, author, type, cat, vol, sum, excerpt, pub, year, att, onDone)
                                        },
                                        onDeleteSource = { isPriv, src -> viewModel.deleteLibrarySource(isPriv, src) },
                                        onSaveNote = { tt, tid, title, text, fav -> viewModel.saveNote(null, tt, tid, title, text, fav) },
                                    )
                                    AppDestination.Search -> SearchScreen(
                                        query = searchQuery,
                                        onQueryChange = { viewModel.updateSearchQuery(it) },
                                        hits = remember(searchQuery, sections, myPapers, publishedPapers, publicLib, privateLib) {
                                            viewModel.runSearch(searchQuery)
                                        },
                                        onBack = { navigate(AppDestination.Home) },
                                        onOpenHit = { hit ->
                                            when (hit.targetType) {
                                                NoteTargetType.SECTION -> {
                                                    initialNodeId = hit.targetId
                                                    currentDest = AppDestination.Sections
                                                }
                                                NoteTargetType.RESEARCH -> {
                                                    initialPaperId = hit.targetId
                                                    currentDest = AppDestination.Research
                                                }
                                                NoteTargetType.LIBRARY -> {
                                                    initialSourceId = hit.targetId
                                                    currentDest = AppDestination.Library
                                                }
                                                NoteTargetType.GENERAL -> Unit
                                            }
                                        },
                                    )
                                    AppDestination.AiAssistant -> AiAssistantScreen(
                                        messages = aiMessages,
                                        streamingText = aiStreaming,
                                        errorMessage = aiError,
                                        isActive = aiActive,
                                        aiEnabled = settings.aiEnabled && profile.canUseAi,
                                        onBack = { navigate(AppDestination.Home) },
                                        onAsk = { viewModel.askScientificAi(it) },
                                        onClear = { viewModel.clearAiChat() },
                                        onSaveToNotes = { tt, tid, title, text, fav -> viewModel.saveNote(null, tt, tid, title, text, fav) },
                                    )
                                    AppDestination.Notes -> NotesScreen(
                                        notes = notes,
                                        onBack = { navigate(AppDestination.Home) },
                                        onSaveNote = { id, tt, tid, title, text, fav -> viewModel.saveNote(id, tt, tid, title, text, fav) },
                                        onDeleteNote = { viewModel.deleteNote(it) },
                                    )
                                    AppDestination.Notifications -> NotificationsScreen(
                                        notifications = notifs,
                                        onBack = { navigate(AppDestination.Home) },
                                        onMarkRead = { viewModel.markNotificationRead(it) },
                                    )
                                    AppDestination.Profile -> ProfileScreen(
                                        profile = profile,
                                        email = userEmail,
                                        isBusy = isBusy,
                                        onBack = { navigate(AppDestination.Home) },
                                        onSave = { name, user, spec, bio, priv -> viewModel.updateProfile(name, user, spec, bio, priv) },
                                        onSignOut = doSignOut,
                                    )
                                    AppDestination.AdminPanel -> AdminPanelScreen(
                                        members = members,
                                        invitations = invitations,
                                        sections = sections,
                                        papers = (publishedPapers + myPapers).distinctBy { it.id },
                                        librarySources = publicLib,
                                        auditLogs = auditLogs,
                                        settings = settings,
                                        isBusy = isBusy,
                                        onBack = { navigate(AppDestination.Home) },
                                        onCreateInvite = { code, role, max, note, onDone -> viewModel.createInvitation(code, role, max, note, onDone) },
                                        onToggleInvite = { viewModel.toggleInvitation(it) },
                                        onDeleteInvite = { viewModel.deleteInvitation(it) },
                                        onUpdateMember = { m, r, st, q, cSec, cEdit, cDel, cRev, cLib, cAi, cUsr, onDone ->
                                            viewModel.updateMemberPermissions(m, r, st, q, cSec, cEdit, cDel, cRev, cLib, cAi, cUsr, onDone)
                                        },
                                        onReviewPaper = { p, st, note -> viewModel.reviewResearchPaper(p, st, note) },
                                        onSaveSettings = { days, quota, ai, inst, inv, bk -> viewModel.saveSettings(days, quota, ai, inst, inv, bk) },
                                    )
                                    AppDestination.SupervisorPanel -> SupervisorPanelScreen(
                                        profile = profile,
                                        sections = sections,
                                        auditLogs = auditLogs,
                                        onBack = { navigate(AppDestination.Home) },
                                        onNavigate = navigate,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
