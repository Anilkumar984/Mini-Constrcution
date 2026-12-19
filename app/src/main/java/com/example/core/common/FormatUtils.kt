package com.example.core.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimezoneUtils {
    val BUSINESS_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    private val displayTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.ENGLISH).withZone(BUSINESS_ZONE)
    private val shortTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH).withZone(BUSINESS_ZONE)
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)

    fun parseInstant(iso: String?): Instant {
        if (iso.isNullOrBlank()) return Instant.now()
        return runCatching { Instant.parse(iso) }.getOrElse {
            runCatching { java.time.OffsetDateTime.parse(iso).toInstant() }
                .getOrDefault(Instant.now())
        }
    }

    fun formatDateTime(iso: String?): String =
        if (iso.isNullOrBlank()) "—" else displayTimeFormatter.format(parseInstant(iso))

    fun formatTimeOnly(iso: String?): String =
        if (iso.isNullOrBlank()) "—" else shortTimeFormatter.format(parseInstant(iso))

    fun todayKolkata(): LocalDate = LocalDate.now(BUSINESS_ZONE)

    fun toKolkataDate(iso: String?): LocalDate =
        parseInstant(iso).atZone(BUSINESS_ZONE).toLocalDate()

    fun formatDate(date: LocalDate): String = dateFormatter.format(date)

    fun formatElapsed(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.ENGLISH, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ENGLISH, "%02d:%02d", minutes, seconds)
        }
    }
}

object MoneyUtils {
    private val inrFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }

    fun bd(value: Double): BigDecimal = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)

    fun bd(value: String?): BigDecimal = runCatching {
        BigDecimal(value?.trim().orEmpty().ifEmpty { "0" }).setScale(2, RoundingMode.HALF_UP)
    }.getOrDefault(BigDecimal.ZERO.setScale(2))

    fun formatInr(amount: BigDecimal): String {
        val normalized = amount.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        val hasFraction = normalized.scale() > 0
        inrFormat.minimumFractionDigits = if (hasFraction) 2 else 0
        inrFormat.maximumFractionDigits = 2
        return inrFormat.format(amount)
    }

    fun formatInr(amount: Double): String = formatInr(bd(amount))
}
