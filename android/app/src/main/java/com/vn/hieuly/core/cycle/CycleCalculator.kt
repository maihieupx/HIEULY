package com.vn.hieuly.core.cycle

import com.vn.hieuly.core.model.CycleLog
import com.vn.hieuly.core.model.CyclePeriod
import com.vn.hieuly.core.model.CycleProfile
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class CyclePhase(val titleVi: String, val colorHex: Long) {
    MENSTRUAL("Ngày đèn đỏ", 0xFFF43F5E),
    FOLLICULAR("Giai đoạn nang trứng", 0xFF8B5CF6),
    FERTILE("Cửa sổ dễ thụ thai", 0xFF10B981),
    OVULATION("Ngày rụng trứng", 0xFF06B6D4),
    LUTEAL("Giai đoạn hoàng thể", 0xFFA78BFA),
    PMS("Tiền kinh nguyệt (PMS)", 0xFFF59E0B),
}

data class PhaseCareGuide(
    val doList: List<String>,
    val dontList: List<String>,
    val foodTips: List<String>,
    val checklistItems: List<String>,
)

data class CyclePrediction(
    val currentDayOfCycle: Int,
    val daysUntilNextPeriod: Int,
    val nextPeriodStart: LocalDate,
    val autoNextPeriodStart: LocalDate,
    val forecastWindowStart: LocalDate,
    val forecastWindowEnd: LocalDate,
    val variationDays: Int,
    val ovulationDay: LocalDate,
    val fertileStart: LocalDate,
    val fertileEnd: LocalDate,
    val pmsStart: LocalDate,
    val phase: CyclePhase,
    val dailyTipForHer: String,
    val partnerCareTip: String,
    val isCurrentlyBleeding: Boolean = false,
    val currentPeriodDay: Int = 0,
    val needsEndPeriodConfirm: Boolean = false,
    val isDueToday: Boolean = false,
    val isLate: Boolean = false,
    val lateDays: Int = 0,
    val isWithinIrregularWindow: Boolean = false,
    val hasManualUpcomingOverride: Boolean = false,
    val regularityLabelVi: String = "Đều đặn",
    val minCycleLen: Int = 28,
    val maxCycleLen: Int = 28,
    val careGuide: PhaseCareGuide = CycleCalculator.careGuideFor(phase),
)

enum class CycleDayKind {
    NORMAL,
    ACTUAL_PERIOD,
    PREDICTED_PERIOD,
    SPOTTING,
    FERTILE,
    OVULATION,
}

object CycleCalculator {

    val EXTERNAL_FACTORS: List<Pair<String, String>> = listOf(
        "😰" to "Stress / Áp lực",
        "🌙" to "Thức khuya / Thiếu ngủ",
        "💊" to "Ốm / Dùng thuốc",
        "✈️" to "Đi xa / Đổi sinh hoạt",
        "🥗" to "Ăn kiêng / Đổi cân nặng",
        "🏃‍♀️" to "Tập luyện nặng",
        "🧊" to "Đồ lạnh / Caffeine",
    )

    fun parseDate(iso: String): LocalDate =
        runCatching { LocalDate.parse(iso.take(10)) }.getOrElse { LocalDate.now().minusDays(10) }

    fun parseDateOrNull(iso: String): LocalDate? =
        if (iso.length < 10) null else runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()

    fun flowLabelVi(flowLevel: Int): String = when (flowLevel) {
        1 -> "Máu báo / Ra chút"
        2 -> "Ra ít"
        3 -> "Vừa"
        4 -> "Nhiều"
        5 -> "Rất nhiều"
        else -> "Không có"
    }

    fun painLabelVi(painLevel: Int): String = when (painLevel) {
        1 -> "Đau nhẹ"
        2 -> "Đau vừa"
        3 -> "Đau nhiều"
        else -> "Không đau"
    }

