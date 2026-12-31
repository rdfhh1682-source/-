package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.data.AiAssistantRepository
import com.example.data.AiCitationMessage
import com.example.data.AppNotification
import com.example.data.AuditLog
import com.example.data.ContentVisibility
import com.example.data.Invitation
import com.example.data.LibrarySource
import com.example.data.ManhajRepository
import com.example.data.MemberProfile
import com.example.data.MemberRole
import com.example.data.MembershipStatus
import com.example.data.NodeType
import com.example.data.NoteTargetType
import com.example.data.PersonalNote
import com.example.data.PlatformSettings
import com.example.data.ProfilePrivacy
import com.example.data.ResearchPaper
import com.example.data.ResearchStatus
import com.example.data.ResearchTemplate
import com.example.data.ResearchVisibility
import com.example.data.RevisionEntry
import com.example.data.SearchHit
import com.example.data.SectionNode
import com.example.data.SourceType
import com.example.data.UiState
import com.example.data.arabicFriendlyError
import com.example.util.buildSnippetWithContext
import com.example.util.countOccurrences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AppDestination {
    data object Home : AppDestination
    data object Sections : AppDestination
    data object Research : AppDestination
    data object Library : AppDestination
    data object Search : AppDestination
    data object AiAssistant : AppDestination
    data object Notes : AppDestination
    data object Notifications : AppDestination
    data object Profile : AppDestination
    data object AdminPanel : AppDestination
    data object SupervisorPanel : AppDestination
}

