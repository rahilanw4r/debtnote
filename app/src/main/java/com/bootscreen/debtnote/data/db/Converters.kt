package com.bootscreen.debtnote.data.db

import androidx.room.TypeConverter
import java.time.LocalDate

class Converters {
    @TypeConverter fun fromLocalDate(value: LocalDate?): String? = value?.toString()
    @TypeConverter fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)
    @TypeConverter fun fromLoanType(value: LoanType?): String? = value?.name
    @TypeConverter fun toLoanType(value: String?): LoanType? = value?.let(LoanType::valueOf)
    @TypeConverter fun fromReminderMode(value: ReminderMode?): String? = value?.name
    @TypeConverter fun toReminderMode(value: String?): ReminderMode? = value?.let(ReminderMode::valueOf)
}