    fun careGuideFor(phase: CyclePhase): PhaseCareGuide = when (phase) {
        CyclePhase.MENSTRUAL -> PhaseCareGuide(
            doList = listOf(
                "Hỏi thăm nhẹ nhàng, ôm và lắng nghe nhiều hơn",
                "Chủ động phụ việc nặng để người ấy nghỉ ngơi",
                "Nhắc giữ ấm bụng và thay đồ ấm khi ra ngoài"
            ),
            dontList = listOf(
                "Không trêu đùa chuyện cáu gắt hay nhạy cảm",
                "Tránh rủ uống nước lạnh, trà đá, đồ chua cay",
                "Không ép vận động mạnh hoặc thức khuya"
            ),
            foodTips = listOf("Trà gừng mật ong nóng", "Cháo nóng / súp ấm", "Socola đen 70%", "Chuối & sữa hạt ấm", "Thịt bò / rau bina giàu sắt"),
            checklistItems = listOf("Pha trà ấm hoặc mua nước nóng", "Chuẩn bị túi chườm ấm 40–45°C", "Mua đồ ngọt nhỏ người ấy thích", "Nhắn một câu yêu thương")
        )
        CyclePhase.FOLLICULAR -> PhaseCareGuide(
            doList = listOf(
                "Rủ đi dạo, chụp ảnh hoặc thử hoạt động mới",
                "Lên kế hoạch hẹn hò cuối tuần vui vẻ"
            ),
            dontList = listOf(
                "Không bỏ lỡ lúc năng lượng người ấy đang cao nhất"
            ),
            foodTips = listOf("Salad tươi & trái cây", "Sữa chua Hy Lạp", "Sinh tố / hạt dinh dưỡng"),
            checklistItems = listOf("Rủ đi ăn món mới", "Lên lịch buổi hẹn kế tiếp")
        )
        CyclePhase.FERTILE -> PhaseCareGuide(
            doList = listOf(
                "Tinh tế, khen ngợi và dành thời gian chất lượng bên nhau",
                "Cởi mở chia sẻ cảm xúc và kế hoạch chung"
            ),
            dontList = listOf(
                "Không hời hợt hay mải mê điện thoại khi ở cạnh nhau"
            ),
            foodTips = listOf("Đồ ăn thanh mát", "Các loại hạt & quả mọng", "Nước lọc đầy đủ"),
            checklistItems = listOf("Dành lời khen thật lòng", "Sắp xếp buổi tối trò chuyện riêng")
        )
        CyclePhase.OVULATION -> PhaseCareGuide(
            doList = listOf(
                "Chủ động thể hiện tình cảm và quan tâm đặc biệt",
                "Lưu ý an toàn & sức khỏe cho cả hai"
            ),
            dontList = listOf(
                "Tránh vô tâm hoặc quên các dấu hiệu mệt mỏi nhẹ"
            ),
            foodTips = listOf("Thực phẩm giàu kẽm & vitamin", "Nước ấm", "Bữa tối nhẹ nhàng"),
            checklistItems = listOf("Hỏi thăm cảm giác hôm nay", "Gửi một tin nhắn ngọt ngào")
        )
        CyclePhase.LUTEAL -> PhaseCareGuide(
            doList = listOf(
                "Kiên nhẫn, lắng nghe và khen động viên",
                "Nhắc ngủ sớm và uống đủ nước"
            ),
            dontList = listOf(
                "Tránh tranh cãi chuyện không đáng có",
                "Hạn chế đồ quá mặn hoặc cà phê muộn"
            ),
            foodTips = listOf("Trà hoa cúc ấm", "Hạt hạnh nhân / óc chó", "Sữa ấm ít đường"),
            checklistItems = listOf("Nhắc người ấy uống nước ấm", "Hỏi xem tối nay muốn ăn gì")
        )
        CyclePhase.PMS -> PhaseCareGuide(
            doList = listOf(
                "Chiều chuộng thêm một chút, luôn giữ bình tĩnh",
                "Chuẩn bị sẵn đồ ăn vặt và băng/túi chườm dự phòng"
            ),
            dontList = listOf(
                "Tuyệt đối tránh nói 'sao lại khó tính thế'",
                "Không tạo áp lực hay để người ấy chờ lâu"
            ),
            foodTips = listOf("Cacao nóng / trà ấm", "Socola đen & chuối", "Canh nóng dễ tiêu"),
            checklistItems = listOf("Hỏi thăm trước giờ nghỉ", "Chuẩn bị sẵn băng dự phòng & đồ ngọt", "Kiểm tra túi chườm ấm")
        )
    }

