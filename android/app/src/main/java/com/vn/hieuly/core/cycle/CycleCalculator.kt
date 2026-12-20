package com.vn.hieuly.core.cycle

import com.vn.hieuly.core.model.CycleProfile
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class CyclePhase(val titleVi: String, val colorHex: Long) {
    MENSTRUAL("Ngày đèn đỏ", 0xFFF43F5E),
    FOLLICULAR("Giai đoạn nang trứng", 0xFF8B5CF6),
    FERTILE("Cửa sổ dễ thụ thai", 0xFF10B981),
    OVULATION("Ngày rụng trứng", 0xFF06B6D4),
    LUTEAL("Giai đoạn hoàng thể", 0xFFA78BFA),
    PMS("Tiền kinh nguyệt (PMS)", 0xFFF59E0B),
}

data class CyclePrediction(
    val currentDayOfCycle: Int,
    val daysUntilNextPeriod: Int,
    val nextPeriodStart: LocalDate,
    val ovulationDay: LocalDate,
    val fertileStart: LocalDate,
    val fertileEnd: LocalDate,
    val pmsStart: LocalDate,
    val phase: CyclePhase,
    val dailyTipForHer: String,
    val partnerCareTip: String,
)

object CycleCalculator {

    fun parseDate(iso: String): LocalDate =
        runCatching { LocalDate.parse(iso.take(10)) }.getOrElse { LocalDate.now().minusDays(10) }

    fun predict(profile: CycleProfile, today: LocalDate = LocalDate.now()): CyclePrediction {
        val lastStart = parseDate(profile.lastPeriodStart)
        val cycleLen = profile.cycleLength.coerceIn(21, 45)
        val periodLen = profile.periodLength.coerceIn(2, 10)
        val lutealLen = profile.lutealLength.coerceIn(10, 18)

        val daysSinceStart = ChronoUnit.DAYS.between(lastStart, today).toInt()
        val cycleOffset = if (daysSinceStart >= 0) {
            daysSinceStart % cycleLen
        } else {
            ((daysSinceStart % cycleLen) + cycleLen) % cycleLen
        }
        val currentCycleStart = today.minusDays(cycleOffset.toLong())
        val currentDay = cycleOffset + 1

        val nextPeriodStart = currentCycleStart.plusDays(cycleLen.toLong())
        val daysUntilNext = ChronoUnit.DAYS.between(today, nextPeriodStart).toInt()
        val ovulationDay = nextPeriodStart.minusDays(lutealLen.toLong())
        val fertileStart = ovulationDay.minusDays(5)
        val fertileEnd = ovulationDay.plusDays(1)
        val pmsStart = nextPeriodStart.minusDays(5)

        val phase = when {
            currentDay <= periodLen -> CyclePhase.MENSTRUAL
            today == ovulationDay -> CyclePhase.OVULATION
            !today.isBefore(fertileStart) && !today.isAfter(fertileEnd) -> CyclePhase.FERTILE
            !today.isBefore(pmsStart) && today.isBefore(nextPeriodStart) -> CyclePhase.PMS
            today.isBefore(fertileStart) -> CyclePhase.FOLLICULAR
            else -> CyclePhase.LUTEAL
        }

        val (herTip, partnerTip) = when (phase) {
            CyclePhase.MENSTRUAL -> "Nghỉ ngơi nhiều, uống nước ấm và giữ ấm bụng nhé." to
                "Người ấy đang đến tháng! Chuẩn bị trà gừng nóng, túi chườm ấm, đồ ngọt và ôm thật nhiều nhé ❤️"
            CyclePhase.FOLLICULAR -> "Năng lượng đang tăng trở lại, rất hợp để vận động nhẹ và học điều mới." to
                "Người ấy đang vui vẻ và tràn đầy năng lượng — rủ đi ăn ngon hoặc hẹn hò cuối tuần đi nào!"
            CyclePhase.FERTILE -> "Khả năng thụ thai cao. Lắng nghe cơ thể và giữ tinh thần thoải mái." to
                "Giai đoạn nhạy cảm và dễ thụ thai — hãy nhẹ nhàng, tinh tế và quan tâm hơn nhé."
            CyclePhase.OVULATION -> "Hôm nay là ngày rụng trứng dự kiến theo chu kỳ." to
                "Ngày rụng trứng dự kiến — dành lời khen ngọt ngào và ở bên người ấy nhiều hơn nhé."
            CyclePhase.LUTEAL -> "Uống đủ nước, hạn chế đồ quá mặn và ngủ sớm." to
                "Chuẩn bị tinh thần lắng nghe và chiều chuộng người ấy thêm một chút mỗi ngày."
            CyclePhase.PMS -> "Sắp đến kỳ kinh ($daysUntilNext ngày nữa). Dễ mệt mỏi hoặc thay đổi cảm xúc." to
                "Cảnh báo PMS! Còn $daysUntilNext ngày nữa tới kỳ. Đừng quên hỏi han, mua socola và tránh làm người ấy buồn nhé!"
        }

        return CyclePrediction(
            currentDayOfCycle = currentDay,
            daysUntilNextPeriod = daysUntilNext,
            nextPeriodStart = nextPeriodStart,
            ovulationDay = ovulationDay,
            fertileStart = fertileStart,
            fertileEnd = fertileEnd,
            pmsStart = pmsStart,
            phase = phase,
            dailyTipForHer = herTip,
            partnerCareTip = partnerTip,
        )
    }

    /** Classify a specific calendar date relative to the cycle profile for Flo-style highlighting. */
    fun dayKind(date: LocalDate, profile: CycleProfile): CycleDayKind {
        val lastStart = parseDate(profile.lastPeriodStart)
        val cycleLen = profile.cycleLength.coerceIn(21, 45)
        val periodLen = profile.periodLength.coerceIn(2, 10)
        val lutealLen = profile.lutealLength.coerceIn(10, 18)

        val diff = ChronoUnit.DAYS.between(lastStart, date).toInt()
        val offset = ((diff % cycleLen) + cycleLen) % cycleLen
        val dayInCycle = offset + 1
        val ovulationDayInCycle = (cycleLen - lutealLen) + 1

        return when {
            dayInCycle <= periodLen -> if (diff in 0 until periodLen) CycleDayKind.ACTUAL_PERIOD else CycleDayKind.PREDICTED_PERIOD
            dayInCycle == ovulationDayInCycle -> CycleDayKind.OVULATION
            dayInCycle in (ovulationDayInCycle - 5)..(ovulationDayInCycle + 1) -> CycleDayKind.FERTILE
            else -> CycleDayKind.NORMAL
        }
    }
}

enum class CycleDayKind { NORMAL, ACTUAL_PERIOD, PREDICTED_PERIOD, FERTILE, OVULATION }
