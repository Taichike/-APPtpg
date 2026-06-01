package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.compose.ui.draw.clip
import java.util.Locale
import com.example.data.model.*
import com.example.ui.components.InteractiveMindMapCanvas
import com.example.ui.viewmodel.WriterViewModel
import kotlinx.coroutines.launch

// ------------------- Brand Colors (Yellow & White Bright Theme) -------------------
val YellowPrimary = Color(0xFFFFA000)      // Deep Warm Amber/Golden Yellow
val YellowLightAccent = Color(0xFFFFFDF2)  // Soft yellow cream accent background
val YellowSlightBorder = Color(0xFFFFD54F) // Cozy golden border / active pill indicator
val PaperWhiteBg = Color(0xFFFFFDF6)       // Soft paper-white background to protect writer's eyes
val SolidWhite = Color(0xFFFFFFFF)         // Bright white card body
val TextDeepCharcoal = Color(0xFF3E2723)   // Soft rich chocolate-brown black for crisp readable text
val TextSecondaryGray = Color(0xFF755047)  // Soft warm secondary gray-brown for subtexts

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainWorkplaceScreen(
    viewModel: WriterViewModel,
    onNavigateToEditor: () -> Unit,
    onLogout: () -> Unit
) {
    val activeProject by viewModel.selectedProject.collectAsState()
    val activeUser by viewModel.currentUser.collectAsState()
    val projectsList by viewModel.projects.collectAsState()

    // Top Level states
    if (activeUser == null) {
        onLogout()
        return
    }

    // Auto-select first project or create one if none exists (Deletes BookShelf explorer screen completely)
    LaunchedEffect(projectsList) {
        if (activeProject == null && projectsList.isNotEmpty()) {
            viewModel.selectProject(projectsList.first())
        } else if (activeProject == null && projectsList.isEmpty()) {
            viewModel.createNewProject("我的第一本神作", "轻触上方或左侧卷章目录，开启写作之旅。")
        }
    }

    if (activeProject == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PaperWhiteBg),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = YellowPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                Text("正在准备您的专属万物书斋...", color = TextSecondaryGray, fontSize = 13.sp)
            }
        }
    } else {
        ProjectDashboardView(
            viewModel = viewModel,
            onBackToProjects = { /* Disable going back to bookshelf */ },
            onNavigateToEditor = onNavigateToEditor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectExplorerView(
    viewModel: WriterViewModel,
    onLogout: () -> Unit
) {
    val projectsList by viewModel.projects.collectAsState()
    val activeUser by viewModel.currentUser.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newSummary by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("创作书架", fontWeight = FontWeight.Bold) },
                actions = {
                    Text(
                        text = "笔名: ${activeUser?.nickname ?: "创作者"}",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, contentDescription = "登出账号", tint = Color.Red)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1E1E2C),
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = Color(0xFF7A42FF),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "新建作品")
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF14141E))
                .padding(16.dp)
        ) {
            Text(
                text = "📖 独立承重墙式本地数据隔离 • 每一个梦想都值得保存",
                fontSize = 12.sp,
                color = Color.LightGray.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (projectsList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Empty projects",
                            tint = Color.Gray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("您的书架目前空空如也", color = Color.Gray, fontSize = 14.sp)
                        Text("点击右下角 [+] 构思一部全新的万物史诗吧！", color = Color.Gray, fontSize = 11.sp)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(projectsList) { proj ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E30)),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectProject(proj) }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = proj.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = Color.White
                                    )
                                    Surface(
                                        color = Color(0xFF7A42FF).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = proj.status,
                                            color = Color(0xFFC3A6FF),
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = proj.summary.ifBlank { "创作者暂未说明本书大纲设定。" },
                                    color = Color.LightGray,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "📖 总字数: ${proj.wordCount} 字",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                    Text(
                                        text = "📅 启笔时间: ${android.text.format.DateFormat.format("yyyy-MM-dd", proj.createdTime)}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(
                                        onClick = { viewModel.deleteProject(proj) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "删除作品",
                                            tint = Color.Red.copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // New project modal
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("构思并开启新大作", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("书籍名称 (例如: 诡秘修仙之旅)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newSummary,
                        onValueChange = { newSummary = it },
                        label = { Text("书籍世界观背景与核心提纲") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            viewModel.createNewProject(newTitle, newSummary)
                            showCreateDialog = false
                            newTitle = ""
                            newSummary = ""
                        }
                    }
                ) {
                    Text("立即写书架")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDashboardView(
    viewModel: WriterViewModel,
    onBackToProjects: () -> Unit,
    onNavigateToEditor: () -> Unit
) {
    val activeProject by viewModel.selectedProject.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf(0) } // 0: 作品, 1: 大纲, 2: 我的
    val tabLabels = listOf("作品", "大纲", "我的")
    val tabIcons = listOf(
        Icons.Default.MenuBook,
        Icons.Default.AccountTree,
        Icons.Default.Settings
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = activeProject?.title ?: "本书中心", 
                            fontWeight = FontWeight.Bold, 
                            fontSize = 17.sp,
                            color = TextDeepCharcoal
                        )
                        Text(
                            text = "总字数: ${activeProject?.wordCount ?: 0}字 | 当前板块：${tabLabels[selectedTab]}",
                            fontSize = 11.sp,
                            color = TextSecondaryGray
                        )
                    }
                },
                navigationIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Logo",
                        tint = YellowPrimary,
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SolidWhite,
                    titleContentColor = TextDeepCharcoal
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = SolidWhite
            ) {
                tabLabels.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(tabIcons[index], contentDescription = label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TextDeepCharcoal,
                            selectedTextColor = TextDeepCharcoal,
                            unselectedIconColor = TextSecondaryGray.copy(alpha = 0.5f),
                            unselectedTextColor = TextSecondaryGray.copy(alpha = 0.5f),
                            indicatorColor = YellowSlightBorder
                        )
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PaperWhiteBg)
        ) {
            when (selectedTab) {
                0 -> CatalogTab(viewModel = viewModel, onNavigateToEditor = onNavigateToEditor)
                1 -> WorldviewCenterTab(viewModel = viewModel)
                2 -> SettingsTab(viewModel = viewModel)
            }
        }
    }
}