class AppViewModel(
    val uid: String,
    val repo: ManhajRepository,
    val adminRepo: AdminRepository,
    private val aiRepo: AiAssistantRepository = AiAssistantRepository(),
) : ViewModel() {

    val isBootstrapAdmin: Boolean = repo.isBootstrapAdminSession()

    private fun <T> Flow<T>.toSafeUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(arabicFriendlyError(firestoreError ?: error).ifBlank { fallbackMsg }))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val profileState: StateFlow<UiState<MemberProfile?>> =
        repo.observeMyProfile(uid).toSafeUiState("تعذّر تحميل بيانات العضوية.")

    val sectionsState: StateFlow<UiState<List<SectionNode>>> =
        repo.observeSections(includeAdminAll = isBootstrapAdmin, uid = uid)
            .toSafeUiState("تعذّر تحميل الأقسام والخانات.")

    val myPapersState: StateFlow<UiState<List<ResearchPaper>>> =
        repo.observeMyPapers(uid).toSafeUiState("تعذّر تحميل بحوثك.")

    val publishedPapersState: StateFlow<UiState<List<ResearchPaper>>> =
        repo.observePublishedPapers(includeAdminAll = isBootstrapAdmin, uid = uid)
            .toSafeUiState("تعذّر تحميل البحوث المنشورة.")

    val sharedPapersState: StateFlow<UiState<List<ResearchPaper>>> =
        repo.observeSharedPapers(uid).toSafeUiState("تعذّر تحميل البحوث المشاركة معك.")

    val publicLibraryState: StateFlow<UiState<List<LibrarySource>>> =
        repo.observePublicLibrary(includeAdminAll = isBootstrapAdmin, uid = uid)
            .toSafeUiState("تعذّر تحميل المكتبة العامة.")

    val privateLibraryState: StateFlow<UiState<List<LibrarySource>>> =
        repo.observePrivateLibrary(uid).toSafeUiState("تعذّر تحميل مكتبتك الخاصة.")

    val notesState: StateFlow<UiState<List<PersonalNote>>> =
        repo.observeMyNotes(uid).toSafeUiState("تعذّر تحميل الملاحظات والمفضلة.")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repo.observeMyNotifications(uid).toSafeUiState("تعذّر تحميل الإشعارات.")

    val membersState: StateFlow<UiState<List<MemberProfile>>> =
        adminRepo.observeMemberDirectory(includeAllForBootstrap = isBootstrapAdmin, uid = uid)
            .toSafeUiState("تعذّر تحميل قائمة الأعضاء.")

    val invitationsState: StateFlow<UiState<List<Invitation>>> =
        adminRepo.observeInvitations(includeAllForBootstrap = isBootstrapAdmin, uid = uid)
            .toSafeUiState("تعذّر تحميل رموز الدعوات.")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        adminRepo.observeAuditLogs(includeAllForBootstrap = isBootstrapAdmin, uid = uid)
            .toSafeUiState("تعذّر تحميل سجل النشاط.")

    val settingsState: StateFlow<UiState<PlatformSettings>> =
        adminRepo.observePlatformSettings(uid).toSafeUiState("تعذّر تحميل إعدادات المنصة.")

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Revisions dialog state
    private val _revisionsState = MutableStateFlow<UiState<List<RevisionEntry>>>(UiState.Success(emptyList()))
    val revisionsState: StateFlow<UiState<List<RevisionEntry>>> = _revisionsState.asStateFlow()
    private var revisionsJob: Job? = null

    // AI Assistant state
    private val _aiMessages = MutableStateFlow<List<AiCitationMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiCitationMessage>> = _aiMessages.asStateFlow()
    private val _aiStreamingText = MutableStateFlow<String?>(null)
    val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()
    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()
    private val _aiActive = MutableStateFlow(false)
    val aiActive: StateFlow<Boolean> = _aiActive.asStateFlow()

    init {
        viewModelScope.launch {
            repo.autoApproveProfileIfNeeded()
            if (isBootstrapAdmin) {
                repo.bootstrapAdminProfileIfNeeded()
            }
        }
    }

    private fun currentActorName(): String =
        (profileState.value as? UiState.Success)?.data?.displayName?.ifBlank { "عضو" } ?: "عضو"

    fun showMessage(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun runSearch(query: String): List<SearchHit> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val hits = mutableListOf<SearchHit>()

        val sections = (sectionsState.value as? UiState.Success)?.data.orEmpty().filter { !it.softDeleted }
        sections.forEach { sec ->
            val combined = "${sec.title}\n${sec.content}\n${sec.referencesText}"
            val c = countOccurrences(combined, trimmed)
            if (c > 0) {
                hits.add(
                    SearchHit(
                        targetType = NoteTargetType.SECTION,
                        targetId = sec.id,
                        title = sec.title,
                        subtitle = "قسم/خانة • ${sec.authorName}",
                        excerpt = buildSnippetWithContext(sec.content.ifBlank { sec.title }, trimmed),
                        occurrenceCount = c,
                    )
                )
            }
        }

        val allPapers = buildList {
            addAll((publishedPapersState.value as? UiState.Success)?.data.orEmpty())
            addAll((myPapersState.value as? UiState.Success)?.data.orEmpty())
            addAll((sharedPapersState.value as? UiState.Success)?.data.orEmpty())
        }.distinctBy { it.id }.filter { !it.softDeleted }
        allPapers.forEach { p ->
            val combined = "${p.title}\n${p.abstractText}\n${p.body}\n${p.referencesText}"
            val c = countOccurrences(combined, trimmed)
            if (c > 0) {
                hits.add(
                    SearchHit(
                        targetType = NoteTargetType.RESEARCH,
                        targetId = p.id,
                        title = p.title,
                        subtitle = "بحث • ${p.authorName} • ${p.statusEnum.arabicLabel}",
                        excerpt = buildSnippetWithContext(p.body.ifBlank { p.abstractText }, trimmed),
                        occurrenceCount = c,
                    )
                )
            }
        }

        val allSources = buildList {
            addAll((publicLibraryState.value as? UiState.Success)?.data.orEmpty())
            addAll((privateLibraryState.value as? UiState.Success)?.data.orEmpty())
        }.distinctBy { it.id }
        allSources.forEach { src ->
            val combined = "${src.title}\n${src.author}\n${src.category}\n${src.summary}\n${src.fullTextExcerpt}"
            val c = countOccurrences(combined, trimmed)
            if (c > 0) {
                hits.add(
                    SearchHit(
                        targetType = NoteTargetType.LIBRARY,
                        targetId = src.id,
                        title = src.title,
                        subtitle = "${src.typeEnum.arabicLabel} • ${src.author} • ${if (src.visibility == "PRIVATE") "خاص" else "عام"}",
                        excerpt = buildSnippetWithContext(src.fullTextExcerpt.ifBlank { src.summary }, trimmed),
                        occurrenceCount = c,
                    )
                )
            }
        }

        return hits.sortedByDescending { it.occurrenceCount }
    }

    // --- Onboarding & Profile ---
    fun submitMembershipRequest(
        displayName: String,
        username: String,
        specialty: String,
        bio: String,
        inviteCode: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.submitMembershipRequest(displayName, username, specialty, bio, inviteCode)
            _isBusy.value = false
            res.onSuccess { showMessage(it) }
                .onFailure { showMessage(it.message ?: arabicFriendlyError(it)) }
        }
    }

    fun redeemInviteCode(inviteCode: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.redeemInviteForPendingMember(inviteCode)
            _isBusy.value = false
            res.onSuccess { showMessage(it) }
                .onFailure { showMessage(it.message ?: arabicFriendlyError(it)) }
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        specialty: String,
        bio: String,
        privacy: ProfilePrivacy,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.updateOwnProfile(displayName, username, specialty, bio, privacy)
            _isBusy.value = false
            res.onSuccess { showMessage("تم حفظ الملف الشخصي بنجاح.") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    // --- Sections ---
    fun saveSectionNode(
        existingId: String?,
        parentId: String,
        title: String,
        content: String,
        referencesText: String,
        nodeType: NodeType,
        visibility: ContentVisibility,
        sortOrder: Long,
        attachmentLabels: List<String>,
        changeSummary: String = "",
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.saveSectionNode(
                existingId, parentId, title, content, referencesText, nodeType, visibility,
                sortOrder, attachmentLabels, currentActorName(), changeSummary
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage(if (existingId == null) "تم إنشاء العنصر بنجاح." else "تم حفظ التعديلات وتوثيق نسخة جديدة.")
                onDone()
            }.onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun softDeleteSection(node: SectionNode, deleted: Boolean) {
        viewModelScope.launch {
            val res = repo.setSectionSoftDeleted(node.id, deleted, currentActorName(), node.title)
            res.onSuccess { showMessage(if (deleted) "نُقل إلى سلة المحذوفات." else "تمت الاستعادة بنجاح.") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun permanentDeleteSection(node: SectionNode) {
        viewModelScope.launch {
            val res = repo.permanentlyDeleteSection(node.id, currentActorName(), node.title)
            res.onSuccess { showMessage("تم الحذف النهائي.") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun loadRevisions(collection: String, parentDocId: String) {
        revisionsJob?.cancel()
        _revisionsState.value = UiState.Loading
        revisionsJob = viewModelScope.launch {
            repo.observeRevisions(collection, parentDocId, uid)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    _revisionsState.value = UiState.Error(arabicFriendlyError(fe ?: error))
                }
                .collect { list ->
                    _revisionsState.value = UiState.Success(list)
                }
        }
    }

    // --- Research Papers ---
    fun saveResearchPaper(
        existingId: String?,
        title: String,
        abstractText: String,
        body: String,
        referencesText: String,
        template: ResearchTemplate,
        category: String,
        visibility: ResearchVisibility,
        sharedWithUids: List<String>,
        attachmentLabels: List<String>,
        submitForReview: Boolean,
        changeSummary: String = "",
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.saveResearchPaper(
                existingId, title, abstractText, body, referencesText, template, category,
                visibility, sharedWithUids, attachmentLabels, submitForReview, currentActorName(), changeSummary
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage(if (submitForReview) "تم إرسال البحث للمراجعة وطلب النشر." else "تم حفظ البحث وتحديث سجل النسخ.")
                onDone()
            }.onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun deleteResearchPaper(paper: ResearchPaper) {
        viewModelScope.launch {
            val res = repo.deleteResearchPaper(paper.id, currentActorName(), paper.title)
            res.onSuccess { showMessage("تم حذف البحث.") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun reviewResearchPaper(paper: ResearchPaper, decision: ResearchStatus, note: String) {
        viewModelScope.launch {
            val res = repo.reviewResearchPaper(paper, decision, note, currentActorName())
            res.onSuccess { showMessage("تم تسجيل قرار المراجعة: ${decision.arabicLabel}") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    // --- Library ---
    fun addLibrarySource(
        isPrivate: Boolean,
        title: String,
        author: String,
        sourceType: SourceType,
        category: String,
        volumeOrEdition: String,
        summary: String,
        fullTextExcerpt: String,
        publisher: String,
        year: String,
        attachmentLabel: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.addLibrarySource(
                isPrivate, title, author, sourceType, category, volumeOrEdition,
                summary, fullTextExcerpt, publisher, year, attachmentLabel, currentActorName()
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage(if (isPrivate) "أُضيف المصدر إلى مكتبتك الخاصة." else "أُضيف المصدر إلى المكتبة العلمية العامة.")
                onDone()
            }.onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun deleteLibrarySource(isPrivate: Boolean, source: LibrarySource) {
        viewModelScope.launch {
            val res = repo.deleteLibrarySource(isPrivate, source.id, currentActorName(), source.title)
            res.onSuccess { showMessage("تم حذف المصدر.") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    // --- Notes & Favorites ---
    fun saveNote(
        existingId: String?,
        targetType: NoteTargetType,
        targetId: String,
        targetTitle: String,
        noteText: String,
        favorite: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = repo.savePersonalNote(existingId, targetType, targetId, targetTitle, noteText, favorite)
            res.onSuccess {
                showMessage(if (favorite) "تمت الإضافة إلى المفضلة والملاحظات." else "تم حفظ الملاحظة الخاصة.")
                onDone()
            }.onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            val res = repo.deletePersonalNote(noteId)
            res.onSuccess { showMessage("تم حذف الملاحظة.") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    // --- Notifications ---
    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repo.markNotificationRead(notifId)
        }
    }

    // --- Admin Actions ---
    fun createInvitation(code: String, role: MemberRole, maxUses: Long, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.createInvitation(code, role, maxUses, note, currentActorName())
            _isBusy.value = false
            res.onSuccess {
                showMessage("تم إنشاء رمز الدعوة: $it")
                onDone()
            }.onFailure { showMessage(it.message ?: arabicFriendlyError(it)) }
        }
    }

    fun toggleInvitation(inv: Invitation) {
        viewModelScope.launch {
            val res = adminRepo.toggleInvitationActive(inv.code, !inv.active, currentActorName())
            res.onSuccess { showMessage(if (!inv.active) "تم تفعيل الدعوة." else "تم تعطيل الدعوة.") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun deleteInvitation(inv: Invitation) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.deleteInvitation(inv.code, currentActorName())
            _isBusy.value = false
            res.onSuccess { showMessage("تم حذف رمز الدعوة: ${inv.code}") }
                .onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun updateMemberPermissions(
        member: MemberProfile,
        role: MemberRole,
        status: MembershipStatus,
        quotaMb: Long,
        canCreateSections: Boolean,
        canEditNodes: Boolean,
        canDeleteNodes: Boolean,
        canReviewResearch: Boolean,
        canManageLibrary: Boolean,
        canUseAi: Boolean,
        canManageUsers: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.updateMemberAdminSettings(
                member, role, status, quotaMb, canCreateSections, canEditNodes,
                canDeleteNodes, canReviewResearch, canManageLibrary, canUseAi, canManageUsers,
                currentActorName()
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("تم تحديث صلاحيات ${member.displayName}.")
                onDone()
            }.onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    fun saveSettings(
        recycleBinDays: Long,
        defaultQuotaMb: Long,
        aiEnabled: Boolean,
        aiInstructions: String,
        inviteRequired: Boolean,
        recordBackupNow: Boolean = false,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val currentLabel = (settingsState.value as? UiState.Success)?.data?.lastBackupLabel.orEmpty()
            val res = adminRepo.savePlatformSettings(
                recycleBinDays, defaultQuotaMb, aiEnabled, aiInstructions,
                inviteRequired, recordBackupNow, currentLabel, currentActorName()
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage(if (recordBackupNow) "تم توثيق نسخة احتياطية مرجعية." else "تم حفظ إعدادات المنصة.")
            }.onFailure { showMessage(arabicFriendlyError(it)) }
        }
    }

    // --- Grounded Scientific AI Assistant ---
    fun askScientificAi(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _aiActive.value) return
        val settings = (settingsState.value as? UiState.Success)?.data
        if (settings != null && !settings.aiEnabled) {
            _aiError.value = "المساعد العلمي معطّل مؤقتاً من قِبل المدير العام."
            return
        }
        val profile = (profileState.value as? UiState.Success)?.data
        if (profile != null && !profile.canUseAi) {
            _aiError.value = "ليست لديك صلاحية استخدام المساعد العلمي حالياً."
            return
        }

        val userMsg = AiCitationMessage(id = UUID.randomUUID().toString(), isUser = true, text = trimmed)
        val historySnapshot = _aiMessages.value
        _aiMessages.value = historySnapshot + userMsg
        _aiError.value = null
        _aiStreamingText.value = ""
        _aiActive.value = true

        val relevantSources = aiRepo.selectRelevantSources(
            question = trimmed,
            sections = (sectionsState.value as? UiState.Success)?.data.orEmpty(),
            papers = buildList {
                addAll((publishedPapersState.value as? UiState.Success)?.data.orEmpty())
                addAll((myPapersState.value as? UiState.Success)?.data.orEmpty())
            }.distinctBy { it.id },
            publicSources = (publicLibraryState.value as? UiState.Success)?.data.orEmpty(),
            privateSources = (privateLibraryState.value as? UiState.Success)?.data.orEmpty(),
        )
        val citedLabels = relevantSources.map { "${it.label} (${it.typeLabel})" }

        viewModelScope.launch {
            try {
                var finalOutput = ""
                aiRepo.streamVerifiedAnswer(
                    question = trimmed,
                    sources = relevantSources,
                    history = historySnapshot,
                    extraInstructions = settings?.aiInstructions.orEmpty(),
                ).collect { accumulated ->
                    finalOutput = accumulated
                    _aiStreamingText.value = accumulated
                }
                if (finalOutput.isNotBlank()) {
                    _aiMessages.value = _aiMessages.value + AiCitationMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = finalOutput,
                        citedSources = citedLabels,
                    )
                } else {
                    _aiError.value = "لم يُرجع المساعد استجابة. يرجى المحاولة مرة أخرى."
                }
            } catch (e: TimeoutCancellationException) {
                _aiError.value = "انتهت مهلة الاستجابة من المساعد العلمي. يرجى المحاولة مجدداً."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiError.value = e.localizedMessage ?: "تعذّر الحصول على استجابة من المساعد العلمي."
            } finally {
                _aiStreamingText.value = null
                _aiActive.value = false
            }
        }
    }

    fun clearAiChat() {
        _aiMessages.value = emptyList()
        _aiError.value = null
        _aiStreamingText.value = null
    }
}