    /**
     * Irregular-aware menstrual prediction:
     * - NEVER wraps an overdue/late unconfirmed period back to Day 1 via `% cycleLength`.
     * - Honors real active/ended status (`periodIsActive` / `lastPeriodEnd`) and manual upcoming overrides (`expectedNextOverride`).
     * - Computes flexible forecast window (`±variationDays`) and historical cycle spread from `periods`.
     */
    fun predict(
        profile: CycleProfile,
        periods: List<CyclePeriod> = emptyList(),
        today: LocalDate = LocalDate.now(),
    ): CyclePrediction {
        val lastStart = parseDate(profile.lastPeriodStart)
        val lastEnd = parseDateOrNull(profile.lastPeriodEnd)
        val cycleLen = profile.cycleLength.coerceIn(20, 48)
        val periodLen = profile.periodLength.coerceIn(2, 10)
        val lutealLen = profile.lutealLength.coerceIn(10, 18)
        val variationDays = if (profile.irregularMode) profile.cycleVariationDays.coerceIn(1, 10) else 1

        val daysSinceStart = ChronoUnit.DAYS.between(lastStart, today).toInt()
        val currentDay = (daysSinceStart + 1).coerceAtLeast(1)

        val isCurrentlyBleeding = when {
            profile.periodIsActive && daysSinceStart in 0..14 -> true
            lastEnd != null -> false
            profile.expectedNextOverride.isNotBlank() && daysSinceStart >= periodLen -> false
            else -> daysSinceStart in 0 until periodLen
        }
        val currentPeriodDay = if (isCurrentlyBleeding) (daysSinceStart + 1).coerceAtLeast(1) else 0
        val needsEndPeriodConfirm = profile.periodIsActive && daysSinceStart >= periodLen + 1

        val autoNextStart = lastStart.plusDays(cycleLen.toLong())
        val overrideDate = parseDateOrNull(profile.expectedNextOverride)
            ?.takeIf { ChronoUnit.DAYS.between(lastStart, it) >= 12 }
        val nextPeriodStart = overrideDate ?: autoNextStart
        val hasManualOverride = overrideDate != null

        val forecastWindowStart = nextPeriodStart.minusDays(variationDays.toLong())
        val forecastWindowEnd = nextPeriodStart.plusDays(variationDays.toLong())

        val rawDaysUntilNext = ChronoUnit.DAYS.between(today, nextPeriodStart).toInt()
        val isDueToday = !isCurrentlyBleeding && rawDaysUntilNext == 0
        val isLate = !isCurrentlyBleeding && rawDaysUntilNext < 0
        val lateDays = if (isLate) -rawDaysUntilNext else 0
        val daysUntilNext = if (isCurrentlyBleeding) {
            rawDaysUntilNext.coerceAtLeast(0)
        } else {
            rawDaysUntilNext.coerceAtLeast(0)
        }
        val isWithinIrregularWindow = profile.irregularMode && abs(rawDaysUntilNext) <= variationDays

        val ovulationDay = nextPeriodStart.minusDays(lutealLen.toLong())
        val fertileStart = ovulationDay.minusDays(5)
        val fertileEnd = ovulationDay.plusDays(1)
        val pmsStart = nextPeriodStart.minusDays(5)

        val validGaps = periods.mapNotNull { it.cycleLengthDays.takeIf { d -> d in 18..60 } }
        val minCycleLen = validGaps.minOrNull() ?: (cycleLen - variationDays).coerceAtLeast(20)
        val maxCycleLen = validGaps.maxOrNull() ?: (cycleLen + variationDays).coerceAtMost(48)
        val spread = maxCycleLen - minCycleLen
        val regularityLabelVi = when {
            validGaps.size < 2 && !profile.irregularMode -> "Chu kỳ chuẩn"
            spread <= 3 -> "Khá đều (±${maxOf(1, spread / 2)} ngày)"
            spread <= 7 -> "Dao động nhẹ ($minCycleLen–$maxCycleLen ngày)"
            else -> "Không đều ($minCycleLen–$maxCycleLen ngày)"
        }

        val phase = when {
            isCurrentlyBleeding -> CyclePhase.MENSTRUAL
            isDueToday || isLate -> CyclePhase.PMS
            today == ovulationDay -> CyclePhase.OVULATION
            !today.isBefore(fertileStart) && !today.isAfter(fertileEnd) -> CyclePhase.FERTILE
            !today.isBefore(pmsStart) && today.isBefore(nextPeriodStart) -> CyclePhase.PMS
            today.isBefore(fertileStart) -> CyclePhase.FOLLICULAR
            else -> CyclePhase.LUTEAL
        }

        val factorText = if (profile.cycleFactors.isNotEmpty()) {
            " (yếu tố ghi nhận: ${profile.cycleFactors.take(2).joinToString(", ")})"
        } else ""

        val (herTip, partnerTip) = when {
            isCurrentlyBleeding -> {
                val pTip = if (needsEndPeriodConfirm) {
                    "Đã sang ngày thứ $currentPeriodDay của kỳ kinh — nếu đã hết hãy bấm 'Đã sạch kinh' để lưu chính xác độ dài kỳ này nhé ✨"
                } else {
                    "Ngày thứ $currentPeriodDay của kỳ kinh • Giữ ấm bụng, uống nước ấm, thay băng mỗi 3–4 giờ và nghỉ ngơi sớm nhé 🌸"
                }
                pTip to "Người ấy đang đến tháng (ngày $currentPeriodDay)! Chuẩn bị trà gừng ấm, túi chườm, đồ ngọt và ôm thật nhiều nhé ❤️"
            }
            isDueToday -> {
                "Hôm nay là ngày dự kiến đến tháng (khung dao động ±$variationDays ngày). Nhấn 'Bắt đầu đến tháng' ngay khi có kinh hoặc cập nhật tình trạng kỳ tới nhé!" to
                    "Hôm nay dự kiến đầu kỳ của người ấy — chuẩn bị sẵn đồ ấm, băng dự phòng và hỏi thăm thật dịu dàng nhé ❤️"
            }
            isLate -> {
                val herLate = if (isWithinIrregularWindow) {
                    "Chậm $lateDays ngày so với mốc giữa, nhưng vẫn nằm trong khung dao động ±$variationDays ngày của bạn$factorText. Bạn có thể bấm 'Bắt đầu đến tháng' hoặc dời lịch kỳ tới bất cứ lúc nào."
                } else {
                    "Kỳ kinh đang trễ $lateDays ngày so với dự kiến$factorText. Hãy ngủ sớm, giảm căng thẳng và cập nhật tình trạng kỳ tới nhé."
                }
                val hisLate = "Kỳ kinh của người ấy đang chậm $lateDays ngày$factorText — nhẹ nhàng trấn an, chuẩn bị sẵn đồ ấm và đừng tạo áp lực nhé ❤️"
                herLate to hisLate
            }
            phase == CyclePhase.FOLLICULAR -> "Năng lượng đang tăng trở lại, rất hợp để vận động nhẹ, chăm da và làm điều bạn thích." to
                "Người ấy đang vui vẻ và tràn đầy năng lượng — rủ đi ăn ngon hoặc hẹn hò cuối tuần đi nào!"
            phase == CyclePhase.FERTILE -> "Cửa sổ dễ thụ thai • Lắng nghe cơ thể, uống đủ nước và giữ tinh thần thoải mái." to
                "Giai đoạn nhạy cảm và dễ thụ thai — hãy nhẹ nhàng, tinh tế và quan tâm hơn nhé."
            phase == CyclePhase.OVULATION -> "Hôm nay là ngày rụng trứng dự kiến (có thể dịch chuyển nếu chu kỳ dao động)." to
                "Ngày rụng trứng dự kiến — dành lời khen ngọt ngào và ở bên người ấy nhiều hơn nhé."
            phase == CyclePhase.LUTEAL -> "Giai đoạn hoàng thể • Uống đủ nước ấm, hạn chế đồ quá mặn và ngủ sớm." to
                "Chuẩn bị tinh thần lắng nghe và chiều chuộng người ấy thêm một chút mỗi ngày."
            else -> "Còn khoảng $daysUntilNext ngày nữa tới kỳ (±$variationDays ngày). Dễ mỏi lưng, thèm ngọt hoặc nhạy cảm hơn." to
                "Sắp đến kỳ kinh (~$daysUntilNext ngày nữa)! Đừng quên hỏi han, mua socola và tránh làm người ấy buồn nhé!"
        }

        return CyclePrediction(
            currentDayOfCycle = currentDay,
            daysUntilNextPeriod = daysUntilNext,
            nextPeriodStart = nextPeriodStart,
            autoNextPeriodStart = autoNextStart,
            forecastWindowStart = forecastWindowStart,
            forecastWindowEnd = forecastWindowEnd,
            variationDays = variationDays,
            ovulationDay = ovulationDay,
            fertileStart = fertileStart,
            fertileEnd = fertileEnd,
            pmsStart = pmsStart,
            phase = phase,
            dailyTipForHer = herTip,
            partnerCareTip = partnerTip,
            isCurrentlyBleeding = isCurrentlyBleeding,
            currentPeriodDay = currentPeriodDay,
            needsEndPeriodConfirm = needsEndPeriodConfirm,
            isDueToday = isDueToday,
            isLate = isLate,
            lateDays = lateDays,
            isWithinIrregularWindow = isWithinIrregularWindow,
            hasManualUpcomingOverride = hasManualOverride,
            regularityLabelVi = regularityLabelVi,
            minCycleLen = minCycleLen,
            maxCycleLen = maxCycleLen,
            careGuide = careGuideFor(phase),
        )
    }

