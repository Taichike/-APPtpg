package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Chapter
import com.example.ui.viewmodel.WriterViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: WriterViewModel,
    onBack: () -> Unit
) {
    val activeChapter by viewModel.selectedChapter.collectAsState()
    val text by viewModel.editorText.collectAsState()

    val nightMode by viewModel.isNightMode.collectAsState()
    val fontSize by viewModel.editorFontSize.collectAsState()
    val autoSave by viewModel.autoSaveEnabled.collectAsState()

    val aiGenerating by viewModel.aiIsGenerating.collectAsState()
    val aiLogs by viewModel.aiOperationLogs.collectAsState()

    var showAISheet by remember { mutableStateOf(false) }
    var aiOutputPreview by remember { mutableStateOf("") }
    var userPromptTemplate by remember { mutableStateOf("") }

    // Visual preferences mapping
    val editorBackground = if (nightMode) Color(0xFF16161A) else Color(0xFFF7F2E8) // Soft cream paper vs slate
    val editorTextColor = if (nightMode) Color(0xFFDFDFE5) else Color(0xFF2E2D2B)
    val dividerColor = if (nightMode) Color(0xFF2C2C35) else Color(0xFFDFD9CE)

    if (activeChapter == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(editorBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = "请先选择章节",
                    tint = Color.Gray,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("暂无打开的章节", color = Color.Gray)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) {
                    Text("返回目录")
                }
            }
        }
        return
    }

    val currentChapter = activeChapter!!

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = currentChapter.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = editorTextColor
                        )
                        Text(
                            text = "自动保存: ${if (autoSave) "开启" else "关闭"} | 字数: ${text.length}字",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.saveActiveChapterImmediately()
                        onBack()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = editorTextColor)
                    }
                },
                actions = {
                    // Lock state toggle
                    IconButton(onClick = { viewModel.toggleChapterLock(currentChapter) }) {
                        Icon(
                            imageVector = if (currentChapter.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Lock toggler",
                            tint = if (currentChapter.isLocked) Color(0xFFE57373) else editorTextColor
                        )
                    }

                    // Theme and FontSize fast controls
                    IconButton(onClick = { viewModel.isNightMode.value = !nightMode }) {
                        Icon(
                            imageVector = if (nightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "切换日夜主题",
                            tint = editorTextColor
                        )
                    }

                    IconButton(onClick = { viewModel.editorFontSize.value = (fontSize - 1).coerceAtLeast(12f) }) {
                        Icon(Icons.Default.Remove, contentDescription = "缩小字号", tint = editorTextColor)
                    }
                    IconButton(onClick = { viewModel.editorFontSize.value = (fontSize + 1).coerceAtMost(32f) }) {
                        Icon(Icons.Default.Add, contentDescription = "放大字号", tint = editorTextColor)
                    }

                    // Save manually button
                    IconButton(onClick = { viewModel.saveActiveChapterImmediately() }) {
                        Icon(Icons.Default.Save, contentDescription = "保存当前章节", tint = Color(0xFF00C853))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = editorBackground,
                    titleContentColor = editorTextColor
                )
            )
        },
        bottomBar = {
            // Typing custom action shelf
            Surface(
                color = editorBackground,
                tonalElevation = 4.dp,
                modifier = Modifier.imePadding()
            ) {
                Column {
                    HorizontalDivider(color = dividerColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Formatting tools
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { viewModel.undo() }) {
                                Icon(Icons.Default.Undo, contentDescription = "撤销", tint = editorTextColor)
                            }
                            IconButton(onClick = { viewModel.redo() }) {
                                Icon(Icons.Default.Redo, contentDescription = "重做", tint = editorTextColor)
                            }
                            IconButton(onClick = {
                                val separator = "\n◆ ◆ ◆ ◆ ◆\n"
                                viewModel.updateChapterTextState(text + separator)
                            }) {
                                Icon(Icons.Default.DensityMedium, contentDescription = "插入分隔符", tint = Color.Gray)
                            }
                            IconButton(onClick = {
                                val divider = "\n----------------------------------------\n"
                                viewModel.updateChapterTextState(text + divider)
                            }) {
                                Icon(Icons.Default.Remove, contentDescription = "分界线", tint = Color.Gray)
                            }
                        }

                        // AI action buttons triggers
                        Button(
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = YellowPrimary,
                                contentColor = TextDeepCharcoal
                            ),
                            onClick = {
                                showAISheet = true
                                aiOutputPreview = ""
                            }
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI写作", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI 辅稿", fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(editorBackground)
                .padding(16.dp)
        ) {
            // Document Stats Info banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "估算阅读时长: ${text.length / 320} 分钟",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
                Text(
                    text = "最近修改: ${android.text.format.DateFormat.format("HH:mm", currentChapter.lastEditedTime)}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            HorizontalDivider(color = dividerColor)

            if (currentChapter.isLocked) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = Color.Red)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "本章已被安全锁定保护（防止误删及修改），修改前请轻触右上角锁头图标解锁。",
                            fontSize = 11.sp,
                            color = if (nightMode) Color.White else Color.Black
                        )
                    }
                }
            }

            // Real editor text body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        if (!currentChapter.isLocked) {
                            viewModel.updateChapterTextState(it)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = fontSize.sp,
                        color = editorTextColor,
                        fontFamily = FontFamily.Serif,
                        lineHeight = (fontSize * 1.55).sp
                    ),
                    placeholder = {
                        Text(
                            text = "在这里开启您的宏伟创作，每一句伟大的史诗都起始于首个字符...",
                            fontSize = fontSize.sp,
                            fontFamily = FontFamily.Serif,
                            color = Color.Gray.copy(alpha = 0.6f)
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    readOnly = currentChapter.isLocked
                )
            }
        }
    }

    // AI Auxiliary popups
    if (showAISheet) {
        AlertDialog(
            onDismissRequest = { showAISheet = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = YellowPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("写作助手 AI 伴写中心", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "基于设置中的AI配置，智能辅助生成新文。请选择以下快捷创作模板，或在底端输入自定义Prompt要求：",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Shortcut actions row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = YellowLightAccent, contentColor = TextDeepCharcoal),
                            border = androidx.compose.foundation.BorderStroke(1.dp, YellowSlightBorder),
                            onClick = {
                                viewModel.triggerAIService("AUTOSUGGEST") { result ->
                                    aiOutputPreview = result
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Text("🔮 智能续写", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = YellowLightAccent, contentColor = TextDeepCharcoal),
                            border = androidx.compose.foundation.BorderStroke(1.dp, YellowSlightBorder),
                            onClick = {
                                viewModel.triggerAIService("REWRITE") { result ->
                                    aiOutputPreview = result
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Text("✨ 文学润色", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = YellowLightAccent, contentColor = TextDeepCharcoal),
                            border = androidx.compose.foundation.BorderStroke(1.dp, YellowSlightBorder),
                            onClick = {
                                viewModel.triggerAIService("SPELLCHECK") { result ->
                                    aiOutputPreview = result
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Text("✍️ 智能纠错", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = userPromptTemplate,
                        onValueChange = { userPromptTemplate = it },
                        label = { Text("您也可以自定义输入指令 (例如：把环境改写成雨天)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextDeepCharcoal,
                            unfocusedTextColor = TextDeepCharcoal,
                            focusedLabelColor = YellowPrimary,
                            unfocusedLabelColor = TextSecondaryGray,
                            focusedBorderColor = YellowPrimary,
                            unfocusedBorderColor = YellowSlightBorder
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        textStyle = TextStyle(fontSize = 12.sp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (userPromptTemplate.isNotBlank()) {
                                viewModel.triggerAIService("CUSTOM", userPromptTemplate) { result ->
                                    aiOutputPreview = result
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YellowPrimary,
                            contentColor = TextDeepCharcoal
                        ),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("发送自定义指令", fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("AI 生成分析记录:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                            .border(1.dp, Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = aiLogs.ifBlank { "正在等待挑选指令进行生成解析..." },
                            color = TextSecondaryGray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (aiOutputPreview.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("生成结果预览:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFFFDE7), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFFFFF59D), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = aiOutputPreview,
                                color = Color.Black,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Serif
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Actions for applying
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { aiOutputPreview = "" },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("废弃", fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    if (currentChapter.isLocked) {
                                        viewModel.toggleChapterLock(currentChapter)
                                    }
                                    viewModel.updateChapterTextState(text + "\n" + aiOutputPreview)
                                    showAISheet = false
                                    aiOutputPreview = ""
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = YellowPrimary,
                                    contentColor = TextDeepCharcoal
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("一键应用到正文", fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}
