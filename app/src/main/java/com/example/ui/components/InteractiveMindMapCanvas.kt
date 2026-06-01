package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WorldviewNode
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveMindMapCanvas(
    nodes: List<WorldviewNode>,
    mapType: String,
    onNodeDragged: (id: String, newX: Float, newY: Float) -> Unit,
    onNodeCreated: (WorldviewNode) -> Unit,
    onNodeUpdated: (WorldviewNode) -> Unit,
    onNodeDeleted: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedNodeForEdit by remember { mutableStateOf<WorldviewNode?>(null) }
    var activeNodeIdForConnecting by remember { mutableStateOf<String?>(null) }

    // Canvas panning offset
    var panOffsetX by remember { mutableStateOf(0f) }
    var panOffsetY by remember { mutableStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E24)) // Modern cozy slate dark background
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        // Add node on double tap
                        val nodeX = offset.x - panOffsetX - 80f
                        val nodeY = offset.y - panOffsetY - 40f
                        val defaultLabel = when (mapType) {
                            "OUTLINE" -> "全新剧情大纲"
                            "CHARACTER" -> "全新人物设定"
                            "SECT" -> "全新势力组织"
                            "WORLDVIEW" -> "全新设定大陆"
                            "TIMELINE" -> "时间线新事件"
                            else -> "全新设定节点"
                        }
                        val newNode = WorldviewNode(
                            id = UUID.randomUUID().toString(),
                            projectId = if (nodes.isNotEmpty()) nodes.first().projectId else 0L,
                            mapType = mapType,
                            label = defaultLabel,
                            detail = "双击添加节点，点击即可修改详细简介",
                            x = nodeX,
                            y = nodeY
                        )
                        onNodeCreated(newNode)
                    },
                    onTap = {
                        // Deselect editing states
                        selectedNodeForEdit = null
                        activeNodeIdForConnecting = null
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    panOffsetX += dragAmount.x
                    panOffsetY += dragAmount.y
                }
            }
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        // 1. Connection lines layer
        Canvas(modifier = Modifier.fillMaxSize()) {
            nodes.forEach { node ->
                val parent = nodes.find { it.id == node.parentId }
                if (parent != null) {
                    val pX = parent.x + panOffsetX + 120f
                    val pY = parent.y + panOffsetY + 45f
                    val cX = node.x + panOffsetX + 120f
                    val cY = node.y + panOffsetY + 45f

                    // Color of lines: depending on map type
                    val color = when (mapType) {
                        "CHARACTER" -> Color(0xFFEFB8C8) // Delicate relationship pink
                        "SECT" -> Color(0xFFCCC2DC) // Cold metallic Alliance line
                        "TIMELINE" -> Color(0xFFD0BCFF) // Purple time axis line
                        else -> Color(0xFF6650A4) // Main plot violet
                    }

                    // Draw curved connector line
                    val path = Path().apply {
                        moveTo(pX, pY)
                        cubicTo((pX + cX) / 2, pY, (pX + cX) / 2, cY, cX, cY)
                    }
                    drawPath(
                        path = path,
                        color = color.copy(alpha = 0.7f),
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // Draw arrowhead near child node
                    drawCircle(
                        color = color,
                        radius = 6.dp.toPx(),
                        center = Offset(cX, cY)
                    )
                }
            }
        }

        // Help Instructions
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            Column {
                Text(
                    text = "💡 绘图区手势说明",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• 双击任意空白区：创建全新设定节点\n• 单手拖转空白区：平移查看完整画布\n• 拖拽任意标签卡：调整其在脑图中的位置\n• 轻点标签卡：修改标题/详情/指定父子连线",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                )
            }
        }

        // 2. Nodes layer (Render each nodes cards dynamically)
        nodes.forEach { node ->
            val finalX = node.x + panOffsetX
            val finalY = node.y + panOffsetY

            // Base node coloring theme options
            val themeColor = when {
                node.colorHex == "red" -> Color(0xFFE57373)
                node.colorHex == "blue" -> Color(0xFF64B5F6)
                node.colorHex == "green" -> Color(0xFF81C784)
                node.colorHex == "orange" -> Color(0xFFFFB74D)
                else -> Color(0xFF6200EE) // Lavender Purple default
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF2E2E38)
                ),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .offset { IntOffset(finalX.roundToInt(), finalY.roundToInt()) }
                    .width(220.dp)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onNodeDragged(node.id, node.x + dragAmount.x, node.y + dragAmount.y)
                            }
                        )
                    }
                    .border(
                        width = if (selectedNodeForEdit?.id == node.id) 2.dp else 1.dp,
                        color = if (selectedNodeForEdit?.id == node.id) Color.White else themeColor.copy(
                            alpha = 0.5f
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        selectedNodeForEdit = node
                    }
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = themeColor.copy(alpha = 0.2f),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Text(
                                text = when (mapType) {
                                    "OUTLINE" -> "剧情"
                                    "CHARACTER" -> "人物"
                                    "SECT" -> "势力"
                                    "WORLDVIEW" -> "地理"
                                    "TIMELINE" -> "事件"
                                    else -> "设定"
                                },
                                color = themeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        // Connect logic visual aid
                        if (activeNodeIdForConnecting == node.id) {
                            Text(
                                text = "连接源",
                                color = Color.Red,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = node.label,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (node.detail.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = node.detail,
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            maxLines = 2
                        )
                    }

                    // Showing connection parent visual representation
                    nodes.find { it.id == node.parentId }?.let { parent ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "↩ 归宿: ${parent.label}",
                            color = themeColor.copy(alpha = 0.8f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // 3. Node edit config popup dialog
        selectedNodeForEdit?.let { targetNode ->
            AlertDialog(
                onDismissRequest = { selectedNodeForEdit = null },
                title = { Text(text = "编辑设定属性", fontWeight = FontWeight.Bold) },
                text = {
                    var editLabel by remember { mutableStateOf(targetNode.label) }
                    var editDetail by remember { mutableStateOf(targetNode.detail) }
                    var parentNodeId by remember { mutableStateOf(targetNode.parentId) }
                    var editColor by remember { mutableStateOf(targetNode.colorHex ?: "") }

                    Column {
                        OutlinedTextField(
                            value = editLabel,
                            onValueChange = { editLabel = it },
                            label = { Text("节点名称") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editDetail,
                            onValueChange = { editDetail = it },
                            label = { Text("详细备注内容") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Color theme choice
                        Text(text = "卡片主题颜色:", fontSize = 12.sp, color = Color.Gray)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            listOf(
                                "" to Color(0xFF6200EE),
                                "red" to Color(0xFFE57373),
                                "blue" to Color(0xFF64B5F6),
                                "green" to Color(0xFF81C784),
                                "orange" to Color(0xFFFFB74D)
                            ).forEach { (colorKey, colorVal) ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(colorVal, RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (editColor == colorKey) 2.dp else 0.dp,
                                            color = Color.White,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { editColor = colorKey }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        // Connect to parent selector dropdown
                        Text(text = "关联关系指引: ", fontSize = 12.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))

                        // Simplistic list select behavior for connections without huge dropdown hurdles
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .border(1.dp, Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        ) {
                            val availableParents = nodes.filter { it.id != targetNode.id }
                            if (availableParents.isEmpty()) {
                                Text(
                                    "当前无其他节点可供连接",
                                    color = Color.Gray,
                                    fontSize = 12.sp,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    item {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { parentNodeId = null }
                                                .padding(8.dp)
                                        ) {
                                            RadioButton(selected = parentNodeId == null, onClick = { parentNodeId = null })
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("独立节点（不连接）", fontSize = 12.sp)
                                        }
                                    }
                                    items(availableParents.size) { index ->
                                        val parentItem = availableParents[index]
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { parentNodeId = parentItem.id }
                                                .padding(8.dp)
                                        ) {
                                            RadioButton(selected = parentNodeId == parentItem.id, onClick = { parentNodeId = parentItem.id })
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(parentItem.label, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    onNodeDeleted(targetNode.id)
                                    selectedNodeForEdit = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("删除", fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    val updatedNode = targetNode.copy(
                                        label = editLabel.ifBlank { "未命名" },
                                        detail = editDetail,
                                        parentId = parentNodeId,
                                        colorHex = editColor.ifEmpty { null }
                                    )
                                    onNodeUpdated(updatedNode)
                                    selectedNodeForEdit = null
                                }
                            ) {
                                Icon(Icons.Default.Save, contentDescription = "保存", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("保存设定", fontSize = 12.sp)
                            }
                        }
                    }
                },
                confirmButton = {}
            )
        }
    }
}
