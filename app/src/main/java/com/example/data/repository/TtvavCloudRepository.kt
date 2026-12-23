package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.GuestProjectEntity
import com.example.data.model.CreationProject
import com.example.data.model.DisplayCreation
import com.example.data.model.ProjectSource
import com.example.data.model.ProjectType
import com.example.data.model.UserProfile
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.localization.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TtvavCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProjects(userId: String): Flow<List<DisplayCreation>> = flow {
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreationProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { proj ->
                        DisplayCreation(
                            id = proj.id,
                            title = proj.title,
                            type = proj.typeEnum(),
                            language = proj.languageEnum(),
                            prompt = proj.prompt,
                            content = proj.content,
                            subtitle = proj.subtitle,
                            voiceStyle = proj.voiceStyle,
                            ageGroup = proj.ageGroup,
                            videoStyle = proj.videoStyle,
                            durationLabel = proj.durationLabel,
                            scenePrompts = proj.scenePrompts,
                            favorite = proj.favorite,
                            isGuestLocal = false,
                            sourceTag = proj.sourceEnum(),
                            createdMillis = (proj.createdAt?.toDate()?.time)
                                ?: (proj.updatedAt?.toDate()?.time)
                                ?: System.currentTimeMillis()
                        )
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        preferredLanguage: AppLanguage,
        termsAccepted: Boolean = true,
        overrideName: String? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val user = auth.currentUser ?: error("Not signed in")
            val uid = user.uid
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = (overrideName?.trim()?.takeIf { it.isNotEmpty() }
                ?: user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: user.email?.substringBefore("@")
                ?: "TTVAV Creator").take(80)
            val safeEmail = user.email.orEmpty().take(160)
            val safePhoto = user.photoUrl?.toString().orEmpty().take(600)

            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "preferredLanguage" to preferredLanguage.code,
                    "termsAccepted" to termsAccepted,
                    "guestMigratedCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "preferredLanguage" to preferredLanguage.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!overrideName.isNullOrBlank()) {
                    updates["displayName"] = overrideName.trim().take(80)
                }
                if (safeEmail.isNotEmpty()) updates["email"] = safeEmail
                if (safePhoto.isNotEmpty()) updates["photoUrl"] = safePhoto
                if (termsAccepted) updates["termsAccepted"] = true
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        preferredLanguage: AppLanguage
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val trimmed = displayName.trim().take(80)
            require(trimmed.isNotEmpty()) { "Display name cannot be blank" }
            path = "users/$uid"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "displayName" to trimmed,
                        "preferredLanguage" to preferredLanguage.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(language: AppLanguage): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "preferredLanguage" to language.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProject(
        title: String,
        type: ProjectType,
        language: AppLanguage,
        prompt: String,
        content: String,
        subtitle: String = "",
        voiceStyle: String = "",
        ageGroup: String = "",
        videoStyle: String = "",
        durationLabel: String = "",
        scenePrompts: List<String> = emptyList(),
        source: ProjectSource = ProjectSource.CLOUD,
        favorite: Boolean = false
    ): Result<String> {
        var path = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("projects").document()
            path = docRef.path

            val safeTitle = title.trim().take(160).ifEmpty { "TTVAV Creation" }
            val safePrompt = prompt.trim().take(2000).ifEmpty { safeTitle }
            val safeContent = content.trim().take(20000).ifEmpty { safePrompt }

            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "type" to type.name,
                "language" to language.code,
                "prompt" to safePrompt,
                "content" to safeContent,
                "subtitle" to subtitle.trim().take(500),
                "voiceStyle" to voiceStyle.trim().take(80),
                "ageGroup" to ageGroup.trim().take(40),
                "videoStyle" to videoStyle.trim().take(80),
                "durationLabel" to durationLabel.trim().take(32),
                "scenePrompts" to scenePrompts.take(12).map { it.take(400) },
                "favorite" to favorite,
                "source" to source.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(projectId: String, newFavorite: Boolean): Result<Unit> {
        var path = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            path = "users/$uid/projects/$projectId"
            db.collection("users").document(uid).collection("projects").document(projectId)
                .update(
                    mapOf(
                        "favorite" to newFavorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var path = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            path = "users/$uid/projects/$projectId"
            db.collection("users").document(uid).collection("projects").document(projectId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Migrates local Guest Mode projects into the signed-in user's private Firestore subcollection.
     */
    suspend fun migrateGuestProjects(guestProjects: List<GuestProjectEntity>): Result<Int> {
        if (guestProjects.isEmpty()) return Result.success(0)
        return try {
            val uid = requireUserId()
            var migrated = 0
            for (entity in guestProjects) {
                val res = saveProject(
                    title = entity.title,
                    type = ProjectType.fromRaw(entity.type),
                    language = AppLanguage.fromCode(entity.language),
                    prompt = entity.prompt,
                    content = entity.content,
                    subtitle = entity.subtitle,
                    voiceStyle = entity.voiceStyle,
                    ageGroup = entity.ageGroup,
                    videoStyle = entity.videoStyle,
                    durationLabel = entity.durationLabel,
                    scenePrompts = entity.toDisplayCreation().scenePrompts,
                    source = ProjectSource.MIGRATED_GUEST,
                    favorite = entity.favorite
                )
                if (res.isSuccess) migrated++
            }
            if (migrated > 0) {
                db.collection("users").document(uid)
                    .update(
                        mapOf(
                            "guestMigratedCount" to FieldValue.increment(migrated.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(migrated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/projects")
            Result.failure(e)
        }
    }

    /**
     * Deletes all user-owned Firestore documents and then removes the Firebase Auth account.
     */
    suspend fun deleteAccountAndData(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        return try {
            val projectsRef = db.collection("users").document(uid).collection("projects")
            val snapshots = projectsRef.get().await()
            for (doc in snapshots.documents) {
                doc.reference.delete().await()
            }
            db.collection("users").document(uid).delete().await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
