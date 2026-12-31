package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MemberRole(val arabicLabel: String) {
    GENERAL_ADMIN("مدير عام"),
    ADMIN("مدير إداري"),
    SUPERVISOR("مشرف"),
    DEBATER("مناظر"),
    RESEARCHER("باحث"),
    READER("عضو قارئ");

    companion object {
        fun fromRaw(raw: String?): MemberRole =
            entries.firstOrNull { it.name == raw } ?: READER
    }
}

enum class MembershipStatus(val arabicLabel: String) {
    PENDING("قيد المراجعة"),
    APPROVED("موثّق"),
    SUSPENDED("موقوف");

    companion object {
        fun fromRaw(raw: String?): MembershipStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ProfilePrivacy(val arabicLabel: String) {
    PUBLIC("عام"),
    MEMBERS_ONLY("للأعضاء فقط"),
    PRIVATE("خاص");

    companion object {
        fun fromRaw(raw: String?): ProfilePrivacy =
            entries.firstOrNull { it.name == raw } ?: MEMBERS_ONLY
    }
}

enum class NodeType(val arabicLabel: String) {
    SECTION("قسم رئيسي/فرعي"),
    NODE("خانة علمية");

    companion object {
        fun fromRaw(raw: String?): NodeType =
            entries.firstOrNull { it.name == raw } ?: NODE
    }
}

enum class ContentVisibility(val arabicLabel: String) {
    PUBLIC("ظاهر لجميع الأعضاء"),
    RESTRICTED("مقيّد للمشرفين"),
    HIDDEN("مخفي مؤقتاً");

    companion object {
        fun fromRaw(raw: String?): ContentVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class ResearchTemplate(
    val arabicLabel: String,
    val description: String,
    val starterBody: String,
) {
    ACADEMIC_PAPER(
        "بحث أكاديمي محكّم",
        "هيكل متكامل بمقدمة ومنهج ومباحث وخاتمة وتوصيات",
        "المقدمة:\n\nإشكالية البحث:\n\nالمنهج المتبع:\n\nالمبحث الأول:\n\nالمبحث الثاني:\n\nالخاتمة والنتائج:\n"
    ),
    EVIDENCE_NOTEBOOK(
        "دفتر استدلال",
        "تنظيم الدعوى والأدلة والاعتراضات والردود عليها",
        "المسألة محل البحث:\n\nتحرير محل النزاع:\n\nالأدلة المعتمدة:\n1. \n\nالاعتراضات المحتملة:\n1. \n\nالجواب والتحقيق:\n"
    ),
    BOOK_SUMMARY(
        "تلخيص كتاب أو رسالة",
        "بطاقة الكتاب والمحاور الرئيسية والفوائد المستنبطة",
        "بيانات الكتاب الأساسية:\n\nالفكرة المركزية:\n\nأبرز المحاور:\n- \n\nالاقتباسات المهمة:\n\nالملاحظات النقدية:\n"
    ),
    CRITICAL_STUDY(
        "دراسة نقدية منهجية",
        "عرض القول ومناقشته وفق القواعد العلمية الرصينة",
        "توصيف النص أو الدعوى:\n\nالمعايير المنهجية للتقويم:\n\nأوجه الصواب:\n\nمواطن الإشكال والمناقشة:\n\nالخلاصة المنهجية:\n"
    ),
    EMPTY(
        "صفحة بيضاء حرة",
        "البدء بمساحة تحرير حرة بالكامل",
        ""
    );

    companion object {
        fun fromRaw(raw: String?): ResearchTemplate =
            entries.firstOrNull { it.name == raw } ?: ACADEMIC_PAPER
    }
}

enum class ResearchStatus(val arabicLabel: String) {
    DRAFT("مسودة"),
    PENDING_REVIEW("قيد المراجعة للنشر"),
    PUBLISHED("منشور"),
    NEEDS_REVISION("يحتاج تعديل"),
    REJECTED("مرفوض");

    companion object {
        fun fromRaw(raw: String?): ResearchStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class ResearchVisibility(val arabicLabel: String) {
    PUBLIC("عام للأعضاء"),
    SHARED("مشارك مع أفراد محددين"),
    PRIVATE("خاص");

    companion object {
        fun fromRaw(raw: String?): ResearchVisibility =
            entries.firstOrNull { it.name == raw } ?: PRIVATE
    }
}

enum class SourceType(val arabicLabel: String) {
    BOOK("كتاب"),
    RESEARCH("بحث"),
    NARRATION("رواية / أثر"),
    ARTICLE("مقال علمي"),
    DOCUMENT("وثيقة / ملف");

    companion object {
        fun fromRaw(raw: String?): SourceType =
            entries.firstOrNull { it.name == raw } ?: BOOK
    }
}

enum class NoteTargetType(val arabicLabel: String) {
    SECTION("قسم/خانة"),
    RESEARCH("بحث"),
    LIBRARY("مصدر مكتبي"),
    GENERAL("ملاحظة عامة");

    companion object {
        fun fromRaw(raw: String?): NoteTargetType =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class NotifType(val arabicLabel: String) {
    RESEARCH_REVIEW("مراجعة بحث"),
    INVITE("دعوة"),
    SECTION_UPDATE("تحديث قسم"),
    SYSTEM("إشعار نظام"),
    MEMBERSHIP("حالة العضوية");

    companion object {
        fun fromRaw(raw: String?): NotifType =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class MemberProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val specialty: String = "",
    val bio: String = "",
    val role: String = MemberRole.READER.name,
    val status: String = MembershipStatus.PENDING.name,
    val privacy: String = ProfilePrivacy.MEMBERS_ONLY.name,
    val directoryVisible: Boolean = true,
    val inviteCodeUsed: String = "",
    val storageQuotaMb: Long = 500L,
    val storageUsedMb: Long = 0L,
    val canCreateSections: Boolean = false,
    val canEditNodes: Boolean = false,
    val canDeleteNodes: Boolean = false,
    val canReviewResearch: Boolean = false,
    val canManageLibrary: Boolean = false,
    val canUseAi: Boolean = true,
    val canManageUsers: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: MemberRole get() = MemberRole.fromRaw(role)
    val statusEnum: MembershipStatus get() = MembershipStatus.fromRaw(status)
    val privacyEnum: ProfilePrivacy get() = ProfilePrivacy.fromRaw(privacy)

    val isGeneralAdmin: Boolean get() = roleEnum == MemberRole.GENERAL_ADMIN
    val isAdmin: Boolean get() = roleEnum == MemberRole.GENERAL_ADMIN || roleEnum == MemberRole.ADMIN
    val isSupervisorOrAbove: Boolean get() = isAdmin || roleEnum == MemberRole.SUPERVISOR
    val canCreateOrEditSections: Boolean
        get() = statusEnum == MembershipStatus.APPROVED && (isSupervisorOrAbove || canCreateSections || canEditNodes)
    val canSoftDeleteSections: Boolean
        get() = statusEnum == MembershipStatus.APPROVED && (isAdmin || canDeleteNodes)
    val canReview: Boolean
        get() = statusEnum == MembershipStatus.APPROVED && (isSupervisorOrAbove || canReviewResearch)
    val canEditPublicLibrary: Boolean
        get() = statusEnum == MembershipStatus.APPROVED && (isSupervisorOrAbove || canManageLibrary)
}

@Keep
@IgnoreExtraProperties
data class Invitation(
    @DocumentId val id: String = "",
    val code: String = "",
    val createdBy: String = "",
    val targetRole: String = MemberRole.READER.name,
    val active: Boolean = true,
    val maxUses: Long = 1L,
    val usedCount: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SectionNode(
    @DocumentId val id: String = "",
    val parentId: String = "",
    val title: String = "",
    val content: String = "",
    val referencesText: String = "",
    val nodeType: String = NodeType.NODE.name,
    val visibility: String = ContentVisibility.PUBLIC.name,
    val sortOrder: Long = 0L,
    val authorId: String = "",
    val authorName: String = "",
    val softDeleted: Boolean = false,
    val deletedBy: String = "",
    val attachmentLabels: List<String> = emptyList(),
    val versionCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val typeEnum: NodeType get() = NodeType.fromRaw(nodeType)
    val visibilityEnum: ContentVisibility get() = ContentVisibility.fromRaw(visibility)
}

@Keep
@IgnoreExtraProperties
data class RevisionEntry(
    @DocumentId val id: String = "",
    val parentDocId: String = "",
    val authorId: String = "",
    val visibility: String = ContentVisibility.PUBLIC.name,
    val versionNumber: Long = 1L,
    val title: String = "",
    val content: String = "",
    val referencesText: String = "",
    val editorId: String = "",
    val editorName: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ResearchPaper(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val abstractText: String = "",
    val body: String = "",
    val referencesText: String = "",
    val templateType: String = ResearchTemplate.ACADEMIC_PAPER.name,
    val category: String = "أصول ومنهجية",
    val status: String = ResearchStatus.DRAFT.name,
    val reviewNote: String = "",
    val reviewedBy: String = "",
    val visibility: String = ResearchVisibility.PRIVATE.name,
    val sharedWithUids: List<String> = emptyList(),
    val attachmentLabels: List<String> = emptyList(),
    val softDeleted: Boolean = false,
    val versionCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val templateEnum: ResearchTemplate get() = ResearchTemplate.fromRaw(templateType)
    val statusEnum: ResearchStatus get() = ResearchStatus.fromRaw(status)
    val visibilityEnum: ResearchVisibility get() = ResearchVisibility.fromRaw(visibility)
}

@Keep
@IgnoreExtraProperties
data class LibrarySource(
    @DocumentId val id: String = "",
    val title: String = "",
    val author: String = "",
    val sourceType: String = SourceType.BOOK.name,
    val category: String = "عام",
    val volumeOrEdition: String = "",
    val summary: String = "",
    val fullTextExcerpt: String = "",
    val publisher: String = "",
    val year: String = "",
    val addedBy: String = "",
    val attachmentLabel: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val typeEnum: SourceType get() = SourceType.fromRaw(sourceType)
}

@Keep
@IgnoreExtraProperties
data class PersonalNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = NoteTargetType.GENERAL.name,
    val targetId: String = "",
    val targetTitle: String = "",
    val noteText: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val targetTypeEnum: NoteTargetType get() = NoteTargetType.fromRaw(targetType)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val title: String = "",
    val body: String = "",
    val notifType: String = NotifType.SYSTEM.name,
    val readFlag: Boolean = false,
    val targetType: String = "",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val notifTypeEnum: NotifType get() = NotifType.fromRaw(notifType)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actionType: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    val recycleBinDays: Long = 30L,
    val defaultQuotaMb: Long = 500L,
    val aiEnabled: Boolean = true,
    val aiInstructions: String = "",
    val inviteRequired: Boolean = true,
    val lastBackupLabel: String = "لا توجد نسخة احتياطية مسجّلة بعد",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class SearchHit(
    val targetType: NoteTargetType,
    val targetId: String,
    val title: String,
    val subtitle: String,
    val excerpt: String,
    val occurrenceCount: Int,
)

data class AiCitationMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val citedSources: List<String> = emptyList(),
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
