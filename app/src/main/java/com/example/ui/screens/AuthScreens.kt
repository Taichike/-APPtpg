package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.WriterViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: WriterViewModel,
    onAuthSuccess: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val isAuthenticating by viewModel.isAuthenticating.collectAsState()

    var activeTab by remember { mutableStateOf("LOGIN") } // LOGIN | REGISTER | FORGOT

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            onAuthSuccess()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperWhiteBg),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = SolidWhite
            ),
            border = androidx.compose.foundation.BorderStroke(2.dp, YellowSlightBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                // Header Brand Logo
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(YellowPrimary, Color(0xFFFFB300))
                            ),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "写作助手 Pro",
                        tint = TextDeepCharcoal,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "写作助手 Pro",
                    fontWeight = FontWeight.Bold,
                    fontSize = 25.sp,
                    color = TextDeepCharcoal
                )

                Text(
                    text = "一站式智能大纲、小说创作与云备份中心",
                    fontSize = 12.sp,
                    color = TextSecondaryGray,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Error Display Bar
                if (authError != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFEBEE)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF9A9A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = authError ?: "",
                            color = Color(0xFFC62828),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Authentication Input Panels
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("邮箱账号 (Email)") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Email", tint = TextSecondaryGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextDeepCharcoal,
                        unfocusedTextColor = TextDeepCharcoal,
                        focusedLabelColor = YellowPrimary,
                        unfocusedLabelColor = TextSecondaryGray,
                        focusedBorderColor = YellowPrimary,
                        unfocusedBorderColor = YellowSlightBorder,
                        cursorColor = YellowPrimary
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true
                )

                if (activeTab == "REGISTER") {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("创作者笔名 (Nickname)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Nickname", tint = TextSecondaryGray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextDeepCharcoal,
                            unfocusedTextColor = TextDeepCharcoal,
                            focusedLabelColor = YellowPrimary,
                            unfocusedLabelColor = TextSecondaryGray,
                            focusedBorderColor = YellowPrimary,
                            unfocusedBorderColor = YellowSlightBorder,
                            cursorColor = YellowPrimary
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                if (activeTab != "FORGOT") {
                     Spacer(modifier = Modifier.height(12.dp))
                     OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("登录密码") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Password", tint = TextSecondaryGray) },
                        trailingIcon = {
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Password visibility toggler",
                                    tint = TextSecondaryGray
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextDeepCharcoal,
                            unfocusedTextColor = TextDeepCharcoal,
                            focusedLabelColor = YellowPrimary,
                            unfocusedLabelColor = TextSecondaryGray,
                            focusedBorderColor = YellowPrimary,
                            unfocusedBorderColor = YellowSlightBorder,
                            cursorColor = YellowPrimary
                        ),
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                if (activeTab == "REGISTER" || activeTab == "FORGOT") {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text(if (activeTab == "REGISTER") "确认登录密码" else "重置新密码") },
                        leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = "Confirm password", tint = TextSecondaryGray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextDeepCharcoal,
                            unfocusedTextColor = TextDeepCharcoal,
                            focusedLabelColor = YellowPrimary,
                            unfocusedLabelColor = TextSecondaryGray,
                            focusedBorderColor = YellowPrimary,
                            unfocusedBorderColor = YellowSlightBorder,
                            cursorColor = YellowPrimary
                        ),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Primary trigger button
                Button(
                    onClick = {
                        if (isAuthenticating) return@Button
                        when (activeTab) {
                            "LOGIN" -> {
                                viewModel.login(email, password)
                            }
                            "REGISTER" -> {
                                if (password != confirmPassword) {
                                    return@Button
                                }
                                viewModel.register(email, password, nickname)
                            }
                            "FORGOT" -> {
                                viewModel.recoverPassword(email, confirmPassword)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YellowPrimary,
                        contentColor = TextDeepCharcoal
                    )
                ) {
                    if (isAuthenticating) {
                        CircularProgressIndicator(color = TextDeepCharcoal, modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            text = when (activeTab) {
                                "LOGIN" -> "立即登录进入"
                                "REGISTER" -> "极速注册创作者账号"
                                "FORGOT" -> "安全重置并更新密码"
                                else -> "提交"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextDeepCharcoal
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Toggle tabs controls
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (activeTab != "LOGIN") {
                        TextButton(onClick = { activeTab = "LOGIN" }) {
                            Text("返回登录", color = YellowPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        TextButton(onClick = { activeTab = "FORGOT" }) {
                            Text("忘记密码？", color = TextSecondaryGray, fontSize = 13.sp)
                        }
                    }

                    if (activeTab != "REGISTER") {
                        TextButton(onClick = { activeTab = "REGISTER" }) {
                            Text("注册新账号", color = YellowPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // One tap fast guest login access for user verification
                Button(
                    onClick = {
                        email = "demo_writer@aistudio.com"
                        password = "demo_password"
                        nickname = "灵感飞扬其主"
                        viewModel.login(email, password)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YellowLightAccent,
                        contentColor = TextDeepCharcoal
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, YellowSlightBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("💡 一键免密快速体验系统功能", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDeepCharcoal)
                }
            }
        }
    }
}
