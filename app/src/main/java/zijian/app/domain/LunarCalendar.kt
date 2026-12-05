package zijian.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class LunarDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val isLeap: Boolean,
    val ganZhi: String,
    val monthName: String,
    val dayName: String
) {
    fun format(): String = "${ganZhi}年·${if (isLeap) "闰" else ""}$monthName$dayName"
}

/** 农历换算（1900–2099），经典压缩历表 + 儒略日偏移算法。 */
object LunarCalendar {

    private val LUNAR_INFO = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2,
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977,
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950,
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557,
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0,
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0,
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6,
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570,
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x055c0, 0x0ab60, 0x096d5, 0x092e0,
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5,
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930,
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530,
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45,
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0,
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0,
        0x0a2e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4,
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0,
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160,
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252,
        0x0d520
    )

    private val GAN = arrayOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    private val ZHI = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    private val MONTH_NAMES = arrayOf("正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "腊月")
    private val DAY_NAMES = arrayOf(
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    )

    private val BASE = LocalDate.of(1900, 1, 31)

    private fun info(year: Int): Int = LUNAR_INFO[year - 1900]

    private fun leapMonth(year: Int): Int = info(year) and 0xf

    private fun leapDays(year: Int): Int =
        if (leapMonth(year) != 0) (if (info(year) and 0x10000 != 0) 30 else 29) else 0

    private fun monthDays(year: Int, month: Int): Int =
        if (info(year) and (0x10000 shr month) != 0) 30 else 29

    private fun yearDays(year: Int): Int {
        var sum = 348
        var bit = 0x8000
        while (bit > 0x8) {
            if (info(year) and bit != 0) sum++
            bit = bit shr 1
        }
        return sum + leapDays(year)
    }

    fun of(date: LocalDate): LunarDate {
        require(!date.isBefore(BASE) && date.isBefore(LocalDate.of(2100, 1, 1))) {
            "农历换算支持 1900-01-31 至 2099-12-31"
        }
        var offset = ChronoUnit.DAYS.between(BASE, date).toInt()

        var year = 1900
        var temp = 0
        while (year < 2100 && offset > 0) {
            temp = yearDays(year)
            offset -= temp
            year++
        }
        if (offset < 0) {
            offset += temp
            year--
        }

        val leap = leapMonth(year)
        var isLeap = false
        var month = 1
        while (month < 13 && offset > 0) {
            if (leap > 0 && month == leap + 1 && !isLeap) {
                month--
                isLeap = true
                temp = leapDays(year)
            } else {
                temp = monthDays(year, month)
            }
            if (isLeap && month == leap + 1) isLeap = false
            offset -= temp
            month++
        }
        if (offset == 0 && leap > 0 && month == leap + 1) {
            if (isLeap) {
                isLeap = false
            } else {
                isLeap = true
                month--
            }
        }
        if (offset < 0) {
            offset += temp
            month--
        }
        val day = offset + 1

        val ganZhi = GAN[((year - 4) % 10 + 10) % 10] + ZHI[((year - 4) % 12 + 12) % 12]
        return LunarDate(
            year = year,
            month = month,
            day = day,
            isLeap = isLeap,
            ganZhi = ganZhi,
            monthName = MONTH_NAMES[month - 1],
            dayName = DAY_NAMES[day - 1]
        )
    }

    fun today(): LunarDate = of(LocalDate.now())

    // 卡片每次重绘都会取当天农历，按天缓存结果，避免逐帧跑历表换算。
    private var cachedDay: LocalDate? = null
    private var cachedText: String = ""

    fun formatToday(): String {
        val day = LocalDate.now()
        if (day != cachedDay || cachedText.isEmpty()) {
            cachedText = of(day).format()
            cachedDay = day
        }
        return cachedText
    }
}