package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WriterDao {

    // --- User Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): User?

    @Update
    suspend fun updateUser(user: User)

    // --- Project Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project): Long

    @Update
    suspend fun updateProject(project: Project)

    @Delete
    suspend fun deleteProject(project: Project)

    @Query("SELECT * FROM projects WHERE userId = :userId ORDER BY createdTime DESC")
    fun getProjectsByUserId(userId: Long): Flow<List<Project>>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: Long): Project?

    // --- Volume Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVolume(volume: Volume): Long

    @Update
    suspend fun updateVolume(volume: Volume)

    @Delete
    suspend fun deleteVolume(volume: Volume)

    @Query("SELECT * FROM volumes WHERE projectId = :projectId ORDER BY orderIndex ASC")
    fun getVolumesForProject(projectId: Long): Flow<List<Volume>>

    @Query("SELECT * FROM volumes WHERE projectId = :projectId ORDER BY orderIndex ASC")
    suspend fun getVolumesForProjectDirect(projectId: Long): List<Volume>

    // --- Chapter Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: Chapter): Long

    @Update
    suspend fun updateChapter(chapter: Chapter)

    @Delete
    suspend fun deleteChapter(chapter: Chapter)

    @Query("SELECT * FROM chapters WHERE volumeId = :volumeId ORDER BY orderIndex ASC")
    fun getChaptersForVolume(volumeId: Long): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters WHERE projectId = :projectId ORDER BY orderIndex ASC")
    fun getChaptersForProjectFlow(projectId: Long): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters WHERE projectId = :projectId ORDER BY orderIndex ASC")
    suspend fun getChaptersForProjectDirect(projectId: Long): List<Chapter>

    @Query("SELECT * FROM chapters WHERE id = :chapterId LIMIT 1")
    suspend fun getChapterById(chapterId: Long): Chapter?

    // --- CharacterProfile Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: CharacterProfile): Long

    @Update
    suspend fun updateCharacter(character: CharacterProfile)

    @Delete
    suspend fun deleteCharacter(character: CharacterProfile)

    @Query("SELECT * FROM character_profiles WHERE projectId = :projectId")
    fun getCharactersForProject(projectId: Long): Flow<List<CharacterProfile>>

    @Query("SELECT * FROM character_profiles WHERE projectId = :projectId")
    suspend fun getCharactersForProjectDirect(projectId: Long): List<CharacterProfile>

    // --- WorldviewNode Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNode(node: WorldviewNode)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNodesBatch(nodes: List<WorldviewNode>)

    @Update
    suspend fun updateNode(node: WorldviewNode)

    @Delete
    suspend fun deleteNode(node: WorldviewNode)

    @Query("DELETE FROM worldview_nodes WHERE id = :nodeId")
    suspend fun deleteNodeById(nodeId: String)

    @Query("SELECT * FROM worldview_nodes WHERE projectId = :projectId AND mapType = :mapType ORDER BY timestamp ASC")
    fun getNodesForProjectAndMap(projectId: Long, mapType: String): Flow<List<WorldviewNode>>

    @Query("SELECT * FROM worldview_nodes WHERE projectId = :projectId")
    suspend fun getNodesForProjectDirect(projectId: Long): List<WorldviewNode>

    @Query("DELETE FROM worldview_nodes WHERE projectId = :projectId")
    suspend fun deleteNodesForProject(projectId: Long)

    // --- AIConfig Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAIConfig(config: AIConfig): Long

    @Update
    suspend fun updateAIConfig(config: AIConfig)

    @Delete
    suspend fun deleteAIConfig(config: AIConfig)

    @Query("SELECT * FROM ai_configs")
    fun getAllAIConfigsFlow(): Flow<List<AIConfig>>

    @Query("SELECT * FROM ai_configs WHERE isEnabled = 1 LIMIT 1")
    suspend fun getEnabledAIConfigDirect(): AIConfig?

    @Query("SELECT * FROM ai_configs WHERE isEnabled = 1 LIMIT 1")
    fun getEnabledAIConfigFlow(): Flow<AIConfig?>

    @Query("UPDATE ai_configs SET isEnabled = 0 WHERE id != :enabledId")
    suspend fun disableAllAIConfigsExcept(enabledId: Long)

    @Query("UPDATE ai_configs SET isEnabled = 1 WHERE id = :configId")
    suspend fun enableAIConfigOnly(configId: Long)

    // --- SyncRecord Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncRecord(record: SyncRecord): Long

    @Query("SELECT * FROM sync_records WHERE userId = :userId ORDER BY syncTime DESC")
    fun getSyncHistory(userId: Long): Flow<List<SyncRecord>>

    // --- PunchInRecord Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPunchInRecord(record: PunchInRecord): Long

    @Update
    suspend fun updatePunchInRecord(record: PunchInRecord)

    @Query("SELECT * FROM punch_in_records WHERE userId = :userId AND dateStr = :dateStr LIMIT 1")
    suspend fun getPunchInByDate(userId: Long, dateStr: String): PunchInRecord?

    @Query("SELECT * FROM punch_in_records WHERE userId = :userId ORDER BY dateStr ASC")
    fun getAllPunchIns(userId: Long): Flow<List<PunchInRecord>>
}
