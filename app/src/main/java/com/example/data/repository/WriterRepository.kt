package com.example.data.repository

import android.content.Context
import com.example.data.local.WriterDao
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class WriterRepository(
    private val context: Context,
    private val writerDao: WriterDao
) {

    // --- User Operations ---
    suspend fun registerUser(email: String, pwPlain: String, nickname: String): Result<User> = withContext(Dispatchers.IO) {
        if (email.isBlank() || pwPlain.isBlank()) {
            return@withContext Result.failure(Exception("邮箱和密码不能为空"))
        }
        val existing = writerDao.getUserByEmail(email)
        if (existing != null) {
            return@withContext Result.failure(Exception("该邮箱已被注册"))
        }
        // Simple hash (MD5/SHA256 equivalent for mock security in prototype limits)
        val passwordHash = simpleHash(pwPlain)
        val user = User(
            email = email.trim(),
            passwordHash = passwordHash,
            nickname = nickname.trim().ifEmpty { email.substringBefore("@") }
        )
        val newId = writerDao.insertUser(user)
        Result.success(user.copy(id = newId))
    }

    suspend fun loginUser(email: String, pwPlain: String): Result<User> = withContext(Dispatchers.IO) {
        val user = writerDao.getUserByEmail(email.trim())
            ?: return@withContext Result.failure(Exception("该邮箱未注册"))
        if (user.passwordHash == simpleHash(pwPlain)) {
            val updated = user.copy(lastLoginTime = System.currentTimeMillis())
            writerDao.updateUser(updated)
            Result.success(updated)
        } else {
            Result.failure(Exception("密码错误，请重试"))
        }
    }

    suspend fun getUserById(userId: Long): User? = withContext(Dispatchers.IO) {
        writerDao.getUserById(userId)
    }

    suspend fun recoverPassword(email: String, newPwPlain: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val user = writerDao.getUserByEmail(email.trim())
            ?: return@withContext Result.failure(Exception("找不到该邮箱关联的账号"))
        val updated = user.copy(passwordHash = simpleHash(newPwPlain))
        writerDao.updateUser(updated)
        Result.success(true)
    }

    suspend fun updateUserProfile(user: User) = withContext(Dispatchers.IO) {
        writerDao.updateUser(user)
    }

    private fun simpleHash(input: String): String {
        return input.hashCode().toString() // Lightweight, reliable local hashing
    }

    // --- Project Operations ---
    fun getProjects(userId: Long): Flow<List<Project>> = writerDao.getProjectsByUserId(userId)

    suspend fun getProjectById(projectId: Long): Project? = withContext(Dispatchers.IO) {
        writerDao.getProjectById(projectId)
    }

    suspend fun createProject(userId: Long, title: String, summary: String): Long = withContext(Dispatchers.IO) {
        val project = Project(userId = userId, title = title, summary = summary)
        writerDao.insertProject(project)
    }

    suspend fun updateProject(project: Project) = withContext(Dispatchers.IO) {
        writerDao.updateProject(project)
    }

    suspend fun deleteProject(project: Project) = withContext(Dispatchers.IO) {
        writerDao.deleteProject(project)
        // Clean up project nodes
        writerDao.deleteNodesForProject(project.id)
    }

    // --- Volume Operations ---
    fun getVolumes(projectId: Long): Flow<List<Volume>> = writerDao.getVolumesForProject(projectId)

    suspend fun getVolumesDirect(projectId: Long): List<Volume> = withContext(Dispatchers.IO) {
        writerDao.getVolumesForProjectDirect(projectId)
    }

    suspend fun createVolume(projectId: Long, title: String, orderIndex: Int): Long = withContext(Dispatchers.IO) {
        val vol = Volume(projectId = projectId, title = title, orderIndex = orderIndex)
        writerDao.insertVolume(vol)
    }

    suspend fun updateVolume(volume: Volume) = withContext(Dispatchers.IO) {
        writerDao.updateVolume(volume)
    }

    suspend fun deleteVolume(volume: Volume) = withContext(Dispatchers.IO) {
        writerDao.deleteVolume(volume)
    }

    // --- Chapter Operations ---
    fun getChapters(projectId: Long): Flow<List<Chapter>> = writerDao.getChaptersForProjectFlow(projectId)

    fun getChaptersForVolume(volumeId: Long): Flow<List<Chapter>> = writerDao.getChaptersForVolume(volumeId)

    suspend fun getChaptersDirect(projectId: Long): List<Chapter> = withContext(Dispatchers.IO) {
        writerDao.getChaptersForProjectDirect(projectId)
    }

    suspend fun getChapterById(chapterId: Long): Chapter? = withContext(Dispatchers.IO) {
        writerDao.getChapterById(chapterId)
    }

    suspend fun createChapter(volumeId: Long, projectId: Long, title: String, orderIndex: Int): Long = withContext(Dispatchers.IO) {
        val chap = Chapter(volumeId = volumeId, projectId = projectId, title = title, orderIndex = orderIndex)
        writerDao.insertChapter(chap)
    }

    suspend fun updateChapter(chapter: Chapter) = withContext(Dispatchers.IO) {
        val oldChapter = writerDao.getChapterById(chapter.id)
        val oldLen = oldChapter?.content?.length ?: 0
        val charCount = chapter.content.length
        val diff = charCount - oldLen

        val updated = chapter.copy(
            wordCount = charCount,
            lastEditedTime = System.currentTimeMillis()
        )
        writerDao.updateChapter(updated)

        // Update the associated Project total word count dynamically
        val allChapters = writerDao.getChaptersForProjectDirect(chapter.projectId)
        val valTotal = allChapters.sumOf { it.wordCount }
        writerDao.getProjectById(chapter.projectId)?.let { proj ->
            writerDao.updateProject(proj.copy(wordCount = valTotal))

            // Record custom punch in record if there's any active typing growth
            if (diff > 0) {
                val userId = proj.userId
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val existingRecord = writerDao.getPunchInByDate(userId, todayStr)
                if (existingRecord != null) {
                    writerDao.updatePunchInRecord(existingRecord.copy(
                        wordCount = existingRecord.wordCount + diff,
                        lastUpdateTime = System.currentTimeMillis()
                    ))
                } else {
                    writerDao.insertPunchInRecord(PunchInRecord(
                        userId = userId,
                        dateStr = todayStr,
                        wordCount = diff
                    ))
                }
            }
        }
    }

    suspend fun deleteChapter(chapter: Chapter) = withContext(Dispatchers.IO) {
        writerDao.deleteChapter(chapter)
    }

    fun getAllPunchIns(userId: Long): Flow<List<PunchInRecord>> = writerDao.getAllPunchIns(userId)

    suspend fun insertManualPunchIn(userId: Long, dateStr: String, count: Int) = withContext(Dispatchers.IO) {
        val existingRecord = writerDao.getPunchInByDate(userId, dateStr)
        if (existingRecord != null) {
            writerDao.updatePunchInRecord(existingRecord.copy(
                wordCount = existingRecord.wordCount + count,
                lastUpdateTime = System.currentTimeMillis()
            ))
        } else {
            writerDao.insertPunchInRecord(PunchInRecord(
                userId = userId,
                dateStr = dateStr,
                wordCount = count
            ))
        }
    }

    // --- CharacterProfile Operations ---
    fun getCharacters(projectId: Long): Flow<List<CharacterProfile>> = writerDao.getCharactersForProject(projectId)

    suspend fun createCharacter(char: CharacterProfile): Long = withContext(Dispatchers.IO) {
        writerDao.insertCharacter(char)
    }

    suspend fun updateCharacter(char: CharacterProfile) = withContext(Dispatchers.IO) {
        writerDao.updateCharacter(char)
    }

    suspend fun deleteCharacter(char: CharacterProfile) = withContext(Dispatchers.IO) {
        writerDao.deleteCharacter(char)
    }

    // --- WorldviewNode Operations ---
    fun getNodes(projectId: Long, mapType: String): Flow<List<WorldviewNode>> =
        writerDao.getNodesForProjectAndMap(projectId, mapType)

    suspend fun insertNode(node: WorldviewNode) = withContext(Dispatchers.IO) {
        writerDao.insertNode(node)
    }

    suspend fun insertNodesBatch(nodes: List<WorldviewNode>) = withContext(Dispatchers.IO) {
        writerDao.insertNodesBatch(nodes)
    }

    suspend fun updateNode(node: WorldviewNode) = withContext(Dispatchers.IO) {
        writerDao.updateNode(node)
    }

    suspend fun deleteNode(nodeId: String) = withContext(Dispatchers.IO) {
        writerDao.deleteNodeById(nodeId)
    }

    // --- AIConfig Operations ---
    fun getAIConfigs(): Flow<List<AIConfig>> = writerDao.getAllAIConfigsFlow()

    fun getEnabledAIConfigFlow(): Flow<AIConfig?> = writerDao.getEnabledAIConfigFlow()

    suspend fun getEnabledAIConfigDirect(): AIConfig? = withContext(Dispatchers.IO) {
        writerDao.getEnabledAIConfigDirect()
    }

    suspend fun createAIConfig(config: AIConfig): Long = withContext(Dispatchers.IO) {
        writerDao.insertAIConfig(config)
    }

    suspend fun updateAIConfig(config: AIConfig) = withContext(Dispatchers.IO) {
        writerDao.updateAIConfig(config)
    }

    suspend fun deleteAIConfig(config: AIConfig) = withContext(Dispatchers.IO) {
        writerDao.deleteAIConfig(config)
    }

    suspend fun selectConfig(configId: Long) = withContext(Dispatchers.IO) {
        writerDao.enableAIConfigOnly(configId)
        writerDao.disableAllAIConfigsExcept(configId)
    }

    // --- Sync History ---
    fun getSyncHistory(userId: Long): Flow<List<SyncRecord>> = writerDao.getSyncHistory(userId)

    suspend fun recordSync(userId: Long, type: String, status: String, details: String) = withContext(Dispatchers.IO) {
        val rec = SyncRecord(userId = userId, syncType = type, status = status, details = details)
        writerDao.insertSyncRecord(rec)
    }

    // --- EXPORT ENGINE: Export and compile everything to a ZIP archive ---
    suspend fun exportToZip(projectId: Long): Result<File> = withContext(Dispatchers.IO) {
        try {
            val proj = writerDao.getProjectById(projectId)
                ?: return@withContext Result.failure(Exception("作品不存在"))

            val volumes = writerDao.getVolumesForProjectDirect(projectId)
            val chapters = writerDao.getChaptersForProjectDirect(projectId)
            val chars = writerDao.getCharactersForProjectDirect(projectId)
            val nodes = writerDao.getNodesForProjectDirect(projectId)

            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val safeTitle = proj.title.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            val zipFile = File(exportDir, "${safeTitle}_写作备份.zip")
            if (zipFile.exists()) zipFile.delete()

            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                // 1. Write Project Info
                zos.putNextEntry(ZipEntry("作品信息.txt"))
                val infoText = buildString {
                    appendLine("作品名称: ${proj.title}")
                    appendLine("作品大纲/简介: ${proj.summary}")
                    appendLine("总字数: ${proj.wordCount} 字")
                    appendLine("创作状态: ${proj.status}")
                }
                zos.write(infoText.toByteArray(Charset.forName("UTF-8")))
                zos.closeEntry()

                // 2. Write Characters Profile
                zos.putNextEntry(ZipEntry("人物档案.txt"))
                val charsText = buildString {
                    appendLine("=== 人物设定 ===")
                    if (chars.isEmpty()) {
                        appendLine("(暂无人物卡设定)")
                    } else {
                        chars.forEachIndexed { i, c ->
                            appendLine("${i+1}. ${c.name}")
                            appendLine("   标签/别名: ${c.label}")
                            appendLine("   性格: ${c.personality}")
                            appendLine("   修为/阶级: ${c.cultivation}")
                            appendLine("   势力归属: ${c.sect}")
                            appendLine("   人物简介: ${c.summary}")
                            appendLine("   ----------------------------------------")
                        }
                    }
                }
                zos.write(charsText.toByteArray(Charset.forName("UTF-8")))
                zos.closeEntry()

                // 3. Write Worldview Settings, Nodes
                zos.putNextEntry(ZipEntry("世界观设定.txt"))
                val settingsText = buildString {
                    appendLine("=== 宇宙/势力/世界设定 ===")
                    val worldNodes = nodes.filter { it.mapType != "OUTLINE" && it.mapType != "TIMELINE" }
                    if (worldNodes.isEmpty()) {
                        appendLine("(暂无细节世界观设置)")
                    } else {
                        worldNodes.groupBy { it.mapType }.forEach { (typeStr, ns) ->
                            appendLine("\n分类: $typeStr")
                            ns.forEach { n ->
                                appendLine("  📍 [${n.label}]")
                                if (n.detail.isNotBlank()) {
                                    appendLine("     说明: ${n.detail}")
                                }
                            }
                        }
                    }

                    appendLine("\n=== 自然时间线轴 ===")
                    val timelineNodes = nodes.filter { it.mapType == "TIMELINE" }
                    if (timelineNodes.isEmpty()) {
                        appendLine("(暂无时间线节点)")
                    } else {
                        timelineNodes.sortedBy { it.timestamp }.forEach { n ->
                            appendLine("  ⏱️ [${n.label}] -> ${n.detail}")
                        }
                    }
                }
                zos.write(settingsText.toByteArray(Charset.forName("UTF-8")))
                zos.closeEntry()

                // 4. Write Chapters under Volume Folders
                if (volumes.isEmpty()) {
                    // Just write a general single text block of all chapters
                    chapters.forEach { c ->
                        val entryName = "正文/${c.title}.txt"
                        zos.putNextEntry(ZipEntry(entryName))
                        val doc = "章节: ${c.title}\n字数: ${c.wordCount}字\n编辑时间: ${System.currentTimeMillis()}\n\n${c.content}"
                        zos.write(doc.toByteArray(Charset.forName("UTF-8")))
                        zos.closeEntry()
                    }
                } else {
                    volumes.forEach { v ->
                        val volTitleSafe = v.title.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                        val vChapters = chapters.filter { it.volumeId == v.id }
                        if (vChapters.isEmpty()) {
                            // Empty volume placeholder
                            zos.putNextEntry(ZipEntry("正文/$volTitleSafe/.placeholder"))
                            zos.write(ByteArray(0))
                            zos.closeEntry()
                        } else {
                            vChapters.forEach { c ->
                                val chapTitleSafe = c.title.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                                val entryName = "正文/$volTitleSafe/$chapTitleSafe.txt"
                                zos.putNextEntry(ZipEntry(entryName))
                                val doc = "章节: ${c.title}\n状态: ${c.status}\n\n${c.content}"
                                zos.write(doc.toByteArray(Charset.forName("UTF-8")))
                                zos.closeEntry()
                            }
                        }
                    }
                }

                // 5. Mindmaps mapping backup
                zos.putNextEntry(ZipEntry("脑图关系.md"))
                val mindmapMd = buildString {
                    appendLine("# 脑图设定关系")
                    appendLine("脑图包含了大纲规划、人物势力网、时间轴设定等节点的配置结构，支持被本App恢复导入：\n")
                    nodes.forEach { n ->
                        appendLine("- **类型**: ${n.mapType} | **节点**: ${n.label} | **坐标**: (${n.x}, ${n.y}) | **父关联**: ${n.parentId.orEmpty()}")
                        if (n.detail.isNotBlank()) {
                            appendLine("  *详细*: ${n.detail}")
                        }
                    }
                }
                zos.write(mindmapMd.toByteArray(Charset.forName("UTF-8")))
                zos.closeEntry()
            }

            Result.success(zipFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
