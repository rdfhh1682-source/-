package com.example.data

import android.content.Context
import com.example.R
import com.example.util.sanitizeFirestoreId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ManhajRepository(val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول أولاً للوصول إلى البيانات السحابية.")

    fun currentUserEmail(): String = auth.currentUser?.email.orEmpty()

    fun isBootstrapAdminSession(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> safeSnapshotCatch(path: String, op: OperationType, uid: String): Flow<T>.() -> Flow<T> = {
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }
    }

    // --- Profile & Onboarding ---
    fun observeMyProfile(uid: String): Flow<MemberProfile?> = flow {
        require(uid.isNotBlank())
        val path = "member_profiles/$uid"
        emitAll(
            db.collection("member_profiles").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(MemberProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun autoApproveProfileIfNeeded(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("غير مسجّل الدخول"))
        val docRef = db.collection("member_profiles").document(user.uid)
        return try {
            val snap = docRef.get().await()
            val isBootstrap = isBootstrapAdminSession()
            val roleToAssign = if (isBootstrap) MemberRole.GENERAL_ADMIN else MemberRole.RESEARCHER
            if (!snap.exists() || snap.getString("status") != "APPROVED") {
                val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: (if (isBootstrap) "المدير العام" else "باحث علمي")
                val payload = mapOf(
                    "userId" to user.uid,
                    "username" to (user.email?.substringBefore("@") ?: "user"),
                    "displayName" to displayName.take(100),
                    "specialty" to "العلوم الشرعية والمنهجية",
                    "bio" to "عضو معتمد في منصة حُماة المنهج.",
                    "role" to roleToAssign.name,
                    "status" to MembershipStatus.APPROVED.name,
                    "privacy" to ProfilePrivacy.MEMBERS_ONLY.name,
                    "directoryVisible" to true,
                    "storageQuotaMb" to 5000L,
                    "storageUsedMb" to 0L,
                    "canCreateSections" to true,
                    "canEditNodes" to true,
                    "canDeleteNodes" to isBootstrap,
                    "canReviewResearch" to true,
                    "canManageLibrary" to true,
                    "canUseAi" to true,
                    "canManageUsers" to isBootstrap,
                    "createdAt" to if (snap.exists() && snap.get("createdAt") != null) snap.get("createdAt")!! else FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
                savePrivateUserInfo(user.uid, user.email.orEmpty())
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun bootstrapAdminProfileIfNeeded(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("غير مسجّل الدخول"))
        if (!isBootstrapAdminSession()) return Result.success(Unit)
        val docRef = db.collection("member_profiles").document(user.uid)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "المدير العام"
                val payload = mapOf(
                    "userId" to user.uid,
                    "username" to "general_admin",
                    "displayName" to displayName.take(100),
                    "specialty" to "الإدارة العامة والإشراف العلمي",
                    "bio" to "الحساب الرئيسي لإدارة منصة حُماة المنهج.",
                    "role" to MemberRole.GENERAL_ADMIN.name,
                    "status" to MembershipStatus.APPROVED.name,
                    "privacy" to ProfilePrivacy.MEMBERS_ONLY.name,
                    "directoryVisible" to true,
                    "storageQuotaMb" to 5000L,
                    "storageUsedMb" to 0L,
                    "canCreateSections" to true,
                    "canEditNodes" to true,
                    "canDeleteNodes" to true,
                    "canReviewResearch" to true,
                    "canManageLibrary" to true,
                    "canUseAi" to true,
                    "canManageUsers" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                savePrivateUserInfo(user.uid, user.email.orEmpty())

                // Bootstrap default active invitation codes for the admin
                val defaultCodes = listOf(
                    Triple("ADM-2026", MemberRole.ADMIN, "كود مدير إداري أساسي"),
                    Triple("SUP-2026", MemberRole.SUPERVISOR, "كود مشرف أساسي"),
                    Triple("MANHAJ-2026", MemberRole.RESEARCHER, "كود باحث أساسي"),
                )
                for ((code, role, note) in defaultCodes) {
                    val invRef = db.collection("invitations").document(code)
                    val invSnap = invRef.get().await()
                    if (!invSnap.exists()) {
                        invRef.set(
                            mapOf(
                                "code" to code,
                                "createdBy" to user.uid,
                                "targetRole" to role.name,
                                "active" to true,
                                "maxUses" to 50L,
                                "usedCount" to 0L,
                                "note" to note,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    }
                }

                writeAuditLog(
                    actorId = user.uid,
                    actorName = displayName,
                    actionType = "ADMIN_INIT",
                    targetType = "MEMBER",
                    targetId = user.uid,
                    summary = "تأسيس حساب المدير العام وإنشاء أكواد الدعوة الأساسية",
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun savePrivateUserInfo(uid: String, email: String) {
        if (email.isBlank()) return
        try {
            val ref = db.collection("users").document(uid).collection("private").document("info")
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(mapOf("email" to email.take(200), "updatedAt" to FieldValue.serverTimestamp())).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/private/info")
        }
    }

    suspend fun submitMembershipRequest(
        displayName: String,
        username: String,
        specialty: String,
        bio: String,
        inviteCodeInput: String,
    ): Result<String> {
        val path = "member_profiles"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(100)
            require(cleanName.isNotEmpty()) { "يرجى إدخال الاسم العلمي الكامل." }

            val sanitizedCode = sanitizeFirestoreId(inviteCodeInput)
            val docRef = db.collection("member_profiles").document(uid)
            val existing = docRef.get().await()

            if (sanitizedCode.isNotEmpty()) {
                val invRef = db.collection("invitations").document(sanitizedCode)
                val invSnap = invRef.get().await()
                if (!invSnap.exists()) {
                    return Result.failure(IllegalArgumentException("رمز الدعوة غير موجود. تحقق من الرمز الذي أرسله المدير."))
                }
                val inv = invSnap.toObject(Invitation::class.java)
                if (inv == null || !inv.active || inv.usedCount >= inv.maxUses) {
                    return Result.failure(IllegalArgumentException("رمز الدعوة غير مفعّل أو استُنفد عدد استخداماته."))
                }
                val targetRole = MemberRole.fromRaw(inv.targetRole)
                val isAdminTarget = targetRole == MemberRole.ADMIN
                val isSupervisorTarget = targetRole == MemberRole.SUPERVISOR
                val rolePerms = mapOf(
                    "role" to targetRole.name,
                    "status" to MembershipStatus.APPROVED.name,
                    "inviteCodeUsed" to sanitizedCode,
                    "canCreateSections" to (isAdminTarget || isSupervisorTarget),
                    "canEditNodes" to (isAdminTarget || isSupervisorTarget),
                    "canDeleteNodes" to isAdminTarget,
                    "canReviewResearch" to (isAdminTarget || isSupervisorTarget),
                    "canManageLibrary" to (isAdminTarget || isSupervisorTarget),
                    "canUseAi" to true,
                    "canManageUsers" to isAdminTarget,
                )

                val batch = db.batch()
                batch.update(
                    invRef,
                    mapOf(
                        "usedCount" to inv.usedCount + 1L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                if (!existing.exists()) {
                    batch.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "username" to username.trim().take(60),
                            "displayName" to cleanName,
                            "specialty" to specialty.trim().take(120),
                            "bio" to bio.trim().take(1000),
                            "privacy" to ProfilePrivacy.MEMBERS_ONLY.name,
                            "directoryVisible" to true,
                            "storageQuotaMb" to 500L,
                            "storageUsedMb" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ) + rolePerms
                    )
                } else {
                    batch.update(
                        docRef,
                        rolePerms + mapOf("updatedAt" to FieldValue.serverTimestamp())
                    )
                }
                batch.commit().await()
                savePrivateUserInfo(uid, currentUserEmail())
                writeAuditLog(
                    actorId = uid,
                    actorName = cleanName,
                    actionType = "INVITE_REDEEMED",
                    targetType = "MEMBER",
                    targetId = uid,
                    summary = "تفعيل عضوية $cleanName بدور (${targetRole.arabicLabel}) عبر الرمز $sanitizedCode",
                )
                return Result.success("تم تفعيل حسابك فوراً بدور «${targetRole.arabicLabel}» باستخدام كود الدعوة.")
            }

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "username" to username.trim().take(60),
                    "displayName" to cleanName,
                    "specialty" to specialty.trim().take(120),
                    "bio" to bio.trim().take(1000),
                    "role" to MemberRole.READER.name,
                    "status" to MembershipStatus.PENDING.name,
                    "privacy" to ProfilePrivacy.MEMBERS_ONLY.name,
                    "directoryVisible" to true,
                    "inviteCodeUsed" to "",
                    "storageQuotaMb" to 500L,
                    "storageUsedMb" to 0L,
                    "canCreateSections" to false,
                    "canEditNodes" to false,
                    "canDeleteNodes" to false,
                    "canReviewResearch" to false,
                    "canManageLibrary" to false,
                    "canUseAi" to true,
                    "canManageUsers" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "username" to username.trim().take(60),
                        "specialty" to specialty.trim().take(120),
                        "bio" to bio.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            savePrivateUserInfo(uid, currentUserEmail())
            Result.success("تم إرسال طلب التوثيق الإداري بنجاح، ويمكنك إدخال كود دعوة لاحقاً للتفعيل الفوري.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemInviteForPendingMember(inviteCodeInput: String): Result<String> {
        return try {
            val uid = requireUserId()
            val sanitizedCode = sanitizeFirestoreId(inviteCodeInput)
            require(sanitizedCode.length >= 4) { "يرجى إدخال رمز دعوة صحيح (4 أحرف/أرقام على الأقل)." }

            val invRef = db.collection("invitations").document(sanitizedCode)
            val invSnap = invRef.get().await()
            if (!invSnap.exists()) {
                return Result.failure(IllegalArgumentException("رمز الدعوة غير موجود. تأكد من الرمز الذي أرسله المدير."))
            }
            val inv = invSnap.toObject(Invitation::class.java)
            if (inv == null || !inv.active || inv.usedCount >= inv.maxUses) {
                return Result.failure(IllegalArgumentException("رمز الدعوة غير مفعّل أو استُنفد عدد استخداماته."))
            }
            val targetRole = MemberRole.fromRaw(inv.targetRole)
            val isAdminTarget = targetRole == MemberRole.ADMIN
            val isSupervisorTarget = targetRole == MemberRole.SUPERVISOR
            val docRef = db.collection("member_profiles").document(uid)

            val batch = db.batch()
            batch.update(
                invRef,
                mapOf(
                    "usedCount" to inv.usedCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                docRef,
                mapOf(
                    "role" to targetRole.name,
                    "status" to MembershipStatus.APPROVED.name,
                    "inviteCodeUsed" to sanitizedCode,
                    "canCreateSections" to (isAdminTarget || isSupervisorTarget),
                    "canEditNodes" to (isAdminTarget || isSupervisorTarget),
                    "canDeleteNodes" to isAdminTarget,
                    "canReviewResearch" to (isAdminTarget || isSupervisorTarget),
                    "canManageLibrary" to (isAdminTarget || isSupervisorTarget),
                    "canUseAi" to true,
                    "canManageUsers" to isAdminTarget,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success("تم تفعيل حسابك فوراً بدور «${targetRole.arabicLabel}».")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "member_profiles")
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(
        displayName: String,
        username: String,
        specialty: String,
        bio: String,
        privacy: ProfilePrivacy,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجّل الدخول"))
        val ref = db.collection("member_profiles").document(uid)
        return try {
            ref.update(
                mapOf(
                    "displayName" to displayName.trim().take(100).ifBlank { "عضو" },
                    "username" to username.trim().take(60),
                    "specialty" to specialty.trim().take(120),
                    "bio" to bio.trim().take(1000),
                    "privacy" to privacy.name,
                    "directoryVisible" to (privacy != ProfilePrivacy.PRIVATE),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- Sections & Unlimited Nested Nodes ---
    fun observeSections(includeAdminAll: Boolean, uid: String): Flow<List<SectionNode>> = flow {
        val query = if (includeAdminAll) {
            db.collection("sections")
        } else {
            db.collection("sections")
                .whereEqualTo("visibility", ContentVisibility.PUBLIC.name)
                .whereEqualTo("softDeleted", false)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SectionNode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<SectionNode> { it.sortOrder }.thenBy { it.title })
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "sections")
                    throw error
                }
        )
    }

    suspend fun saveSectionNode(
        existingId: String?,
        parentId: String,
        title: String,
        content: String,
        referencesText: String,
        nodeType: NodeType,
        visibility: ContentVisibility,
        sortOrder: Long,
        attachmentLabels: List<String>,
        actorName: String,
        changeSummary: String,
    ): Result<String> {
        val path = "sections"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(200)
            require(cleanTitle.isNotEmpty()) { "يرجى كتابة عنوان القسم أو الخانة." }

            if (existingId.isNullOrBlank()) {
                val docRef = db.collection("sections").document()
                docRef.set(
                    mapOf(
                        "parentId" to parentId.take(128),
                        "title" to cleanTitle,
                        "content" to content.take(80000),
                        "referencesText" to referencesText.take(20000),
                        "nodeType" to nodeType.name,
                        "visibility" to visibility.name,
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "authorId" to uid,
                        "authorName" to actorName.trim().take(100).ifBlank { "مشرف" },
                        "softDeleted" to false,
                        "attachmentLabels" to attachmentLabels.take(20),
                        "versionCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                addRevision("sections", docRef.id, uid, visibility.name, 1L, cleanTitle, content, referencesText, uid, actorName, "إنشاء جديد")
                writeAuditLog(uid, actorName, "SECTION_CREATE", "SECTION", docRef.id, "إنشاء ${nodeType.arabicLabel}: $cleanTitle")
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("sections").document(existingId)
                val snap = docRef.get().await()
                val old = snap.toObject(SectionNode::class.java) ?: throw IllegalStateException("العنصر غير موجود.")
                val nextVersion = (old.versionCount + 1L).coerceAtMost(10000L)
                docRef.update(
                    mapOf(
                        "parentId" to parentId.take(128),
                        "title" to cleanTitle,
                        "content" to content.take(80000),
                        "referencesText" to referencesText.take(20000),
                        "nodeType" to nodeType.name,
                        "visibility" to visibility.name,
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "attachmentLabels" to attachmentLabels.take(20),
                        "versionCount" to nextVersion,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                addRevision("sections", existingId, old.authorId, visibility.name, nextVersion, cleanTitle, content, referencesText, uid, actorName, changeSummary.ifBlank { "تحديث المحتوى" })
                writeAuditLog(uid, actorName, "SECTION_UPDATE", "SECTION", existingId, "تحديث: $cleanTitle (إصدار $nextVersion)")
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setSectionSoftDeleted(nodeId: String, deleted: Boolean, actorName: String, title: String): Result<Unit> {
        val docRef = db.collection("sections").document(nodeId)
        return try {
            val uid = requireUserId()
            docRef.update(
                mapOf(
                    "softDeleted" to deleted,
                    "deletedBy" to if (deleted) uid else "",
                    "visibility" to if (deleted) ContentVisibility.HIDDEN.name else ContentVisibility.PUBLIC.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            writeAuditLog(
                uid, actorName,
                if (deleted) "SECTION_TRASH" else "SECTION_RESTORE",
                "SECTION", nodeId,
                if (deleted) "نقل إلى سلة المحذوفات: $title" else "استعادة من سلة المحذوفات: $title"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun permanentlyDeleteSection(nodeId: String, actorName: String, title: String): Result<Unit> {
        val docRef = db.collection("sections").document(nodeId)
        return try {
            val uid = requireUserId()
            docRef.delete().await()
            writeAuditLog(uid, actorName, "SECTION_DELETE", "SECTION", nodeId, "حذف نهائي: $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeRevisions(collection: String, parentDocId: String, uid: String): Flow<List<RevisionEntry>> = flow {
        val path = "$collection/$parentDocId/revisions"
        emitAll(
            db.collection(collection).document(parentDocId).collection("revisions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RevisionEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.versionNumber }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addRevision(
        collection: String,
        parentDocId: String,
        authorId: String,
        visibility: String,
        versionNumber: Long,
        title: String,
        content: String,
        referencesText: String,
        editorId: String,
        editorName: String,
        summary: String,
    ) {
        try {
            val revRef = db.collection(collection).document(parentDocId).collection("revisions").document()
            revRef.set(
                mapOf(
                    "parentDocId" to parentDocId,
                    "authorId" to authorId,
                    "visibility" to visibility,
                    "versionNumber" to versionNumber,
                    "title" to title.take(200),
                    "content" to content.take(80000),
                    "referencesText" to referencesText.take(20000),
                    "editorId" to editorId,
                    "editorName" to editorName.take(100).ifBlank { "عضو" },
                    "summary" to summary.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$collection/$parentDocId/revisions")
        }
    }

    // --- Research Papers & Evidence Notebooks ---
    fun observeMyPapers(uid: String): Flow<List<ResearchPaper>> = flow {
        emitAll(
            db.collection("research_papers").whereEqualTo("authorId", uid).snapshots()
                .map { snap ->
                    snap.toObjects(ResearchPaper::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "research_papers")
                    throw error
                }
        )
    }

    fun observePublishedPapers(includeAdminAll: Boolean, uid: String): Flow<List<ResearchPaper>> = flow {
        val query = if (includeAdminAll) {
            db.collection("research_papers")
        } else {
            db.collection("research_papers")
                .whereEqualTo("status", ResearchStatus.PUBLISHED.name)
                .whereEqualTo("visibility", ResearchVisibility.PUBLIC.name)
                .whereEqualTo("softDeleted", false)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ResearchPaper::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "research_papers")
                    throw error
                }
        )
    }

    fun observeSharedPapers(uid: String): Flow<List<ResearchPaper>> = flow {
        emitAll(
            db.collection("research_papers").whereArrayContains("sharedWithUids", uid).snapshots()
                .map { snap ->
                    snap.toObjects(ResearchPaper::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "research_papers")
                    throw error
                }
        )
    }

    suspend fun saveResearchPaper(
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
        actorName: String,
        changeSummary: String,
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(220)
            require(cleanTitle.isNotEmpty()) { "يرجى إدخال عنوان البحث أو دفتر الاستدلال." }
            val nextStatus = if (submitForReview) ResearchStatus.PENDING_REVIEW.name else ResearchStatus.DRAFT.name
            val revVis = if (visibility == ResearchVisibility.PUBLIC && submitForReview) "PUBLIC" else visibility.name

            if (existingId.isNullOrBlank()) {
                val docRef = db.collection("research_papers").document()
                docRef.set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to actorName.trim().take(100).ifBlank { "باحث" },
                        "title" to cleanTitle,
                        "abstractText" to abstractText.take(4000),
                        "body" to body.take(80000),
                        "referencesText" to referencesText.take(20000),
                        "templateType" to template.name,
                        "category" to category.trim().take(80).ifBlank { "عام" },
                        "status" to nextStatus,
                        "visibility" to visibility.name,
                        "sharedWithUids" to sharedWithUids.distinct().take(50),
                        "attachmentLabels" to attachmentLabels.take(20),
                        "softDeleted" to false,
                        "versionCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                addRevision("research_papers", docRef.id, uid, revVis, 1L, cleanTitle, body, referencesText, uid, actorName, if (submitForReview) "تقديم طلب نشر" else "إنشاء مسودة")
                writeAuditLog(uid, actorName, "RESEARCH_CREATE", "RESEARCH", docRef.id, "إنشاء بحث: $cleanTitle")
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("research_papers").document(existingId)
                val snap = docRef.get().await()
                val old = snap.toObject(ResearchPaper::class.java) ?: throw IllegalStateException("البحث غير موجود.")
                val nextVersion = (old.versionCount + 1L).coerceAtMost(10000L)
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "abstractText" to abstractText.take(4000),
                        "body" to body.take(80000),
                        "referencesText" to referencesText.take(20000),
                        "templateType" to template.name,
                        "category" to category.trim().take(80).ifBlank { "عام" },
                        "status" to nextStatus,
                        "visibility" to visibility.name,
                        "sharedWithUids" to sharedWithUids.distinct().take(50),
                        "attachmentLabels" to attachmentLabels.take(20),
                        "versionCount" to nextVersion,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                addRevision("research_papers", existingId, old.authorId, revVis, nextVersion, cleanTitle, body, referencesText, uid, actorName, changeSummary.ifBlank { if (submitForReview) "إرسال للمراجعة والنشر" else "حفظ تعديل" })
                writeAuditLog(uid, actorName, if (submitForReview) "RESEARCH_SUBMIT" else "RESEARCH_UPDATE", "RESEARCH", existingId, if (submitForReview) "تقديم للنشر: $cleanTitle" else "تعديل بحث: $cleanTitle")
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "research_papers")
            Result.failure(e)
        }
    }

    suspend fun deleteResearchPaper(paperId: String, actorName: String, title: String): Result<Unit> {
        val docRef = db.collection("research_papers").document(paperId)
        return try {
            val uid = requireUserId()
            docRef.delete().await()
            writeAuditLog(uid, actorName, "RESEARCH_DELETE", "RESEARCH", paperId, "حذف بحث: $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewResearchPaper(
        paper: ResearchPaper,
        decision: ResearchStatus,
        note: String,
        reviewerName: String,
    ): Result<Unit> {
        val docRef = db.collection("research_papers").document(paper.id)
        return try {
            val uid = requireUserId()
            val newVis = if (decision == ResearchStatus.PUBLISHED) ResearchVisibility.PUBLIC.name else paper.visibility
            docRef.update(
                mapOf(
                    "status" to decision.name,
                    "reviewNote" to note.trim().take(1000),
                    "reviewedBy" to uid,
                    "visibility" to newVis,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            sendNotification(
                recipientUid = paper.authorId,
                title = "تحديث حالة بحثك: ${decision.arabicLabel}",
                body = "البحث «${paper.title}» — ${note.ifBlank { "تمت المراجعة بواسطة $reviewerName" }}",
                notifType = NotifType.RESEARCH_REVIEW,
                targetType = "RESEARCH",
                targetId = paper.id,
            )
            writeAuditLog(uid, reviewerName, "RESEARCH_REVIEW", "RESEARCH", paper.id, "قرار مراجعة (${decision.arabicLabel}): ${paper.title}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Dual Library (Public & Private) ---
    fun observePublicLibrary(includeAdminAll: Boolean, uid: String): Flow<List<LibrarySource>> = flow {
        val query = if (includeAdminAll) db.collection("library_sources")
        else db.collection("library_sources").whereEqualTo("visibility", "PUBLIC")
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(LibrarySource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "library_sources")
                    throw error
                }
        )
    }

    fun observePrivateLibrary(uid: String): Flow<List<LibrarySource>> = flow {
        emitAll(
            db.collection("users").document(uid).collection("library")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LibrarySource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "users/$uid/library")
                    throw error
                }
        )
    }

    suspend fun addLibrarySource(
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
        actorName: String,
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(220)
            val cleanAuthor = author.trim().take(140)
            require(cleanTitle.isNotEmpty() && cleanAuthor.isNotEmpty()) { "يرجى إدخال عنوان المصدر واسم المؤلف." }
            val ref = if (isPrivate) {
                db.collection("users").document(uid).collection("library").document()
            } else {
                db.collection("library_sources").document()
            }
            val payload = mapOf(
                "title" to cleanTitle,
                "author" to cleanAuthor,
                "sourceType" to sourceType.name,
                "category" to category.trim().take(80).ifBlank { "عام" },
                "volumeOrEdition" to volumeOrEdition.trim().take(100),
                "summary" to summary.trim().take(4000),
                "fullTextExcerpt" to fullTextExcerpt.trim().take(40000),
                "publisher" to publisher.trim().take(120),
                "year" to year.trim().take(20),
                "addedBy" to uid,
                "attachmentLabel" to attachmentLabel.trim().take(200),
                "visibility" to if (isPrivate) "PRIVATE" else "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            if (!isPrivate) {
                writeAuditLog(uid, actorName, "LIBRARY_ADD", "LIBRARY", ref.id, "إضافة مصدر للمكتبة العامة: $cleanTitle")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, if (isPrivate) "private_library" else "library_sources")
            Result.failure(e)
        }
    }

    suspend fun deleteLibrarySource(isPrivate: Boolean, sourceId: String, actorName: String, title: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = if (isPrivate) db.collection("users").document(uid).collection("library").document(sourceId)
            else db.collection("library_sources").document(sourceId)
            ref.delete().await()
            if (!isPrivate) writeAuditLog(uid, actorName, "LIBRARY_DELETE", "LIBRARY", sourceId, "حذف مصدر عام: $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "library/$sourceId")
            Result.failure(e)
        }
    }

    // --- Personal Notes, Bookmarks & Favorites ---
    fun observeMyNotes(uid: String): Flow<List<PersonalNote>> = flow {
        emitAll(
            db.collection("users").document(uid).collection("notes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PersonalNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "users/$uid/notes")
                    throw error
                }
        )
    }

    suspend fun savePersonalNote(
        existingId: String?,
        targetType: NoteTargetType,
        targetId: String,
        targetTitle: String,
        noteText: String,
        favorite: Boolean,
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanTitle = targetTitle.trim().take(220).ifBlank { "ملاحظة خاصة" }
            if (existingId.isNullOrBlank()) {
                val ref = db.collection("users").document(uid).collection("notes").document()
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "targetType" to targetType.name,
                        "targetId" to targetId.take(128),
                        "targetTitle" to cleanTitle,
                        "noteText" to noteText.take(10000),
                        "favorite" to favorite,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                db.collection("users").document(uid).collection("notes").document(existingId).update(
                    mapOf(
                        "targetTitle" to cleanTitle,
                        "noteText" to noteText.take(10000),
                        "favorite" to favorite,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "notes")
            Result.failure(e)
        }
    }

    suspend fun deletePersonalNote(noteId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notes/$noteId")
            Result.failure(e)
        }
    }

    // --- Notifications ---
    fun observeMyNotifications(uid: String): Flow<List<AppNotification>> = flow {
        emitAll(
            db.collection("notifications").whereEqualTo("recipientUid", uid).snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "notifications")
                    throw error
                }
        )
    }

    suspend fun sendNotification(
        recipientUid: String,
        title: String,
        body: String,
        notifType: NotifType,
        targetType: String = "",
        targetId: String = "",
    ): Result<Unit> {
        return try {
            val ref = db.collection("notifications").document()
            ref.set(
                mapOf(
                    "recipientUid" to recipientUid,
                    "title" to title.take(160),
                    "body" to body.take(1000),
                    "notifType" to notifType.name,
                    "readFlag" to false,
                    "targetType" to targetType.take(60),
                    "targetId" to targetId.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notifId).update(
                mapOf("readFlag" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun writeAuditLog(
        actorId: String,
        actorName: String,
        actionType: String,
        targetType: String,
        targetId: String,
        summary: String,
    ) {
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorId" to actorId,
                    "actorName" to actorName.take(100).ifBlank { "عضو" },
                    "actionType" to actionType.take(80),
                    "targetType" to targetType.take(80),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }
}
