package com.vn.hieuly.feature.extras

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.DailyQuestionResponse
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import kotlinx.coroutines.launch

@Composable
fun DailyQuestionScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val partnerNick = couple.partnerCoupleNickname(user.id)

    var data by remember { mutableStateOf(container.cachedDailyQuestion) }
    var draft by remember { mutableStateOf(container.cachedDailyQuestion?.today?.myAnswer.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            container.api.getDailyQuestion().onSuccess { resp ->
                data = resp
                container.cachedDailyQuestion = resp
                if (draft.isBlank() && resp.today.myAnswer.isNotBlank()) {
                    draft = resp.today.myAnswer
                }
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "daily_question_updated") refresh()
        }
    }

    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HieulyTopBar(title = "Câu hỏi mỗi ngày", onBack = onBack)

        val d = data
        if (d == null) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent)
            }
        } else {
            // Streak pill
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .background(Color(0xFFF97316).copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(18.dp))
                Text("Chuỗi gắn kết: ${d.streak} ngày", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.textPrimary)
            }

            // Today's Question Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                cornerRadius = 26.dp
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Hôm nay • ${d.today.date}", fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                    Text(d.today.questionText, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary, lineHeight = 24.sp)

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text("Câu trả lời của bạn") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !saving && draft.isNotBlank(),
                        onClick = {
                            scope.launch {
                                saving = true
                                feedback = null
                                container.api.answerDailyQuestion(draft.trim())
                                    .onSuccess { resp ->
                                        data = resp
                                        container.cachedDailyQuestion = resp
                                        feedback = if (resp.today.bothAnswered) "Cả hai đã trả lời! Mở khóa thành công ✨"
                                        else "Đã gửi! Chờ $partnerNick trả lời để mở khóa nhé."
                                    }
                                    .onFailure { feedback = it.message }
                                saving = false
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (d.today.myAnswer.isBlank()) "Gửi câu trả lời" else "Cập nhật câu trả lời", fontWeight = FontWeight.Bold)
                    }
                    if (feedback != null) {
                        Text(feedback!!, fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Partner Answer Card (Locked until both respond!)
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                cornerRadius = 24.dp
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (d.today.bothAnswered) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (d.today.bothAnswered) Color(0xFF10B981) else palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Câu trả lời của $partnerNick", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
                    }
                    when {
                        d.today.bothAnswered -> {
                            Text(
                                d.today.partnerAnswer,
                                fontSize = 14.5.sp,
                                color = palette.textPrimary,
                                lineHeight = 21.sp
                            )
                        }
                        d.today.partnerAnswered -> {
                            Text(
                                "$partnerNick đã trả lời rồi! Bạn hãy gửi câu trả lời của mình để mở khóa nhé 💌",
                                fontSize = 13.sp,
                                color = palette.accent
                            )
                        }
                        else -> {
                            Text(
                                "Chờ $partnerNick trả lời câu hỏi hôm nay...",
                                fontSize = 13.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Archive of unlocked Q&As
            if (d.history.isNotEmpty()) {
                Text(
                    "Kỷ niệm các câu hỏi đã mở khóa",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                )
                d.history.forEach { item ->
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        cornerRadius = 20.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.questionDate, fontSize = 11.5.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                            Text(item.questionText, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.textPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text("Mình: ${item.myAnswer}", fontSize = 12.5.sp, color = palette.textSecondary)
                            Text("$partnerNick: ${item.partnerAnswer}", fontSize = 12.5.sp, color = palette.textPrimary)
                        }
                    }
                }
            }
        }
    }
}
