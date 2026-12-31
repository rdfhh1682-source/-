package com.example.data

import com.example.util.sanitizeFirestoreId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminRepository(private val base: ManhajRepository) {
    private val db get() = base.db
    private val auth get() = Firebase.auth

    fun observeMemberDirectory(includeAllForBootstrap: Boolean, uid: String): Flow<List<MemberProfile>> = flow {
        val query = if (includeAllForBootstrap) db.collection("member_profiles")
        else db.collection("member_profiles").whereEqualTo("directoryVisible", true)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(MemberProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "member_profiles")
                    throw error
                }
        )
    }

    fun observeInvitations(includeAllForBootstrap: Boolean, uid: String): Flow<List<Invitation>> = flow {
        val query = if (includeAllForBootstrap) db.collection("invitations")
        else db.collection("invitations").whereEqualTo("createdBy", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Invitation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "invitations")
                    throw error
                }
        )
    }

    fun observeAuditLogs(includeAllForBootstrap: Boolean, uid: String): Flow<List<AuditLog>> = flow {
        val query = if (includeAllForBootstrap) db.collection("audit_logs")
        else db.collection("audit_logs").whereEqualTo("actorId", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .take(120)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, "audit_logs")
                    throw error
                }
        )
    }

    fun observePlatformSettings(uid: String): Flow<PlatformSettings> = flow {
        emitAll(
            db.collection("platform_settings").document("global").snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: PlatformSettings()
                    else PlatformSettings()
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.GET, "platform_settings/global")
                    throw error
                }
        )
    }

    suspend fun createInvitation(
        rawCode: String,
        targetRole: MemberRole,
        maxUses: Long,
        note: String,
        actorName: String,
    ): Result<String> {
        return try {
            val uid = base.requireUserId()
            val code = sanitizeFirestoreId(rawCode)
            require(code.length >= 4) { "يجب أن يتكوّن رمز الدعوة من 4 أحرف/أرقام إنجليزية على الأقل." }
            val safeRole = if (targetRole == MemberRole.GENERAL_ADMIN) MemberRole.ADMIN else targetRole
            val ref = db.collection("invitations").document(code)
            ref.set(
                mapOf(
                    "code" to code,
                    "createdBy" to uid,
                    "targetRole" to safeRole.name,
                    "active" to true,
                    "maxUses" to maxUses.coerceIn(1L, 1000L),
                    "usedCount" to 0L,
                    "note" to note.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            base.writeAuditLog(uid, actorName, "INVITE_CREATE", "INVITATION", code, "إنشاء رمز دعوة: $code (${safeRole.arabicLabel})")
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "invitations")
            Result.failure(e)
        }
    }

    suspend fun toggleInvitationActive(code: String, active: Boolean, actorName: String): Result<Unit> {
        return try {
            val uid = base.requireUserId()
            db.collection("invitations").document(code).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            base.writeAuditLog(uid, actorName, "INVITE_TOGGLE", "INVITATION", code, if (active) "تفعيل رمز الدعوة $code" else "تعطيل رمز الدعوة $code")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "invitations/$code")
            Result.failure(e)
        }
    }

    suspend fun deleteInvitation(code: String, actorName: String): Result<Unit> {
        return try {
            val uid = base.requireUserId()
            db.collection("invitations").document(code).delete().await()
            base.writeAuditLog(uid, actorName, "INVITE_DELETE", "INVITATION", code, "حذف رمز الدعوة $code")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "invitations/$code")
            Result.failure(e)
        }
    }

    suspend fun updateMemberAdminSettings(
        member: MemberProfile,
        newRole: MemberRole,
        newStatus: MembershipStatus,
        quotaMb: Long,
        canCreateSections: Boolean,
        canEditNodes: Boolean,
        canDeleteNodes: Boolean,
        canReviewResearch: Boolean,
        canManageLibrary: Boolean,
        canUseAi: Boolean,
        canManageUsers: Boolean,
        actorName: String,
    ): Result<Unit> {
        val ref = db.collection("member_profiles").document(member.userId)
        return try {
            val uid = base.requireUserId()
            ref.update(
                mapOf(
                    "role" to newRole.name,
                    "status" to newStatus.name,
                    "storageQuotaMb" to quotaMb.coerceIn(50L, 100000L),
                    "canCreateSections" to canCreateSections,
                    "canEditNodes" to canEditNodes,
                    "canDeleteNodes" to canDeleteNodes,
                    "canReviewResearch" to canReviewResearch,
                    "canManageLibrary" to canManageLibrary,
                    "canUseAi" to canUseAi,
                    "canManageUsers" to canManageUsers,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            base.sendNotification(
                recipientUid = member.userId,
                title = "تحديث حالة وصلاحيات عضويتك",
                body = "الحالة: ${newStatus.arabicLabel} — الدور: ${newRole.arabicLabel}",
                notifType = NotifType.MEMBERSHIP,
                targetType = "PROFILE",
                targetId = member.userId,
            )
            base.writeAuditLog(uid, actorName, "MEMBER_UPDATE", "MEMBER", member.userId, "تحديث عضوية ${member.displayName}: ${newStatus.arabicLabel} / ${newRole.arabicLabel}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun savePlatformSettings(
        recycleBinDays: Long,
        defaultQuotaMb: Long,
        aiEnabled: Boolean,
        aiInstructions: String,
        inviteRequired: Boolean,
        recordBackupNow: Boolean,
        currentBackupLabel: String,
        actorName: String,
    ): Result<Unit> {
        val ref = db.collection("platform_settings").document("global")
        return try {
            val uid = base.requireUserId()
            val backupLabel = if (recordBackupNow) {
                val stamp = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date())
                "لقطة تحقق سحابية: $stamp"
            } else currentBackupLabel.ifBlank { "لا توجد نسخة مسجّلة بعد" }

            ref.set(
                mapOf(
                    "recycleBinDays" to recycleBinDays.coerceIn(1L, 365L),
                    "defaultQuotaMb" to defaultQuotaMb.coerceIn(50L, 50000L),
                    "aiEnabled" to aiEnabled,
                    "aiInstructions" to aiInstructions.trim().take(2000),
                    "inviteRequired" to inviteRequired,
                    "lastBackupLabel" to backupLabel.take(120),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            base.writeAuditLog(
                uid, actorName,
                if (recordBackupNow) "BACKUP_SNAPSHOT" else "SETTINGS_UPDATE",
                "SETTINGS", "global",
                if (recordBackupNow) "تسجيل نسخة احتياطية مرجعية ($backupLabel)" else "تحديث إعدادات المنصة العامة"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }
}
