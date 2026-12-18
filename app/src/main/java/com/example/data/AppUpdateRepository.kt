package com.example.data

import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

data class AppReleaseInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val apkSizeLabel: String,
    val isForceUpdate: Boolean
) {
    val hasValidDownloadUrl: Boolean
        get() = downloadUrl.startsWith("https://", ignoreCase = true)

    val isUpdateAvailable: Boolean
        get() = latestVersionCode > BuildConfig.VERSION_CODE && hasValidDownloadUrl
}

class AppUpdateRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    fun observeReleaseUpdate(): Flow<AppReleaseInfo?> = flow {
        if (auth.currentUser == null) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("app_config")
                .document("release")
                .snapshots()
                .map { snapshot ->
                    val parsed = parseSnapshot(snapshot)
                    if (parsed != null && parsed.isUpdateAvailable) parsed else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, "app_config/release")
                    }
                    emit(null)
                }
        )
    }

    suspend fun checkReleaseOnce(): Result<AppReleaseInfo?> {
        return try {
            if (auth.currentUser == null) return Result.success(null)
            val snapshot = db.collection("app_config").document("release").get().await()
            val parsed = parseSnapshot(snapshot)
            Result.success(if (parsed != null && parsed.isUpdateAvailable) parsed else null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "app_config/release")
            Result.failure(e)
        }
    }

    private fun parseSnapshot(snapshot: DocumentSnapshot): AppReleaseInfo? {
        if (!snapshot.exists()) return null
        val data = snapshot.data ?: return null
        val versionCode = (data["latestVersionCode"] as? Number)?.toInt() ?: return null
        val versionName = (data["latestVersionName"] as? String)?.trim().orEmpty()
            .ifEmpty { "1.$versionCode" }
        val url = (data["downloadUrl"] as? String)?.trim().orEmpty()
        if (!url.startsWith("https://", ignoreCase = true)) return null
        val title = (data["releaseTitle"] as? String)?.trim().orEmpty()
            .ifEmpty { "Dispool Update Ready" }
        val notes = (data["releaseNotes"] as? String)?.trim().orEmpty()
            .ifEmpty { "A newer version of Dispool is ready with improvements and fixes." }
        val apkSizeLabel = (data["apkSizeLabel"] as? String)?.trim().orEmpty()
            .ifEmpty { "Dispool-v$versionName.apk" }
        val force = data["isForceUpdate"] as? Boolean ?: false
        return AppReleaseInfo(
            latestVersionCode = versionCode,
            latestVersionName = versionName,
            releaseTitle = title,
            releaseNotes = notes,
            downloadUrl = url,
            apkSizeLabel = apkSizeLabel,
            isForceUpdate = force
        )
    }
}
