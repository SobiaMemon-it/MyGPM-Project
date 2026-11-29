package com.example.mygpmadmin.data.model

/** One lecture on a staff member's schedule for a single day. */
data class StaffScheduleEntry(
    val id: String,
    /** Postgres day of week: 1 = Monday ... 7 = Sunday. */
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val subjectName: String,
    val room: String,
    val className: String,
    val shiftName: String,
    val isPractical: Boolean = false
)

/** How the schedule for [StaffScheduleEntry.dayOfWeek] should be presented. */
enum class ScheduleDayFilter(
    /** Abbreviated form for the chip row, where width is tight. */
    val label: String,
    /** Spelled-out form for sentences, so copy reads "on Sunday" not "on sun". */
    val longLabel: String,
    val postgresDay: Int?
) {
    Today("Today", "today", null),
    Monday("Mon", "Monday", 1),
    Tuesday("Tue", "Tuesday", 2),
    Wednesday("Wed", "Wednesday", 3),
    Thursday("Thu", "Thursday", 4),
    Friday("Fri", "Friday", 5),
    Saturday("Sat", "Saturday", 6),
    Sunday("Sun", "Sunday", 7);

    companion object {
        /** Resolves [Today] against the device clock, so the caller never has to. */
        fun resolve(filter: ScheduleDayFilter): Int =
            filter.postgresDay ?: currentPostgresDayOfWeek()

        fun currentPostgresDayOfWeek(): Int = java.util.Calendar.getInstance()
            .let { cal ->
                when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
                    java.util.Calendar.SUNDAY -> 7
                    else -> cal.get(java.util.Calendar.DAY_OF_WEEK) - 1
                }
            }
    }
}