// ------------------- TAB 0: CATALOGUE & DIRECTORY -------------------
@Composable
fun CatalogTab(
    viewModel: WriterViewModel,
    onNavigateToEditor: () -> Unit
) {
    val volumesList by viewModel.volumes.collectAsState()
    val chaptersList by viewModel.chapters.collectAsState()

    var showVolDialog by remember { mutableStateOf(false) }
    var volTitle by remember { mutableStateOf("") }

    var showChapDialogForVolId by remember { mutableStateOf<Long?>(null) }
    var chapTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SolidWhite),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, YellowSlightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "作品分卷目录管理", 
                            fontWeight = FontWeight.Bold, 
                            color = TextDeepCharcoal, 
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "支持多卷、多章结构，轻点进行书写编辑", 
                            fontSize = 11.sp, 
                            color = TextSecondaryGray
                        )
                    }

                    Button(
                        onClick = { showVolDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YellowPrimary,
                            contentColor = TextDeepCharcoal
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("新增卷", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (volumesList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("暂无分卷设定", color = TextSecondaryGray, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                viewModel.createVolume("第一卷 初入江湖")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = YellowPrimary,
                                contentColor = TextDeepCharcoal
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("快速初始化“第一卷”", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(volumesList) { vol ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SolidWhite),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, YellowSlightBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen, 
                                    contentDescription = "Volume folder", 
                                    tint = YellowPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = vol.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextDeepCharcoal
                                )
                            }

                            IconButton(
                                onClick = { showChapDialogForVolId = vol.id },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NoteAdd, 
                                    contentDescription = "新增章节", 
                                    tint = YellowPrimary
                                )
                            }
                        }

                        HorizontalDivider(
                            color = YellowSlightBorder.copy(alpha = 0.3f), 
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        val vChapters = chaptersList.filter { it.volumeId == vol.id }

                        if (vChapters.isEmpty()) {
                            Text(
                                text = "本卷中还没有任何章节。点击右上角 [+] 新编一章起笔。",
                                fontSize = 11.sp,
                                color = TextSecondaryGray.copy(alpha = 0.8f),
                                modifier = Modifier.padding(8.dp)
                            )
                        } else {
                            vChapters.forEach { chap ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .background(YellowLightAccent, RoundedCornerShape(8.dp))
                                        .border(0.5.dp, YellowSlightBorder.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            viewModel.selectChapter(chap)
                                            onNavigateToEditor()
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (chap.isLocked) Icons.Default.Lock else Icons.Default.Description,
                                            contentDescription = "Chapter logo",
                                            tint = if (chap.isLocked) Color(0xFFE57373) else TextSecondaryGray.copy(alpha = 0.7f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = chap.title, 
                                                color = TextDeepCharcoal, 
                                                fontSize = 13.sp, 
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${chap.wordCount}字 · ${chap.status}", 
                                                color = TextSecondaryGray.copy(alpha = 0.8f), 
                                                fontSize = 10.sp
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Status Toggle Indicator
                                        Surface(
                                            color = when (chap.status) {
                                                "已完成" -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                                                "草稿" -> YellowPrimary.copy(alpha = 0.15f)
                                                else -> TextSecondaryGray.copy(alpha = 0.15f)
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.clickable {
                                                val nextStatus = when(chap.status) {
                                                    "未写" -> "草稿"
                                                    "草稿" -> "已完成"
                                                    else -> "未写"
                                                }
                                                viewModel.updateChapterStatus(chap, nextStatus)
                                            }
                                        ) {
                                            Text(
                                                text = chap.status,
                                                color = when (chap.status) {
                                                    "已完成" -> Color(0xFF2E7D32)
                                                    "草稿" -> Color(0xFFE65100)
                                                    else -> TextSecondaryGray
                                                },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        IconButton(
                                            onClick = { viewModel.deleteChapter(chap) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete, 
                                                contentDescription = "删除章节", 
                                                tint = Color.Red.copy(alpha = 0.6f), 
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // New Volume Modal dialog
    if (showVolDialog) {
        AlertDialog(
            onDismissRequest = { showVolDialog = false },
            title = { Text("新增书卷划分", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = volTitle,
                    onValueChange = { volTitle = it },
                    label = { Text("新卷名 (例如: 第一卷 觉醒风暴)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (volTitle.isNotBlank()) {
                            viewModel.createVolume(volTitle)
                            showVolDialog = false
                            volTitle = ""
                        }
                    }
                ) {
                    Text("新增卷")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVolDialog = false }) { Text("取消") }
            }
        )
    }

    // New Chapter Modal dialog
    showChapDialogForVolId?.let { volId ->
        AlertDialog(
            onDismissRequest = { showChapDialogForVolId = null },
            title = { Text("新建章节起笔", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = chapTitle,
                    onValueChange = { chapTitle = it },
                    label = { Text("新章名 (例如: 第1章 命运的齿轮)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (chapTitle.isNotBlank()) {
                            viewModel.createChapter(volId, chapTitle)
                            showChapDialogForVolId = null
                            chapTitle = ""
                        }
                    }
                ) {
                    Text("新建章")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChapDialogForVolId = null }) { Text("取消") }
            }
        )
    }
}

// ------------------- TAB 1: WORLDVIEW & MINDMAP GRAPHICS -------------------
@Composable
fun WorldviewCenterTab(
    viewModel: WriterViewModel
) {
    val activeNodes by viewModel.currentNodes.collectAsState()
    val mapType by viewModel.currentMapType.collectAsState()

    val pendingAINodes by viewModel.aiNodePreviews.collectAsState()
    val aiGenerating by viewModel.aiIsGenerating.collectAsState()
    val aiLogs by viewModel.aiOperationLogs.collectAsState()

    var customPrompt by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Map Type Select Bar
        ScrollableTabRow(
            selectedTabIndex = when(mapType) {
                "OUTLINE" -> 0
                "CHARACTER" -> 1
                "SECT" -> 2
                "WORLDVIEW" -> 3
                "TIMELINE" -> 4
                else -> 0
            },
            containerColor = SolidWhite,
            contentColor = TextDeepCharcoal,
            indicator = { tabPositions ->
                val index = when(mapType) {
                    "OUTLINE" -> 0
                    "CHARACTER" -> 1
                    "SECT" -> 2
                    "WORLDVIEW" -> 3
                    "TIMELINE" -> 4
                    else -> 0
                }
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[index]),
                    color = YellowPrimary
                )
            }
        ) {
            listOf("大纲设计", "人物关系", "势力盟友", "国家秘境", "主线时间轴").zip(
                listOf("OUTLINE", "CHARACTER", "SECT", "WORLDVIEW", "TIMELINE")
            ).forEach { (label, key) ->
                Tab(
                    selected = mapType == key,
                    onClick = { viewModel.setMapType(key) },
                    selectedContentColor = YellowPrimary,
                    unselectedContentColor = TextSecondaryGray,
                    text = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        // Action controls toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(YellowLightAccent)
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "📍 双击空白处自由添加一个节点",
                fontSize = 11.sp,
                color = TextSecondaryGray,
                fontWeight = FontWeight.Medium
            )

            // AI generation tool
            Button(
                onClick = {
                    viewModel.triggerAIService("OUTLINE_GEN") { }
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = YellowPrimary,
                    contentColor = TextDeepCharcoal
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (aiGenerating) {
                    CircularProgressIndicator(color = TextDeepCharcoal, modifier = Modifier.size(14.dp))
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome, 
                        contentDescription = "AI Generate Map", 
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AI自动构思脑图", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // AI Pending Dialog Block
        if (pendingAINodes.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = YellowLightAccent),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, YellowSlightBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🤖 AI 构思渲染完毕", 
                            color = TextDeepCharcoal, 
                            fontWeight = FontWeight.Bold, 
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "规划了 ${pendingAINodes.size} 个新设定节点，是否接受回绘图面板？", 
                            color = TextSecondaryGray, 
                            fontSize = 11.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { viewModel.clearAIPendingNodes() }) {
                            Text("废弃", color = TextSecondaryGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Button(
                            onClick = { viewModel.applyAIPendingNodes() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = YellowPrimary, 
                                contentColor = TextDeepCharcoal
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("接受", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Main Draw Board render
        Box(modifier = Modifier.weight(1f)) {
            InteractiveMindMapCanvas(
                nodes = activeNodes,
                mapType = mapType,
                onNodeDragged = { id, x, y -> viewModel.dragAndDropNode(id, x, y) },
                onNodeCreated = { viewModel.insertNode(it) },
                onNodeUpdated = { viewModel.insertNode(it) },
                onNodeDeleted = { viewModel.deleteNodeById(it) }
            )
        }

        // Status Console log drawer footer if active AI
        if (aiGenerating || aiLogs.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(YellowLightAccent)
                    .border(BorderStroke(0.5.dp, YellowSlightBorder))
                    .padding(8.dp)
            ) {
                Text(
                    text = aiLogs,
                    fontSize = 11.sp,
                    color = TextSecondaryGray,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ------------------- TAB 2: CHARACTERS DOSSIERS -------------------
@Composable
fun CharacterTab(
    viewModel: WriterViewModel
) {
    val charsList by viewModel.characters.collectAsState()
    val aiGenerating by viewModel.aiIsGenerating.collectAsState()
    val aiLogs by viewModel.aiOperationLogs.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var personality by remember { mutableStateOf("") }
    var cultivation by remember { mutableStateOf("") }
    var sect by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1330)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("🥋 故事人物背景档案库", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                    Text("智能统筹角色卡、武学修士、性格属性以及剧情归位设定。点击“AI自动生成”智能匹配完美的修士。 ", fontSize = 11.sp, color = Color.Gray)

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            shape = RoundedCornerShape(8.dp),
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = "Add char", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("新增人设卡")
                        }

                        Button(
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7A42FF)),
                            onClick = { viewModel.triggerAIService("CHARACTER_GEN") },
                            modifier = Modifier.weight(1f)
                        ) {
                            if (aiGenerating) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "AI char", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("AI智能生成人设")
                            }
                        }
                    }
                }
            }
        }

        // AI logs if generating character
        if (aiLogs.isNotBlank()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text(aiLogs, color = Color(0xFFCE93D8), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        if (charsList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("目前没有设置任何登场人物。点击“AI生成”极速获取一个登场神仙吧！", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
        } else {
            items(charsList) { char ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2F)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0xFF7A42FF).copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                                ) {
                                    Text(
                                        text = char.name.take(1),
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFC3A6FF),
                                        fontSize = 16.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(char.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                                    Text("归宿: ${char.sect} | 阶级: ${char.cultivation}", color = Color.LightGray, fontSize = 11.sp)
                                }
                            }

                            IconButton(
                                onClick = { viewModel.deleteCharacter(char) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "🎭 性格属性: ${char.personality}",
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )

                        Text(
                            text = "🏷️ 自定义说明: ${char.summary.ifBlank { "创作者暂未撰写过深人物小传。" }}",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }

    // Characters Manual creation dialog modal
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("撰写并登场新人物角色卡", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("人物尊称 (例如: 顾长生)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("势力归属 (例如: 青云剑宗 / 反派)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = personality,
                        onValueChange = { personality = it },
                        label = { Text("性格标签 (例如: 冷酷无情、高瞻远瞩)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cultivation,
                        onValueChange = { cultivation = it },
                        label = { Text("武功阶级/修为 (例如: 筑基期大圆满)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("人生履历简介/小传") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addCharacter(name, label, summary, personality, cultivation, "人设")
                            showCreateDialog = false

                            name = ""
                            label = ""
                            personality = ""
                            cultivation = ""
                            summary = ""
                        }
                    }
                ) {
                    Text("新增人物卡")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("取消") }
            }
        )
    }
}

// ------------------- TAB 4: SYSTEM CONFIGS & SETTINGS -------------------
@Composable
fun SettingsTab(
    viewModel: WriterViewModel
) {
    val activeUser by viewModel.currentUser.collectAsState()
    val configsList by viewModel.aiConfigs.collectAsState()
    val activeConfig by viewModel.activeAIConfig.collectAsState()
    
    val punchInRecords by viewModel.getAllPunchIns(activeUser?.id ?: 0).collectAsState(initial = emptyList())
    val activeZipFile by viewModel.zipExportFile.collectAsState()
    val syncProgress by viewModel.syncProgress.collectAsState()
    val aiLogs by viewModel.aiOperationLogs.collectAsState()
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var isTestInProgress by remember { mutableStateOf(false) }
    var showAIConfigDialog by remember { mutableStateOf(false) }
    
    // Punch in manual dialog states
    var showPunchInDialogForDay by remember { mutableStateOf<String?>(null) }
    var punchInWordsInput by remember { mutableStateOf("1000") }

    // Manual inputs triggers for AI configs
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf("") }
    
    // Calendar math helper
    val todayCal = remember { java.util.Calendar.getInstance() }
    val todayYear = todayCal.get(java.util.Calendar.YEAR)
    val todayMonth = todayCal.get(java.util.Calendar.MONTH) // 0-based
    val todayDay = todayCal.get(java.util.Calendar.DAY_OF_MONTH)
    
    val todayStr = remember(todayYear, todayMonth, todayDay) {
        String.format(Locale.getDefault(), "%04d-%02d-%02d", todayYear, todayMonth + 1, todayDay)
    }
    
    // Calculate Today's and This Month's words
    val todayWords = remember(punchInRecords, todayStr) {
        punchInRecords.find { it.dateStr == todayStr }?.wordCount ?: 0
    }
    val currentMonthPrefix = remember(todayYear, todayMonth) {
        String.format(Locale.getDefault(), "%04d-%02d", todayYear, todayMonth + 1)
    }
    val monthWords = remember(punchInRecords, currentMonthPrefix) {
        punchInRecords.filter { it.dateStr.startsWith(currentMonthPrefix) }.sumOf { it.wordCount }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. User Header profile info
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SolidWhite),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, YellowSlightBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(27.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(YellowPrimary, YellowSlightBorder)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (activeUser?.nickname ?: "作").take(1),
                            color = TextDeepCharcoal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeUser?.nickname ?: "创作者独奏",
                            fontWeight = FontWeight.Bold,
                            color = TextDeepCharcoal,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "邮箱: ${activeUser?.email}",
                            color = TextSecondaryGray,
                            fontSize = 11.sp
                        )
                    }
                    
                    OutlinedButton(
                        onClick = { viewModel.deleteAccount() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.4f))
                    ) {
                        Text("注销", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Punch in Calendar Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SolidWhite),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, YellowSlightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "打卡日历",
                                tint = YellowPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "📅 本月极速码字打卡历",
                                fontWeight = FontWeight.Bold,
                                color = TextDeepCharcoal,
                                fontSize = 15.sp
                            )
                        }
                        
                        Text(
                            text = "${todayYear}年${todayMonth + 1}月",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondaryGray
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Word counts stats Side by Side
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = YellowLightAccent),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.5.dp, YellowSlightBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("今日打卡字数", color = TextSecondaryGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$todayWords 字",
                                    color = if (todayWords > 0) Color(0xFF2E7D32) else TextDeepCharcoal,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                        
                        Card(
                            colors = CardDefaults.cardColors(containerColor = YellowLightAccent),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.5.dp, YellowSlightBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("本月打卡字数", color = TextSecondaryGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$monthWords 字",
                                    color = if (monthWords > 0) Color(0xFFE65100) else TextDeepCharcoal,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Weekday headers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val weekdays = listOf("日", "一", "二", "三", "四", "五", "六")
                        weekdays.forEach { dayName ->
                            Text(
                                text = dayName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondaryGray,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Days grid math
                    val calTemp = remember {
                        java.util.Calendar.getInstance().apply {
                            set(java.util.Calendar.YEAR, todayYear)
                            set(java.util.Calendar.MONTH, todayMonth)
                            set(java.util.Calendar.DAY_OF_MONTH, 1)
                        }
                    }
                    val firstDayDayOfWeek = calTemp.get(java.util.Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon...
                    val daysInThisMonth = calTemp.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
                    
                    val initialOffset = firstDayDayOfWeek - 1
                    val daysGrid = (1..6).flatMap { row ->
                        (1..7).map { col ->
                            val cellIndex = (row - 1) * 7 + col
                            val dayNumber = cellIndex - initialOffset
                            if (dayNumber in 1..daysInThisMonth) dayNumber else null
                        }
                    }
                    
                    val chunkedWeeks = daysGrid.chunked(7)
                    chunkedWeeks.forEach { week ->
                        if (week.any { it != null }) {
                            Row(
                                modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                week.forEach { dayNum ->
                                    if (dayNum == null) {
                                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val cellDateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", todayYear, todayMonth + 1, dayNum)
                                        val punchRecord = punchInRecords.find { it.dateStr == cellDateStr }
                                        val typedWords = punchRecord?.wordCount ?: 0
                                        val isTodayCell = dayNum == todayDay
                                        
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .padding(3.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    when {
                                                        typedWords > 0 -> YellowPrimary.copy(alpha = 0.25f)
                                                        isTodayCell -> YellowLightAccent
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .border(
                                                    width = if (isTodayCell || typedWords > 0) 1.dp else 0.5.dp,
                                                    color = when {
                                                        typedWords > 0 -> YellowPrimary
                                                        isTodayCell -> YellowPrimary
                                                        else -> YellowSlightBorder.copy(alpha = 0.3f)
                                                    },
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    showPunchInDialogForDay = cellDateStr
                                                    punchInWordsInput = if (typedWords > 0) typedWords.toString() else "1000"
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    color = when {
                                                        typedWords > 0 -> Color(0xFFE65100)
                                                        isTodayCell -> YellowPrimary
                                                        else -> TextDeepCharcoal
                                                    },
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isTodayCell || typedWords > 0) FontWeight.Bold else FontWeight.Normal
                                                )
                                                if (typedWords > 0) {
                                                    Text(
                                                        text = if (typedWords >= 1000) "${typedWords / 1000}k" else "$typedWords",
                                                        color = Color(0xFFE65100),
                                                        fontSize = 7.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "💡 提示：轻点任何日期可直接补记/修改当天或历史的码字数；码字时系统将自动实时帮您点亮今天打卡！",
                        fontSize = 10.sp,
                        color = TextSecondaryGray.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3. AI configuration Button (Popup dialog center)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SolidWhite),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAIConfigDialog = true }
                    .border(1.dp, YellowSlightBorder, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(YellowLightAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "AI",
                            tint = YellowPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🤖 大语言模型 (AI 伴写) 配给中心",
                            fontWeight = FontWeight.Bold,
                            color = TextDeepCharcoal,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "当前启用: ${activeConfig?.configName ?: "本地免费极速分发（默认）"}",
                            color = TextSecondaryGray,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    
                    Button(
                        onClick = { showAIConfigDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YellowPrimary,
                            contentColor = TextDeepCharcoal
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("配置", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. TXT / ZIP Exports backup (Integrated from SyncAndExportTab)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SolidWhite),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, YellowSlightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("📦 备份打包与作品导出 (ZIP / MD)", fontWeight = FontWeight.Bold, color = TextDeepCharcoal, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("极速将全本卷章结构转化并在本地生成ZIP包，附带脑图Markdown文件，方便任意第三方阅读器导入。", fontSize = 11.sp, color = TextSecondaryGray)
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.performExportAll() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YellowPrimary,
                            contentColor = TextDeepCharcoal
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "ZIP")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("一键全本分卷压缩打包", fontWeight = FontWeight.Bold)
                    }
                    
                    activeZipFile?.let { file ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = YellowLightAccent),
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(0.5.dp, YellowSlightBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("文件名: ${file.name}", fontSize = 12.sp, color = TextDeepCharcoal, fontWeight = FontWeight.Bold)
                                    Text("大小: ${file.length() / 1024} KB", fontSize = 10.sp, color = TextSecondaryGray)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = {
                                            try {
                                                val uri: Uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    file
                                                )
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "application/zip"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "发送写作中心备份 ZIP"))
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "启动系统分享失败", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "Share", tint = YellowPrimary)
                                    }
                                    IconButton(onClick = { viewModel.clearExportFile() }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Clear", tint = Color.Red.copy(alpha = 0.8f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Cloud backup Sync
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SolidWhite),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, YellowSlightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("☁️ 智能云端多机校准同步", fontWeight = FontWeight.Bold, color = TextDeepCharcoal, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("云同步会将您创作的所有人设、设定、大纲脑图及分卷章节打包传送，并在断网时无感使用本地落盘防丢。", fontSize = 11.sp, color = TextSecondaryGray)
                    
                    if (syncProgress != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(progress = { syncProgress ?: 0f }, modifier = Modifier.fillMaxWidth(), color = YellowPrimary)
                    }
                    
                    if (!aiLogs.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = aiLogs ?: "", color = YellowPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.triggerCloudSyncManual(isUpload = true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = YellowPrimary,
                                contentColor = TextDeepCharcoal
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = "Upload", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("上传备份", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Button(
                            onClick = { viewModel.triggerCloudSyncManual(isUpload = false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = YellowLightAccent,
                                contentColor = TextDeepCharcoal
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, YellowSlightBorder)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = "Download", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("校准拉取", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // A. Dialog: Manual Punch-In / Editing Record
    showPunchInDialogForDay?.let { selectedDate ->
        AlertDialog(
            onDismissRequest = { showPunchInDialogForDay = null },
            title = { Text("补记/调整字数 (打卡于 $selectedDate)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDeepCharcoal) },
            text = {
                Column {
                    Text("输入该日期已写的总打卡字数（系统会立即同步更新至打卡历与月度、年度总计数）：", fontSize = 12.sp, color = TextSecondaryGray)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = punchInWordsInput,
                        onValueChange = { punchInWordsInput = it },
                        label = { Text("码字总字数 (如: 3000)") },
                        textStyle = TextStyle(color = TextDeepCharcoal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = YellowPrimary,
                            unfocusedBorderColor = YellowSlightBorder,
                            focusedLabelColor = YellowPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val count = punchInWordsInput.toIntOrNull() ?: 1000
                        viewModel.insertManualPunchIn(activeUser?.id ?: 0, selectedDate, count)
                        showPunchInDialogForDay = null
                        Toast.makeText(context, "打卡数据更新成功！", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YellowPrimary,
                        contentColor = TextDeepCharcoal
                    )
                ) {
                    Text("确认点亮", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPunchInDialogForDay = null }) {
                    Text("取消", color = TextSecondaryGray)
                }
            },
            containerColor = SolidWhite
        )
    }

    // B. Dialog: AI伴写配置中心 Popup (改成按键弹出配置列表)
    if (showAIConfigDialog) {
        AlertDialog(
            onDismissRequest = { showAIConfigDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🤖 AI 伴写配置中心（多模型支持）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDeepCharcoal)
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Manual form
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = YellowLightAccent),
                            border = BorderStroke(0.5.dp, YellowSlightBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("✍️ 新增自定义配给：", fontWeight = FontWeight.Bold, color = TextDeepCharcoal, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = { Text("配置名 (如: GPT-4 高级人设)") },
                                    textStyle = TextStyle(color = TextDeepCharcoal),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = YellowPrimary,
                                        unfocusedBorderColor = YellowSlightBorder,
                                        focusedLabelColor = YellowPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = url,
                                    onValueChange = { url = it },
                                    label = { Text("Base URL (为空则默认使用Google API)") },
                                    placeholder = { Text("https://generativelanguage.googleapis.com/") },
                                    textStyle = TextStyle(color = TextDeepCharcoal),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = YellowPrimary,
                                        unfocusedBorderColor = YellowSlightBorder,
                                        focusedLabelColor = YellowPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = key,
                                    onValueChange = { key = it },
                                    label = { Text("API Key") },
                                    textStyle = TextStyle(color = TextDeepCharcoal),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = YellowPrimary,
                                        unfocusedBorderColor = YellowSlightBorder,
                                        focusedLabelColor = YellowPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = modelName,
                                    onValueChange = { modelName = it },
                                    placeholder = { Text("gemini-3.5-flash") },
                                    label = { Text("模型名称 (如: gemini-3.5-flash)") },
                                    textStyle = TextStyle(color = TextDeepCharcoal),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = YellowPrimary,
                                        unfocusedBorderColor = YellowSlightBorder,
                                        focusedLabelColor = YellowPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        if (name.isNotBlank() && key.isNotBlank()) {
                                            viewModel.addAIConfig(
                                                name = name,
                                                baseUrl = url,
                                                apiKey = key,
                                                model = modelName.ifBlank { "gemini-3.5-flash" },
                                                temp = 0.7f,
                                                maxTokens = 2048
                                            )
                                            name = ""
                                            url = ""
                                            key = ""
                                            modelName = ""
                                            Toast.makeText(context, "成功追加大模型配置！", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "配置名称和Key不能为空", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = YellowPrimary,
                                        contentColor = TextDeepCharcoal
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("保存并连通", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    
                    // Config list title
                    item {
                        Text("🎚️ 当前可用大模型配置列表:", fontWeight = FontWeight.Bold, color = TextDeepCharcoal, fontSize = 12.sp)
                    }
                    
                    if (configsList.isEmpty()) {
                        item {
                            Text("暂无自定义配置，连接默认公共中转。", color = TextSecondaryGray, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                    } else {
                        items(configsList) { cfg ->
                            val isActive = activeConfig?.id == cfg.id
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isActive) YellowLightAccent else SolidWhite
                                ),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isActive) YellowPrimary else YellowSlightBorder.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cfg.configName, fontWeight = FontWeight.Bold, color = TextDeepCharcoal, fontSize = 12.sp)
                                            Text("模型: ${cfg.modelName}", color = TextSecondaryGray, fontSize = 10.sp)
                                        }
                                        
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(
                                                selected = isActive,
                                                onClick = { viewModel.selectAIConfig(cfg.id) },
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = YellowPrimary,
                                                    unselectedColor = YellowSlightBorder
                                                )
                                            )
                                            Text("启用", fontSize = 10.sp, color = TextDeepCharcoal, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    isTestInProgress = true
                                                    val res = com.example.network.GeminiManager.testConnection(cfg)
                                                    isTestInProgress = false
                                                    res.onSuccess {
                                                        Toast.makeText(context, "API 连接测试正常！模型准备就绪。", Toast.LENGTH_LONG).show()
                                                    }.onFailure {
                                                        Toast.makeText(context, "连接异常: ${it.message}", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(4.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = YellowPrimary,
                                                contentColor = TextDeepCharcoal
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("测试API连通", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        
                                        IconButton(
                                            onClick = { viewModel.deleteAIConfig(cfg) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAIConfigDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YellowPrimary,
                        contentColor = TextDeepCharcoal
                    )
                ) {
                    Text("我配置好了", fontWeight = FontWeight.Bold)
                }
            },
            containerColor = SolidWhite
        )
    }
}
