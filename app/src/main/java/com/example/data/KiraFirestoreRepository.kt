package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppFolder
import com.example.model.BuiltInPresets
import com.example.model.CloudLayoutBackup
import com.example.model.GameProfile
import com.example.model.KiraVisualSkin
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.model.UserPreset
import com.google.firebase.Firebase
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

class KiraFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Vui lòng đăng nhập Google trước khi đồng bộ dữ liệu.")
        }
        return uid
    }

    private fun configDocRef(uid: String) =
        db.collection("users").document(uid).collection("launcherConfig").document("current")

    private fun presetsColRef(uid: String) =
        db.collection("users").document(uid).collection("presets")

    private fun notesColRef(uid: String) =
        db.collection("users").document(uid).collection("quickNotes")

    private fun foldersColRef(uid: String) =
        db.collection("users").document(uid).collection("folders")

    private fun layoutBackupsColRef(uid: String) =
        db.collection("users").document(uid).collection("layoutBackups")

    fun observeLauncherConfig(): Flow<LauncherConfig?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/launcherConfig/current"
        emitAll(
            configDocRef(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(LauncherConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultConfig(
        defaultDock: List<String>,
        defaultPinned: List<String>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/launcherConfig/current"
        return try {
            val uid = requireUserId()
            val ref = configDocRef(uid)
            docPath = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                return Result.success(Unit)
            }
            val starter = BuiltInPresets.all.first()
            val payload = mapOf(
                "userId" to uid,
                "activePresetId" to starter.id,
                "themeStyle" to starter.themeStyle.name,
                "darkMode" to starter.darkMode.name,
                "useDynamicColor" to starter.useDynamicColor,
                "gridColumns" to starter.gridColumns,
                "gridRows" to starter.gridRows,
                "iconShape" to starter.iconShape.name,
                "iconScale" to starter.iconScale,
                "showLabels" to starter.showLabels,
                "glassBlurAlpha" to starter.glassBlurAlpha,
                "wallpaperId" to starter.wallpaperId,
                "customWallpaperUri" to "",
                "dockPackages" to defaultDock.take(5),
                "pinnedHomePackages" to defaultPinned.take(40),
                "enabledWidgets" to starter.enabledWidgets.take(10),
                "mascotEnabled" to starter.mascotEnabled,
                "mascotMoodStyle" to starter.mascotMoodStyle.name,
                "mascotPosX" to 0.78,
                "mascotPosY" to 0.24,
                "swipeUpAction" to "OPEN_DRAWER",
                "swipeDownAction" to "OPEN_SPOTLIGHT",
                "doubleTapAction" to "OPEN_GAMESPACE",
                "vaultPinHash" to "",
                "vaultSalt" to "",
                "hiddenPackages" to emptyList<String>(),
                "gamePackages" to emptyList<String>(),
                "gameProfile" to GameProfile.BALANCED.name,
                "recentPackages" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateConfig(updates: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/launcherConfig/current"
        return try {
            val uid = requireUserId()
            val ref = configDocRef(uid)
            docPath = ref.path
            val safeUpdates = updates.toMutableMap().apply {
                remove("userId")
                remove("createdAt")
                remove("id")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserPresets(): Flow<List<UserPreset>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/presets"
        emitAll(
            presetsColRef(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserPreset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCustomPreset(
        name: String,
        tagline: String,
        config: LauncherConfig
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/presets"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(48)
            val cleanTagline = tagline.trim().take(100)
            require(cleanName.isNotEmpty()) { "Tên Preset không được để trống" }
            val docRef = presetsColRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "tagline" to cleanTagline,
                "themeStyle" to config.themeStyle,
                "darkMode" to config.darkMode,
                "useDynamicColor" to config.useDynamicColor,
                "gridColumns" to config.gridColumns.coerceIn(4, 5),
                "gridRows" to config.gridRows.coerceIn(4, 7),
                "iconShape" to config.iconShape,
                "iconScale" to config.iconScale.coerceIn(0.8, 1.3),
                "showLabels" to config.showLabels,
                "glassBlurAlpha" to config.glassBlurAlpha.coerceIn(0.1, 0.95),
                "wallpaperId" to config.wallpaperId.ifBlank { "sakura" }.take(500),
                "enabledWidgets" to config.enabledWidgets.take(10),
                "mascotEnabled" to config.mascotEnabled,
                "mascotMoodStyle" to config.mascotMoodStyle,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomPreset(presetId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/presets/$presetId"
        return try {
            val uid = requireUserId()
            require(presetId.isNotBlank()) { "Preset ID không hợp lệ" }
            val docRef = presetsColRef(uid).document(presetId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeQuickNotes(): Flow<List<QuickNote>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/quickNotes"
        emitAll(
            notesColRef(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(QuickNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addQuickNote(content: String, accentTag: NoteAccentTag): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quickNotes"
        return try {
            val uid = requireUserId()
            val clean = content.trim().take(160)
            require(clean.isNotEmpty()) { "Nội dung ghi chú không được trống" }
            val docRef = notesColRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "content" to clean,
                "completed" to false,
                "accentTag" to accentTag.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleQuickNote(noteId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quickNotes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = notesColRef(uid).document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuickNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quickNotes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = notesColRef(uid).document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Home App Folders ----
    fun observeFolders(): Flow<List<AppFolder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/folders"
        emitAll(
            foldersColRef(uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createFolder(
        name: String,
        accentTag: NoteAccentTag,
        packages: List<String>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/folders"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(32)
            require(cleanName.isNotEmpty()) { "Tên thư mục không được để trống" }
            val docRef = foldersColRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "accentTag" to accentTag.name,
                "packages" to packages.distinct().take(24),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFolder(
        folderId: String,
        name: String,
        accentTag: NoteAccentTag,
        packages: List<String>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/folders/$folderId"
        return try {
            val uid = requireUserId()
            require(folderId.isNotBlank())
            val cleanName = name.trim().take(32)
            require(cleanName.isNotEmpty()) { "Tên thư mục không được để trống" }
            val docRef = foldersColRef(uid).document(folderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "accentTag" to accentTag.name,
                    "packages" to packages.distinct().take(24),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/folders/$folderId"
        return try {
            val uid = requireUserId()
            require(folderId.isNotBlank())
            val docRef = foldersColRef(uid).document(folderId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Cloud Layout Backups (Kira 6.5 Ultimate) ----
    fun observeLayoutBackups(): Flow<List<CloudLayoutBackup>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/layoutBackups"
        emitAll(
            layoutBackupsColRef(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudLayoutBackup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveLayoutBackup(
        name: String,
        visualSkin: KiraVisualSkin,
        config: LauncherConfig,
        glassOpacity: Float,
        slotsJson: String,
        slotCount: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/layoutBackups"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(48)
            require(cleanName.isNotEmpty()) { "Tên bản sao lưu không được để trống" }
            val safeSlotsJson = slotsJson.take(24000)
            val docRef = layoutBackupsColRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "visualSkin" to visualSkin.name,
                "gridColumns" to config.gridColumns.coerceIn(4, 5),
                "iconShape" to config.iconShape,
                "iconScale" to config.iconScale.coerceIn(0.8, 1.3),
                "showLabels" to config.showLabels,
                "glassOpacity" to glassOpacity.toDouble().coerceIn(0.1, 0.95),
                "wallpaperId" to config.wallpaperId.ifBlank { "system" }.take(500),
                "dockPackages" to config.dockPackages.distinct().take(5),
                "slotsJson" to safeSlotsJson,
                "slotCount" to slotCount.coerceIn(0, 120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLayoutBackup(backupId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/layoutBackups/$backupId"
        return try {
            val uid = requireUserId()
            require(backupId.isNotBlank()) { "Backup ID không hợp lệ" }
            val docRef = layoutBackupsColRef(uid).document(backupId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