    /**
     * Classifies a calendar date for highlighting without modular `% cycleLength` false-period bugs:
     * - Past/today dates highlight ACTUAL_PERIOD strictly from real recorded `periods`, active bleeding, or `logs` with `flowLevel >= 2`.
     * - `flowLevel == 1` highlights as `SPOTTING` (máu báo / ra chút).
     * - Future predicted periods & ovulation anchor cleanly from `effectiveUpcomingStart` (never painting overdue unconfirmed past days red).
     */
    fun dayKind(
        date: LocalDate,
        profile: CycleProfile,
        periods: List<CyclePeriod> = emptyList(),
        logs: List<CycleLog> = emptyList(),
        today: LocalDate = LocalDate.now(),
    ): CycleDayKind {
        val lastStart = parseDate(profile.lastPeriodStart)
        val lastEnd = parseDateOrNull(profile.lastPeriodEnd)
        val cycleLen = profile.cycleLength.coerceIn(20, 48)
        val periodLen = profile.periodLength.coerceIn(2, 10)
        val lutealLen = profile.lutealLength.coerceIn(10, 18)

        // 1. Check daily log flow on this exact date
        val dateIso = date.toString()
        val dayLog = logs.firstOrNull { it.logDate == dateIso }
        if (dayLog != null && dayLog.flowLevel >= 2) {
            return CycleDayKind.ACTUAL_PERIOD
        }

        // 2. Check recorded period episodes (or fallback to profile's latest period)
        if (periods.isNotEmpty()) {
            for (ep in periods) {
                val s = parseDateOrNull(ep.startDate) ?: continue
                val e = parseDateOrNull(ep.endDate)
                if (e != null) {
                    if (!date.isBefore(s) && !date.isAfter(e)) {
                        return CycleDayKind.ACTUAL_PERIOD
                    }
                } else {
                    val isLatestOpen = s == lastStart && profile.periodIsActive
                    if (isLatestOpen) {
                        val diff = ChronoUnit.DAYS.between(s, date).toInt()
                        if (!date.isAfter(today) && diff in 0..14) {
                            return CycleDayKind.ACTUAL_PERIOD
                        }
                        if (date.isAfter(today) && diff in 0 until periodLen) {
                            return CycleDayKind.PREDICTED_PERIOD
                        }
                    } else {
                        val defaultEnd = s.plusDays((periodLen - 1).toLong())
                        if (!date.isBefore(s) && !date.isAfter(defaultEnd) && !date.isAfter(today)) {
                            return CycleDayKind.ACTUAL_PERIOD
                        }
                    }
                }
            }
        } else {
            // Fallback when periods list isn't loaded (e.g. legacy cached widget)
            if (lastEnd != null) {
                if (!date.isBefore(lastStart) && !date.isAfter(lastEnd)) {
                    return CycleDayKind.ACTUAL_PERIOD
                }
            } else {
                val diffFromLast = ChronoUnit.DAYS.between(lastStart, date).toInt()
                if (profile.periodIsActive) {
                    if (!date.isAfter(today) && diffFromLast in 0..14) return CycleDayKind.ACTUAL_PERIOD
                    if (date.isAfter(today) && diffFromLast in 0 until periodLen) return CycleDayKind.PREDICTED_PERIOD
                } else if (diffFromLast in 0 until periodLen) {
                    return if (!date.isAfter(today)) CycleDayKind.ACTUAL_PERIOD else CycleDayKind.PREDICTED_PERIOD
                }
            }
        }

        if (dayLog != null && dayLog.flowLevel == 1) {
            return CycleDayKind.SPOTTING
        }

        // 3. Current cycle ovulation & fertile window (between lastStart and expected next period)
        val autoNext = lastStart.plusDays(cycleLen.toLong())
        val overrideNext = parseDateOrNull(profile.expectedNextOverride)
            ?.takeIf { ChronoUnit.DAYS.between(lastStart, it) >= 12 }
        val expectedNext = overrideNext ?: autoNext
        val currentCycleOvulation = expectedNext.minusDays(lutealLen.toLong())
        if (currentCycleOvulation.isAfter(lastStart.plusDays((periodLen - 1).toLong()))) {
            if (date == currentCycleOvulation) return CycleDayKind.OVULATION
            if (!date.isBefore(currentCycleOvulation.minusDays(5)) && !date.isAfter(currentCycleOvulation.plusDays(1))) {
                return CycleDayKind.FERTILE
            }
        }

        // 4. Future predicted periods & ovulation cycles (anchored cleanly so overdue past days are NEVER falsely red!)
        val daysSinceLastStart = ChronoUnit.DAYS.between(lastStart, today).toInt()
        val isBleedingNow = when {
            profile.periodIsActive && daysSinceLastStart in 0..14 -> true
            lastEnd != null -> false
            else -> daysSinceLastStart in 0 until periodLen
        }
        val upcomingAnchor = if (!isBleedingNow && expectedNext.isBefore(today)) {
            if (dayLog?.flowLevel == 0 && date == today) today.plusDays(1) else today
        } else {
            expectedNext
        }

        if (!date.isBefore(upcomingAnchor)) {
            val offsetFromUpcoming = ChronoUnit.DAYS.between(upcomingAnchor, date).toInt()
            val cycleIdx = offsetFromUpcoming / cycleLen
            if (cycleIdx in 0..14) {
                val cStart = upcomingAnchor.plusDays((cycleIdx * cycleLen).toLong())
                val dayInFutureCycle = ChronoUnit.DAYS.between(cStart, date).toInt()
                if (dayInFutureCycle in 0 until periodLen) {
                    return CycleDayKind.PREDICTED_PERIOD
                }
                val ovInFutureCycle = (cycleLen - lutealLen).coerceAtLeast(periodLen + 2)
                if (dayInFutureCycle == ovInFutureCycle) {
                    return CycleDayKind.OVULATION
                }
                if (dayInFutureCycle in (ovInFutureCycle - 5)..(ovInFutureCycle + 1)) {
                    return CycleDayKind.FERTILE
                }
            }
        }

        return CycleDayKind.NORMAL
    }
}
