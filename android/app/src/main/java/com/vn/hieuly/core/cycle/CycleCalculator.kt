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
    val ovulationDay: LocalDate,
    val fertileStart: LocalDate,
    val fertileEnd: LocalDate,
    val pmsStart: LocalDate,
    val phase: CyclePhase,
    val dailyTipForHer: String,
    val partnerCareTip: String,
    val isLate: Boolean = false,
    val lateDays: Int = 0,
    val careGuide: PhaseCareGuide = CycleCalculator.careGuideFor(phase),
)

object CycleCalculator {

    fun parseDate(iso: String): LocalDate =
        runCatching { LocalDate.parse(iso.take(10)) }.getOrElse { LocalDate.now().minusDays(10) }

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
            foodTips = listOf("Trà gừng mật ong nóng", "Cháo nóng / súp ấm", "Socola đen", "Chuối & sữa ấm"),
            checklistItems = listOf("Pha trà ấm hoặc mua nước nóng", "Chuẩn bị túi chườm ấm", "Mua đồ ngọt nhỏ người ấy thích", "Nhắn một câu yêu thương")
        )
        CyclePhase.FOLLICULAR -> PhaseCareGuide(
            doList = listOf(
                "Rủ đi dạo, chụp ảnh hoặc thử hoạt động mới",
                "Lên kế hoạch hẹn hò cuối tuần vui vẻ"
            ),
            dontList = listOf(
                "Không bỏ lỡ lúc năng lượng người ấy đang cao nhất"
            ),
            foodTips = listOf("Salad tươi & trái cây", "Sữa chua", "Cà phê nhẹ / sinh tố"),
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
            foodTips = listOf("Trà hoa cúc", "Hạt hạnh nhân", "Sữa ấm ít đường"),
            checklistItems = listOf("Nhắc người ấy uống nước", "Hỏi xem tối nay muốn ăn gì")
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
            foodTips = listOf("Trà sữa ấm / cacao nóng", "Bánh ngọt nhỏ", "Canh nóng dễ tiêu"),
            checklistItems = listOf("Hỏi thăm trước giờ nghỉ", "Chuẩn bị sẵn đồ ngọt dự phòng", "Kiểm tra túi chườm ấm")
        )
    }

    fun predict(profile: CycleProfile, today: LocalDate = LocalDate.now()): CyclePrediction {
        val lastStart = parseDate(profile.lastPeriodStart)
        val cycleLen = profile.cycleLength.coerceIn(21, 45)
        val periodLen = profile.periodLength.coerceIn(2, 10)
        val lutealLen = profile.lutealLength.coerceIn(10, 18)

        val daysSinceStart = ChronoUnit.DAYS.between(lastStart, today).toInt()
        val expectedNextFromLast = lastStart.plusDays(cycleLen.toLong())
        val isLate = daysSinceStart >= cycleLen
        val lateDays = if (isLate) daysSinceStart - cycleLen + 1 else 0

        val cycleOffset = if (daysSinceStart >= 0) {
            daysSinceStart % cycleLen
        } else {
            ((daysSinceStart % cycleLen) + cycleLen) % cycleLen
        }
        val currentCycleStart = today.minusDays(cycleOffset.toLong())
        val currentDay = if (isLate) daysSinceStart + 1 else cycleOffset + 1

        val nextPeriodStart = if (isLate) expectedNextFromLast else currentCycleStart.plusDays(cycleLen.toLong())
        val daysUntilNext = if (isLate) 0 else ChronoUnit.DAYS.between(today, nextPeriodStart).toInt()
        val ovulationDay = nextPeriodStart.minusDays(lutealLen.toLong())
        val fertileStart = ovulationDay.minusDays(5)
        val fertileEnd = ovulationDay.plusDays(1)
        val pmsStart = nextPeriodStart.minusDays(5)

        val phase = when {
            isLate -> CyclePhase.PMS
            currentDay <= periodLen -> CyclePhase.MENSTRUAL
            today == ovulationDay -> CyclePhase.OVULATION
            !today.isBefore(fertileStart) && !today.isAfter(fertileEnd) -> CyclePhase.FERTILE
            !today.isBefore(pmsStart) && today.isBefore(nextPeriodStart) -> CyclePhase.PMS
            today.isBefore(fertileStart) -> CyclePhase.FOLLICULAR
            else -> CyclePhase.LUTEAL
        }

        val (herTip, partnerTip) = when {
            isLate -> "Kỳ kinh đang trễ khoảng $lateDays ngày so với dự kiến. Hãy theo dõi thêm và nghỉ ngơi thoải mái nhé." to
                "Kỳ kinh của người ấy đang trễ khoảng $lateDays ngày — nhẹ nhàng hỏi thăm và đừng tạo áp lực nhé ❤️"
            phase == CyclePhase.MENSTRUAL -> "Nghỉ ngơi nhiều, uống nước ấm và giữ ấm bụng nhé." to
                "Người ấy đang đến tháng! Chuẩn bị trà gừng nóng, túi chườm ấm, đồ ngọt và ôm thật nhiều nhé ❤️"
            phase == CyclePhase.FOLLICULAR -> "Năng lượng đang tăng trở lại, rất hợp để vận động nhẹ và học điều mới." to
                "Người ấy đang vui vẻ và tràn đầy năng lượng — rủ đi ăn ngon hoặc hẹn hò cuối tuần đi nào!"
            phase == CyclePhase.FERTILE -> "Khả năng thụ thai cao. Lắng nghe cơ thể và giữ tinh thần thoải mái." to
                "Giai đoạn nhạy cảm và dễ thụ thai — hãy nhẹ nhàng, tinh tế và quan tâm hơn nhé."
            phase == CyclePhase.OVULATION -> "Hôm nay là ngày rụng trứng dự kiến theo chu kỳ." to
                "Ngày rụng trứng dự kiến — dành lời khen ngọt ngào và ở bên người ấy nhiều hơn nhé."
            phase == CyclePhase.LUTEAL -> "Uống đủ nước, hạn chế đồ quá mặn và ngủ sớm." to
                "Chuẩn bị tinh thần lắng nghe và chiều chuộng người ấy thêm một chút mỗi ngày."
            else -> "Sắp đến kỳ kinh ($daysUntilNext ngày nữa). Dễ mệt mỏi hoặc thay đổi cảm xúc." to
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
            isLate = isLate,
            lateDays = lateDays,
            careGuide = careGuideFor(phase),
        )
    }

    /** Classify a specific calendar date relative to the cycle profile for calendar highlighting. */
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
