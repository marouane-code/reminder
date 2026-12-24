package com.eyecare.app.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

enum class TreatmentType(val label: String) {
    FIXED_DAYS("Fixed Days"),
    FIXED_WEEKS("Fixed Weeks"),
    FIXED_MONTHS("Fixed Months"),
    OPEN_ENDED("Open-ended")
}

enum class DurationUnit(val label: String) {
    DAYS("Days"),
    WEEKS("Weeks"),
    MONTHS("Months"),
    NONE("Open-ended")
}

enum class TreatmentStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed")
}

enum class DoseStatus(val label: String) {
    UPCOMING("Upcoming"),
    TAKEN("Taken"),
    MISSED("Missed"),
    SKIPPED("Skipped")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppTheme(val label: String, val previewHex: Long) {
    OCEAN_TEAL("Ocean Teal", 0xFF0D7C7B),
    FOREST_GREEN("Forest Green", 0xFF2E7D32),
    MIDNIGHT_BLUE("Midnight Blue", 0xFF1E56A0),
    LAVENDER_PURPLE("Lavender", 0xFF6B4FA2),
    WARM_AMBER("Warm Amber", 0xFFB86B11),
    ROSE_CORAL("Rose Coral", 0xFFC04851)
}

enum class AppLanguage(
    val code: String,
    val label: String,
    val nativeName: String,
    val isRtl: Boolean
) {
    SYSTEM("system", "System Default", "Default", false),
    ENGLISH("en", "English", "English", false),
    ARABIC("ar", "Arabic", "العربية", true),
    FRENCH("fr", "French", "Français", false),
    DARIJA("ary", "Moroccan Darija", "الدارجة المغربية", true);

    companion object {
        fun fromCode(code: String): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}

data class MedicationSchedule(
    val id: String = UUID.randomUUID().toString(),
    val medicationId: String = "",
    val doseIndex: Int = 0,
    val reminderTime: LocalTime,
    val enabled: Boolean = true
)

data class Medication(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val imageUri: String? = null,
    val colorHex: String = "#0D7C7B",
    val dosesPerDay: Int = 1,
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate? = null,
    val durationValue: Int? = null,
    val durationUnit: DurationUnit = DurationUnit.DAYS,
    val treatmentType: TreatmentType = TreatmentType.OPEN_ENDED,
    val status: TreatmentStatus = TreatmentStatus.ACTIVE,
    val isArchived: Boolean = false,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val schedules: List<MedicationSchedule> = emptyList()
)

data class MedicationDose(
    val id: String = UUID.randomUUID().toString(),
    val medicationId: String,
    val scheduleId: String? = null,
    val scheduledDateTime: LocalDateTime,
    val completionDateTime: LocalDateTime? = null,
    val status: DoseStatus = DoseStatus.UPCOMING,
    val medicationName: String = "",
    val medicationDescription: String = "",
    val medicationImageUri: String? = null,
    val medicationColorHex: String = "#0D7C7B",
    val medicationStatus: TreatmentStatus = TreatmentStatus.ACTIVE,
    val medicationIsArchived: Boolean = false
)

data class TreatmentProgress(
    val totalDays: Int?,
    val elapsedDays: Int,
    val remainingDays: Int?,
    val progressFraction: Float,
    val isBeforeStart: Boolean,
    val isPastEnd: Boolean
)

data class AdherenceSummary(
    val totalScheduled: Int,
    val takenCount: Int,
    val missedCount: Int,
    val skippedCount: Int,
    val upcomingCount: Int,
    val adherencePercent: Float
) {
    val remainingCount: Int get() = upcomingCount
}

data class DailyAdherencePoint(
    val date: LocalDate,
    val taken: Int,
    val missed: Int,
    val skipped: Int,
    val upcoming: Int
) {
    val total: Int get() = taken + missed + skipped + upcoming
    val adherenceFraction: Float
        get() {
            val evaluated = taken + missed + skipped
            return if (evaluated == 0) 0f else taken.toFloat() / evaluated.toFloat()
        }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appTheme: AppTheme = AppTheme.OCEAN_TEAL,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val remindersEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val missedGraceMinutes: Int = 60,
    val use24HourTime: Boolean = false,
    val notificationVibration: Boolean = true
)

data class MedicationAdherenceStats(
    val medication: Medication,
    val summary: AdherenceSummary,
    val progress: TreatmentProgress
)
