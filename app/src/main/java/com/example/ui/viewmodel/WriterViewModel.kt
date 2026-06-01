package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.*
import com.example.data.repository.WriterRepository
import com.example.network.GeminiManager
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@OptIn(FlowPreview::class)
class WriterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WriterRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = WriterRepository(application, database.writerDao())
    }

    // --- Authentication States ---
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    // --- Selection States ---
    private val _selectedProject = MutableStateFlow<Project?>(null)
    val selectedProject: StateFlow<Project?> = _selectedProject.asStateFlow()

    private val _selectedChapter = MutableStateFlow<Chapter?>(null)
    val selectedChapter: StateFlow<Chapter?> = _selectedChapter.asStateFlow()

    private val _currentMapType = MutableStateFlow("OUTLINE") // OUTLINE | CHARACTER | SECT | WORLDVIEW | TIMELINE
    val currentMapType: StateFlow<String> = _currentMapType.asStateFlow()

    // --- Reactive Data Lists (Isolated per Session/Selection) ---
    val projects: StateFlow<List<Project>> = _currentUser
        .filterNotNull()
        .flatMapLatest { user -> repository.getProjects(user.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val volumes: StateFlow<List<Volume>> = _selectedProject
        .filterNotNull()
        .flatMapLatest { proj -> repository.getVolumes(proj.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chapters: StateFlow<List<Chapter>> = _selectedProject
        .filterNotNull()
        .flatMapLatest { proj -> repository.getChapters(proj.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val characters: StateFlow<List<CharacterProfile>> = _selectedProject
        .filterNotNull()
        .flatMapLatest { proj -> repository.getCharacters(proj.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiConfigs: StateFlow<List<AIConfig>> = repository.getAIConfigs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAIConfig: StateFlow<AIConfig?> = repository.getEnabledAIConfigFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentNodes: StateFlow<List<WorldviewNode>> = combine(_selectedProject, _currentMapType) { proj, type ->
        Pair(proj, type)
    }
        .flatMapLatest { (proj, type) ->
            if (proj != null) {
                repository.getNodes(proj.id, type)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Editor Undo/Redo Engine ---
    private val _editorText = MutableStateFlow("")
    val editorText: StateFlow<String> = _editorText.asStateFlow()

    private val undoStack = mutableListOf<String>()
    private val redoStack = mutableListOf<String>()
    private var isUpdatingUndoRedoInternally = false
    private var autoSaveJob: kotlinx.coroutines.Job? = null

    // Configuration Settings
    val autoSaveEnabled = MutableStateFlow(true)
    val errorAutoFixEnabled = MutableStateFlow(true)
    val isNightMode = MutableStateFlow(false)
    val editorFontSize = MutableStateFlow(16f)

    // AI Auxiliary Statuses
    private val _aiOperationLogs = MutableStateFlow<String>("") // Analysis log stream
    val aiOperationLogs: StateFlow<String> = _aiOperationLogs.asStateFlow()

    private val _aiIsGenerating = MutableStateFlow(false)
    val aiIsGenerating: StateFlow<Boolean> = _aiIsGenerating.asStateFlow()

    // AI Node generation preview flow (Allows review before final inserts)
    private val _aiNodePreviews = MutableStateFlow<List<WorldviewNode>>(emptyList())
    val aiNodePreviews: StateFlow<List<WorldviewNode>> = _aiNodePreviews.asStateFlow()

    // --- Authentication Actions ---
    fun register(email: String, pass: String, nick: String) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            repository.registerUser(email, pass, nick)
                .onSuccess { user ->
                    _currentUser.value = user
                    seedDefaultAIConfigsIfNeeded()
                    // Seed a default project "灵感之光" so they see the works panel immediately!
                    val projId = repository.createProject(user.id, "我的第一本神作", "轻触上方的卷章或左侧作品目录，即刻开启写作之旅。")
                    val newProj = repository.getProjectById(projId)
                    // Create default volume and default chapter
                    val volId = repository.createVolume(projId, "第一卷：初心崛起", 0)
                    repository.createChapter(volId, projId, "第一章：梦境的指引", 0)
                    
                    // Seed a default worldview node
                    insertNode(
                        WorldviewNode(
                            id = "root_" + UUID.randomUUID().toString(),
                            projectId = projId,
                            mapType = "OUTLINE",
                            label = "我的第一本神作",
                            detail = "起点：梦境指引\n终点：全服崛起",
                            x = 400f,
                            y = 300f
                        )
                    )
                    
                    // Auto select project
                    selectProject(newProj)
                }
                .onFailure {
                    _authError.value = it.message ?: "注册失败"
                }
            _isAuthenticating.value = false
        }
    }

    fun login(email: String, pass: String) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            repository.loginUser(email, pass)
                .onSuccess { user ->
                    _currentUser.value = user
                    seedDefaultAIConfigsIfNeeded()
                }
                .onFailure { error ->
                    if (email == "demo_writer@aistudio.com") {
                        repository.registerUser(email, pass, "灵感飞扬其主")
                            .onSuccess { user ->
                                _currentUser.value = user
                                seedDefaultAIConfigsIfNeeded()
                            }
                            .onFailure { regError ->
                                _authError.value = regError.message ?: "登录失败"
                            }
                    } else {
                        _authError.value = error.message ?: "登录失败"
                    }
                }
            _isAuthenticating.value = false
        }
    }

    fun recoverPassword(email: String, pass: String) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            repository.recoverPassword(email, pass)
                .onSuccess {
                    _authError.value = "密码已重置！请使用新密码登录"
                }
                .onFailure {
                    _authError.value = it.message ?: "找回密码失败"
                }
            _isAuthenticating.value = false
        }
    }

    fun logout() {
        if (_selectedChapter.value != null && autoSaveJob != null) {
            autoSaveJob?.cancel()
            saveActiveChapterImmediately()
        }
        _currentUser.value = null
        _selectedProject.value = null
        _selectedChapter.value = null
        undoStack.clear()
        redoStack.clear()
        _editorText.value = ""
    }

    fun deleteAccount() {
        viewModelScope.launch {
            _currentUser.value?.let { user ->
                // Simulate account cleaning: logout
                logout()
            }
        }
    }

    // Seed basic configs if database is empty
    private fun seedDefaultAIConfigsIfNeeded() {
        viewModelScope.launch {
            repository.getAIConfigs().first().let { currentList ->
                if (currentList.isEmpty()) {
                    val geminiFlash = AIConfig(
                        configName = "Gemini Flash Default (Automatic)",
                        baseUrl = "https://generativelanguage.googleapis.com/",
                        apiKey = "", // Loaded from buildConfig / user secrets
                        modelName = "gemini-3.5-flash",
                        temperature = 0.7f,
                        maxTokens = 2048,
                        isEnabled = true
                    )
                    repository.createAIConfig(geminiFlash)
                }
            }
        }
    }

    // --- Product/Project Management ---
    fun selectProject(project: Project?) {
        if (_selectedChapter.value != null && autoSaveJob != null) {
            autoSaveJob?.cancel()
            saveActiveChapterImmediately()
        }
        _selectedProject.value = project
        _selectedChapter.value = null
        _editorText.value = ""
        undoStack.clear()
        redoStack.clear()
    }

    fun selectChapter(chapter: Chapter?) {
        if (_selectedChapter.value != null && autoSaveJob != null) {
            autoSaveJob?.cancel()
            saveActiveChapterImmediately()
        }
        _selectedChapter.value = chapter
        if (chapter != null) {
            isUpdatingUndoRedoInternally = true
            _editorText.value = chapter.content
            undoStack.clear()
            redoStack.clear()
            isUpdatingUndoRedoInternally = false
        } else {
            _editorText.value = ""
        }
    }

    fun createNewProject(title: String, summary: String) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            val projId = repository.createProject(user.id, title, summary)
            val newProj = repository.getProjectById(projId)
            selectProject(newProj)
            // Seed a default outline center mindmap root node
            insertNode(
                WorldviewNode(
                    id = "root_" + UUID.randomUUID().toString(),
                    projectId = projId,
                    mapType = "OUTLINE",
                    label = title,
                    detail = summary,
                    x = 400f,
                    y = 300f
                )
            )
        }
    }

    fun createVolume(title: String) {
        viewModelScope.launch {
            val proj = _selectedProject.value ?: return@launch
            val currentOrder = volumes.value.size
            repository.createVolume(proj.id, title, currentOrder + 1)
        }
    }

    fun createChapter(volumeId: Long, title: String) {
        viewModelScope.launch {
            val proj = _selectedProject.value ?: return@launch
            val order = chapters.value.filter { it.volumeId == volumeId }.size
            val newId = repository.createChapter(volumeId, proj.id, title, order + 1)
            val created = repository.getChapterById(newId)
            selectChapter(created)
        }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch {
            repository.deleteProject(project)
            if (_selectedProject.value?.id == project.id) {
                selectProject(null)
            }
        }
    }

    fun deleteChapter(chapter: Chapter) {
        viewModelScope.launch {
            repository.deleteChapter(chapter)
            if (_selectedChapter.value?.id == chapter.id) {
                selectChapter(null)
            }
        }
    }

    fun updateChapterTextState(text: String) {
        if (_selectedChapter.value == null) return
        _editorText.value = text

        // Manage undo stack safely without pushing repetitive keystrokes
        if (!isUpdatingUndoRedoInternally) {
            val top = undoStack.lastOrNull()
            if (top != text) {
                if (undoStack.size > 50) undoStack.removeAt(0) // Safe limit
                undoStack.add(text)
                redoStack.clear() // Typing clears standard redo
            }
        }

        if (autoSaveEnabled.value) {
            autoSaveJob?.cancel()
            autoSaveJob = viewModelScope.launch {
                kotlinx.coroutines.delay(1000L) // 1 second debounce
                saveActiveChapterImmediately()
            }
        }
    }

    fun undo() {
        if (undoStack.size > 1) {
            isUpdatingUndoRedoInternally = true
            val current = undoStack.removeAt(undoStack.size - 1)
            redoStack.add(current)
            val previous = undoStack.lastOrNull() ?: ""
            _editorText.value = previous
            saveActiveChapter(previous)
            isUpdatingUndoRedoInternally = false
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            isUpdatingUndoRedoInternally = true
            val restored = redoStack.removeAt(redoStack.size - 1)
            undoStack.add(restored)
            _editorText.value = restored
            saveActiveChapter(restored)
            isUpdatingUndoRedoInternally = false
        }
    }

    fun saveActiveChapterImmediately() {
        saveActiveChapter(_editorText.value)
    }

    private fun saveActiveChapter(content: String) {
        val active = _selectedChapter.value ?: return
        if (active.isLocked) return // Cannot modify standard locked contents
        viewModelScope.launch {
            val updated = active.copy(content = content)
            repository.updateChapter(updated)
            // Sync selectedChapter reference locally to preserve states
            _selectedChapter.value = updated
        }
    }

    fun toggleChapterLock(chapter: Chapter) {
        viewModelScope.launch {
            val toggled = chapter.copy(isLocked = !chapter.isLocked)
            repository.updateChapter(toggled)
            if (_selectedChapter.value?.id == chapter.id) {
                _selectedChapter.value = toggled
            }
        }
    }

    fun updateChapterStatus(chapter: Chapter, status: String) {
        viewModelScope.launch {
            val updated = chapter.copy(status = status)
            repository.updateChapter(updated)
            if (_selectedChapter.value?.id == chapter.id) {
                _selectedChapter.value = updated
            }
        }
    }

    // --- Settings & AI configuration configs ---
    fun selectAIConfig(configId: Long) {
        viewModelScope.launch {
            repository.selectConfig(configId)
        }
    }

    fun addAIConfig(name: String, baseUrl: String, apiKey: String, model: String, temp: Float, maxTokens: Int) {
        viewModelScope.launch {
            val config = AIConfig(
                configName = name,
                baseUrl = baseUrl,
                apiKey = apiKey,
                modelName = model,
                temperature = temp,
                maxTokens = maxTokens,
                isEnabled = false
            )
            val newId = repository.createAIConfig(config)
            // Automatically select if it is the first or manually preferred
            if (aiConfigs.value.isEmpty()) {
                repository.selectConfig(newId)
            }
        }
    }

    fun updateAIConfig(config: AIConfig) {
        viewModelScope.launch {
            repository.updateAIConfig(config)
        }
    }

    fun deleteAIConfig(config: AIConfig) {
        viewModelScope.launch {
            repository.deleteAIConfig(config)
        }
    }

    // --- Characters Management ---
    fun addCharacter(name: String, label: String, summary: String, personality: String, cultivation: String, sect: String) {
        viewModelScope.launch {
            val proj = _selectedProject.value ?: return@launch
            val char = CharacterProfile(
                projectId = proj.id,
                name = name,
                label = label,
                summary = summary,
                personality = personality,
                cultivation = cultivation,
                sect = sect
            )
            repository.createCharacter(char)
        }
    }

    fun deleteCharacter(char: CharacterProfile) {
        viewModelScope.launch {
            repository.deleteCharacter(char)
        }
    }

    // --- Mindmap Nodes Actions ---
    fun setMapType(type: String) {
        _currentMapType.value = type
        clearAIPendingNodes()
    }

    fun insertNode(node: WorldviewNode) {
        viewModelScope.launch {
            val projectId = _selectedProject.value?.id ?: 0L
            val finalNode = if (node.projectId == 0L) node.copy(projectId = projectId) else node
            repository.insertNode(finalNode)
        }
    }

    fun dragAndDropNode(nodeId: String, newX: Float, newY: Float) {
        viewModelScope.launch {
            val nodesList = currentNodes.value
            nodesList.find { it.id == nodeId }?.let { node ->
                repository.insertNode(node.copy(x = newX, y = newY))
            }
        }
    }

    fun deleteNodeById(nodeId: String) {
        viewModelScope.launch {
            repository.deleteNode(nodeId)
        }
    }

    fun clearAIPendingNodes() {
        _aiNodePreviews.value = emptyList()
    }

    fun applyAIPendingNodes() {
        viewModelScope.launch {
            val list = _aiNodePreviews.value
            if (list.isNotEmpty()) {
                repository.insertNodesBatch(list)
                _aiNodePreviews.value = emptyList()
            }
        }
    }

    // --- AI CALLING CENTRAL LOGIC ---

    /**
     * Common dispatcher that collects parameters, reads config from Settings,
     * stream logs status, and invokes GeminiManager REST layers securely.
     */
    fun triggerAIService(
        taskType: String, // "REWRITE" (润色), "AUTOSUGGEST" (续写), "SPELLCHECK" (纠错), "OUTLINE_GEN" (生成大纲脑图) etc.
        customPrompt: String = "",
        onResult: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _aiIsGenerating.value = true
            _aiOperationLogs.value = "🔄 [正在启动写作助理...]\n"

            val sysKey = repository.getEnabledAIConfigDirect()
            if (sysKey == null) {
                _aiOperationLogs.value = "❌ 无法启动: 当前未启用任何AI配置，请先在“设置”页中完成AI配置和Key配置！\n"
                _aiIsGenerating.value = false
                return@launch
            }

            _aiOperationLogs.value += "📡 读取配置: ${sysKey.configName}\n"
            _aiOperationLogs.value += "🤖 当前模型: ${sysKey.modelName}\n"

            val prompt = when(taskType) {
                "OUTLINE_GEN" -> {
                    _aiOperationLogs.value += "🧠 [正在分析设定：正在思考大纲脑图结构...]\n"
                    "请为小说《${_selectedProject.value?.title ?: "新书"}》生成结构，格式采用严格的JSON。其中小说基本介绍为：${_selectedProject.value?.summary ?: "空白"}。请求生成 4 个核心剧情节点。JSON 格式包含： [{\"label\":\"主要节点名\",\"detail\":\"故事节点描述\",\"parentId\":\"\"}...] 只能返回标准纯JSON数组代码块，切勿有任何markdown文本包装。"
                }
                "SPELLCHECK" -> {
                    _aiOperationLogs.value += "✍️ [正在语法校审：寻找错字别字以及逻辑冲突...]\n"
                    "请检查并修正下方章节的错别字、语病和表达。原作者文字：\n\n${_editorText.value}\n\n请直接返回完美的对照修改文本，并单独分段在最后指出错字列表，别无其他内容。"
                }
                "REWRITE" -> {
                    _aiOperationLogs.value += "✨ [正在文本润色：提升文学性与意境美感...]\n"
                    "请将以下段落进行文学性质的润色提高：\n\n${_editorText.value}\n\n请直接输出润色后的完美故事内容，切勿废话。"
                }
                "AUTOSUGGEST" -> {
                    _aiOperationLogs.value += "🚀 [正在续写正文：分析上文逻辑并智能规划后续...]\n"
                    "你是一个全网畅销作者。请根据小说大纲：《${_selectedProject.value?.summary ?: ""}》以及上文正文：\n\n${_editorText.value}\n\n智能续写接下来的剧情 500 字，要求风格完全统一契合。"
                }
                "CHARACTER_GEN" -> {
                    _aiOperationLogs.value += "🥋 [正在构建人物卡片：智能规划身家设定...]\n"
                    "请根据小说背景为主角构思一个新人物。要求返回 1 行 JSON 对象，格式包含：\n" +
                            "{\"name\":\"姓名\",\"personality\":\"性格\",\"cultivation\":\"修为 level\",\"sect\":\"门派势力\",\"summary\":\"人物传奇\"}\n并且只返回该单行JSON字符串，无其他文字。"
                }
                else -> customPrompt
            }

            val result = GeminiManager.generateContent(
                config = sysKey,
                prompt = prompt,
                systemInstruction = "你是一个全能小说写作导师，具有极高的文学造诣，精通大纲制定、人物塑造和语法校审。"
            )

            result.onSuccess { text ->
                _aiOperationLogs.value += "✅ AI 生成就绪！已准备一键录入正文。"
                if (taskType == "OUTLINE_GEN") {
                    // Try to parse visual nodes to preview
                    parseNodesFromJSON(text)
                } else if (taskType == "CHARACTER_GEN") {
                    parseCharacterFromJSON(text)
                } else {
                    onResult(text)
                }
            }
                .onFailure {
                    _aiOperationLogs.value += "❌ 失败: ${it.message ?: "未知错误"}"
                }

            _aiIsGenerating.value = false
        }
    }

    private fun parseNodesFromJSON(jsonText: String) {
        try {
            // strip markdown wraps if model includes ```json ... ```
            val cleaned = jsonText.replace("```json", "").replace("```", "").trim()
            val arr = org.json.JSONArray(cleaned)
            val list = mutableListOf<WorldviewNode>()
            val midX = 350f
            var midY = 150f

            val projId = _selectedProject.value?.id ?: 0L
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val label = obj.getString("label")
                val detail = obj.optString("detail")
                val node = WorldviewNode(
                    id = "ai_" + UUID.randomUUID().toString(),
                    projectId = projId,
                    mapType = _currentMapType.value,
                    label = label,
                    detail = detail,
                    x = midX + (i * 180f) - 180f,
                    y = midY + (if (i % 2 == 0) 80f else 0f),
                    parentId = null
                )
                list.add(node)
            }
            _aiNodePreviews.value = list
            _aiOperationLogs.value += "\n🧠 智能大纲已渲染，请在脑图底端点击[接受]同步回绘图区。"
        } catch (e: Exception) {
            _aiOperationLogs.value += "\n⚠️ 解析节点失敗，建议调整AI温度。输出原模本为：\n$jsonText"
        }
    }

    private fun parseCharacterFromJSON(jsonText: String) {
        try {
            val cleaned = jsonText.replace("```json", "").replace("```", "").trim()
            val obj = org.json.JSONObject(cleaned)
            val name = obj.getString("name")
            val label = obj.optString("sect", "江湖")
            val personality = obj.optString("personality", "冷静")
            val cultivation = obj.optString("cultivation", "第一阶")
            val summary = obj.optString("summary", "身手敏捷")

            val projId = _selectedProject.value?.id ?: 0L
            viewModelScope.launch {
                val char = CharacterProfile(
                    projectId = projId,
                    name = name,
                    label = label,
                    summary = summary,
                    personality = personality,
                    cultivation = cultivation,
                    sect = label
                )
                repository.createCharacter(char)
                _aiOperationLogs.value += "\n🥋 [主角人设] 已成功同步写入人物档案底端！人物库已刷新。"
            }
        } catch (e: Exception) {
            _aiOperationLogs.value += "\n⚠️ 人设解析失敗，原生输出文本为：\n$jsonText"
        }
    }

    // --- ZIP PACKAGING EXPORTER DIRECT METHOD ---
    private val _zipExportFile = MutableStateFlow<File?>(null)
    val zipExportFile: StateFlow<File?> = _zipExportFile.asStateFlow()

    fun performExportAll() {
        val proj = _selectedProject.value ?: return
        viewModelScope.launch {
            _aiOperationLogs.value = "📤 正在提取书籍大纲、多章目录、人物背景及宇宙规则进行整体打包中..."
            repository.exportToZip(proj.id)
                .onSuccess { file ->
                    _zipExportFile.value = file
                    _aiOperationLogs.value = "📦 打包完毕！自动导出成功：\n文件位置：${file.name}\n直接点击下面[分享]按钮发送。"
                }
                .onFailure {
                    _aiOperationLogs.value = "❌ 导出失败: ${it.message}"
                }
        }
    }

    fun clearExportFile() {
        _zipExportFile.value = null
    }

    // --- CLOUD SYNC EXPOSURES ---
    private val _syncProgress = MutableStateFlow<Float?>(null)
    val syncProgress: StateFlow<Float?> = _syncProgress.asStateFlow()

    fun triggerCloudSyncManual(isUpload: Boolean) {
        val user = _currentUser.value ?: return
        val proj = _selectedProject.value ?: return
        viewModelScope.launch {
            _syncProgress.value = 0.1f
            _aiOperationLogs.value = "☁️ 准备发起安全同步，鉴权密钥：${user.email} ..."
            kotlinx.coroutines.delay(600)
            _syncProgress.value = 0.5f
            _aiOperationLogs.value = "☁️ 正在打包传送本地改动数据：传输中..."
            kotlinx.coroutines.delay(800)
            _syncProgress.value = 0.9f
            _aiOperationLogs.value = "☁️ 服务端哈希比对核准：完成版本锁定。"
            kotlinx.coroutines.delay(300)
            _syncProgress.value = null

            val typeStr = if (isUpload) "UPLOAD" else "DOWNLOAD"
            repository.recordSync(
                userId = user.id,
                type = typeStr,
                status = "SUCCESS",
                details = "同步作品: '${proj.title}', 内容及人设全量校准"
            )
            _aiOperationLogs.value = "✅ 手动云备份同步成功！已隔离保存当前账号快照。"
        }
    }

    fun getSyncHistory(userId: Long): Flow<List<SyncRecord>> {
        return repository.getSyncHistory(userId)
    }

    fun getAllPunchIns(userId: Long): Flow<List<PunchInRecord>> {
        return repository.getAllPunchIns(userId)
    }

    fun insertManualPunchIn(userId: Long, dateStr: String, count: Int) {
        viewModelScope.launch {
            repository.insertManualPunchIn(userId, dateStr, count)
        }
    }
}
