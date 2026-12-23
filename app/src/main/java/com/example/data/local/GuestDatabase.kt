package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.DisplayCreation
import com.example.data.model.ProjectSource
import com.example.data.model.ProjectType
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import java.util.UUID

private const val SCENE_SEPARATOR = "\n||SCENE||\n"

/**
 * Local-only SQLite table for unauthenticated Guest Mode drafts.
 * Automatically migrated to Firestore when the guest signs in with Google.
 */
@Entity(tableName = "guest_projects")
data class GuestProjectEntity(
    @PrimaryKey val localId: String = UUID.randomUUID().toString(),
    val title: String,
    val type: String,
    val language: String,
    val prompt: String,
    val content: String,
    val subtitle: String = "",
    val voiceStyle: String = "",
    val ageGroup: String = "",
    val videoStyle: String = "",
    val durationLabel: String = "",
    val packedScenes: String = "",
    val favorite: Boolean = false,
    val createdMillis: Long = System.currentTimeMillis()
) {
    fun toDisplayCreation(): DisplayCreation = DisplayCreation(
        id = localId,
        title = title,
        type = ProjectType.fromRaw(type),
        language = AppLanguage.fromCode(language),
        prompt = prompt,
        content = content,
        subtitle = subtitle,
        voiceStyle = voiceStyle,
        ageGroup = ageGroup,
        videoStyle = videoStyle,
        durationLabel = durationLabel,
        scenePrompts = packedScenes
            .split(SCENE_SEPARATOR)
            .map { it.trim() }
            .filter { it.isNotEmpty() },
        favorite = favorite,
        isGuestLocal = true,
        sourceTag = ProjectSource.MIGRATED_GUEST,
        createdMillis = createdMillis
    )

    companion object {
        fun fromCreation(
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
            scenePrompts: List<String> = emptyList()
        ): GuestProjectEntity = GuestProjectEntity(
            title = title.take(160).ifBlank { "Untitled" },
            type = type.name,
            language = language.code,
            prompt = prompt.take(2000).ifBlank { title.take(200) },
            content = content.take(20000),
            subtitle = subtitle.take(500),
            voiceStyle = voiceStyle.take(80),
            ageGroup = ageGroup.take(40),
            videoStyle = videoStyle.take(80),
            durationLabel = durationLabel.take(32),
            packedScenes = scenePrompts.take(12).joinToString(SCENE_SEPARATOR),
            favorite = false,
            createdMillis = System.currentTimeMillis()
        )
    }
}

@Dao
interface GuestProjectDao {
    @Query("SELECT * FROM guest_projects ORDER BY createdMillis DESC")
    fun observeAll(): Flow<List<GuestProjectEntity>>

    @Query("SELECT * FROM guest_projects ORDER BY createdMillis DESC")
    suspend fun getAllOnce(): List<GuestProjectEntity>

    @Query("SELECT COUNT(*) FROM guest_projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: GuestProjectEntity)

    @Query("UPDATE guest_projects SET favorite = :favorite WHERE localId = :localId")
    suspend fun setFavorite(localId: String, favorite: Boolean)

    @Query("DELETE FROM guest_projects WHERE localId = :localId")
    suspend fun deleteById(localId: String)

    @Query("DELETE FROM guest_projects")
    suspend fun deleteAll()
}

@Database(entities = [GuestProjectEntity::class], version = 1, exportSchema = false)
abstract class TtvavGuestDatabase : RoomDatabase() {
    abstract fun guestProjectDao(): GuestProjectDao

    companion object {
        @Volatile
        private var INSTANCE: TtvavGuestDatabase? = null

        fun getInstance(context: Context): TtvavGuestDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TtvavGuestDatabase::class.java,
                    "ttvav_guest.db"
                ).build().also { INSTANCE = it }
            }
    }
}
