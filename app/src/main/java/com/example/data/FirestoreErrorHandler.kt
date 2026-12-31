package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun arabicFriendlyError(exception: Throwable): String {
    val msg = exception.message.orEmpty().lowercase()
    return when {
        "permission_denied" in msg || "permission" in msg ->
            "لا تملك الصلاحية الكافية لتنفيذ هذه العملية."
        "quota" in msg ->
            "تم بلوغ حد الاستخدام اليومي لقاعدة البيانات السحابية. يرجى المحاولة لاحقاً."
        "unavailable" in msg || "offline" in msg || "network" in msg ->
            "تعذّر الاتصال بالسحابة حالياً. تحقق من اتصال الإنترنت وأعد المحاولة."
        "not_found" in msg ->
            "العنصر المطلوب غير موجود أو تم حذفه."
        else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "حدث خطأ غير متوقع أثناء الاتصال بقاعدة البيانات."
    }
}
