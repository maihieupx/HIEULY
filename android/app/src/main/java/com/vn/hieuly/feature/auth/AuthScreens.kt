package com.vn.hieuly.feature.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.BuildConfig
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.auth.GoogleAuthHelper
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun AuthScreen(
    onAuthenticated: (UserProfile, CoupleInfo?) -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDemoForm by remember { mutableStateOf(false) }
    var demoEmail by remember { mutableStateOf("hieu@hieuly.app") }
    var demoName by remember { mutableStateOf("Nguyễn Minh Hiếu") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF7B6CCB), Color(0xFFF472B6))),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "HIEULY",
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary,
            letterSpacing = 3.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Không gian riêng chỉ dành cho 2 người",
            fontSize = 15.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))

        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            tintAlpha = 0.68f,
            useShader = true
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Đăng nhập bằng Google",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Mỗi tài khoản Google cá nhân chỉ tạo duy nhất 1 hồ sơ để đảm bảo an toàn và chỉ 2 người liên kết được với nhau.",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = {
                        scope.launch {
                            loading = true
                            error = null
                            val tokenRes = GoogleAuthHelper.requestGoogleIdToken(context)
                            tokenRes.onSuccess { idToken ->
                                val authRes = container.api.loginWithGoogle(idToken)
                                authRes.onSuccess { resp ->
                                    container.sessionStore.saveAuth(resp.token, resp.user, resp.couple)
                                    onAuthenticated(resp.user, resp.couple)
                                }.onFailure { err ->
                                    error = err.message
                                }
                            }.onFailure { err ->
                                error = err.message
                            }
                            loading = false
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Tiếp tục với Google", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }

                if (BuildConfig.ALLOW_DEMO_AUTH) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { showDemoForm = !showDemoForm }) {
                        Text(
                            if (showDemoForm) "Ẩn đăng nhập thử nghiệm" else "Dùng tài khoản thử nghiệm (Dev)",
                            color = palette.accent,
                            fontSize = 13.sp
                        )
                    }
                    if (showDemoForm) {
                        OutlinedTextField(
                            value = demoEmail,
                            onValueChange = { demoEmail = it },
                            label = { Text("Email thử nghiệm") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.stroke
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = demoName,
                            onValueChange = { demoName = it },
                            label = { Text("Họ và tên") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.stroke
                            )
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    loading = true
                                    error = null
                                    val res = container.api.loginDemo(demoEmail, demoName)
                                    res.onSuccess { resp ->
                                        container.sessionStore.saveAuth(resp.token, resp.user, resp.couple)
                                        onAuthenticated(resp.user, resp.couple)
                                    }.onFailure { error = it.message }
                                    loading = false
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text("Đăng nhập Dev (Online)")
                        }
                    }
                }

                if (error != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = error!!,
                        color = palette.danger,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun CouplePairingScreen(
    user: UserProfile,
    existingCouple: CoupleInfo?,
    onPaired: (UserProfile, CoupleInfo) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf(user.fullName) }
    var nickname by remember { mutableStateOf(user.nickname) }
    var gender by remember { mutableStateOf(user.gender) }
    var myCoupleNick by remember { mutableStateOf(user.nickname.ifBlank { user.fullName }) }
    var loveStartDate by remember { mutableStateOf(existingCouple?.loveStartDate ?: LocalDate.now().toString()) }
    var joinCode by remember { mutableStateOf("") }
    var createdCouple by remember { mutableStateOf(existingCouple) }
    var loading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Hồ sơ & Ghép đôi 2 người",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Mã liên kết gồm 6 chữ cái & số. Đủ 2 người phòng sẽ tự khóa cứng.",
            fontSize = 13.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))

        // Step 1: Profile Info
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), tintAlpha = 0.72f) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Thông tin cá nhân", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Họ và tên *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Biệt danh (nếu có)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Giới tính (chỉ bạn nữ nhập ngày đến tháng & triệu chứng)", fontSize = 12.sp, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = gender == "female",
                            onClick = { gender = "female" },
                            label = { Text("Nữ") }
                        )
                        FilterChip(
                            selected = gender == "male",
                            onClick = { gender = "male" },
                            label = { Text("Nam") }
                        )
                    }
                }
                OutlinedTextField(
                    value = myCoupleNick,
                    onValueChange = { myCoupleNick = it },
                    label = { Text("Biệt danh với người yêu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = loveStartDate,
                    onValueChange = { loveStartDate = it },
                    label = { Text("Ngày bắt đầu yêu (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Step 2: Create or Join 6-char code
        if (createdCouple != null && !createdCouple!!.isLocked) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), tintAlpha = 0.78f, useShader = true) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = palette.accent)
                    Spacer(Modifier.height(6.dp))
                    Text("Mã liên kết riêng của bạn", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = createdCouple!!.inviteCode,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 8.sp,
                        color = palette.accent
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Gửi mã này cho người yêu để ghép đôi. Khi người ấy nhập xong, phòng sẽ khóa lại.",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("HIEULY", createdCouple!!.inviteCode))
                            statusMsg = "Đã sao chép mã ${createdCouple!!.inviteCode}"
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sao chép")
                        }
                        Button(
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Liên kết HIEULY với mình nhé! Mã 6 ký tự: ${createdCouple!!.inviteCode}")
                                }
                                context.startActivity(Intent.createChooser(send, "Gửi mã liên kết"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gửi mã")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = {
                        scope.launch {
                            loading = true
                            val res = container.api.getCouple()
                            res.onSuccess { c ->
                                if (c != null) {
                                    createdCouple = c
                                    container.sessionStore.saveCouple(c)
                                    if (c.isLocked) {
                                        onPaired(user.copy(fullName = fullName, nickname = nickname, coupleId = c.id), c)
                                    } else {
                                        statusMsg = "Vẫn đang chờ người yêu nhập mã..."
                                    }
                                }
                            }.onFailure { statusMsg = it.message }
                            loading = false
                        }
                    }) {
                        Text("Kiểm tra đã liên kết chưa", color = palette.accent)
                    }
                    TextButton(onClick = {
                        scope.launch {
                            val updatedUser = user.copy(fullName = fullName, nickname = nickname, gender = gender, coupleId = createdCouple!!.id)
                            container.api.updateMe(fullName, nickname, gender)
                            container.sessionStore.saveUser(updatedUser)
                            onPaired(updatedUser, createdCouple!!)
                        }
                    }) {
                        Text("Vào app trước trong lúc chờ người yêu", color = palette.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        } else {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), tintAlpha = 0.72f) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Tạo mã mới hoặc nhập mã từ người yêu", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Button(
                        onClick = {
                            scope.launch {
                                loading = true
                                statusMsg = null
                                container.api.updateMe(fullName, nickname, gender)
                                val res = container.api.createCouple(loveStartDate, myCoupleNick)
                                res.onSuccess { c ->
                                    if (c != null) {
                                        createdCouple = c
                                        container.sessionStore.saveCouple(c)
                                    }
                                }.onFailure { statusMsg = it.message }
                                loading = false
                            }
                        },
                        enabled = !loading && fullName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text("Tạo mã 6 ký tự mới", fontWeight = FontWeight.Bold)
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("— HOẶC —", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = palette.textSecondary, fontSize = 12.sp)

                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(6) },
                        label = { Text("Nhập mã 6 ký tự của người yêu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                loading = true
                                statusMsg = null
                                container.api.updateMe(fullName, nickname, gender)
                                val res = container.api.joinCouple(joinCode, myCoupleNick)
                                res.onSuccess { c ->
                                    if (c != null) {
                                        val updatedUser = user.copy(fullName = fullName, nickname = nickname, gender = gender, coupleId = c.id)
                                        container.sessionStore.saveUser(updatedUser)
                                        container.sessionStore.saveCouple(c)
                                        onPaired(updatedUser, c)
                                    }
                                }.onFailure { err ->
                                    // Verify if join actually succeeded on server despite a transient timeout
                                    val check = container.api.getMe().getOrNull()
                                    val joinedCouple = check?.couple
                                    if (joinedCouple != null) {
                                        container.sessionStore.saveUser(check.user)
                                        container.sessionStore.saveCouple(joinedCouple)
                                        onPaired(check.user, joinedCouple)
                                    } else {
                                        statusMsg = err.message
                                    }
                                }
                                loading = false
                            }
                        },
                        enabled = !loading && joinCode.length == 6 && fullName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Liên kết ngay", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (statusMsg != null) {
            Spacer(Modifier.height(10.dp))
            Text(statusMsg!!, color = palette.accent, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onSignOut) {
            Text("Đăng xuất", color = palette.textSecondary)
        }
    }
}
