package com.bootscreen.debtnote.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

enum class LoanType { BORROWED, LENT }
enum class ReminderMode { DEFAULT, CUSTOM, OFF }

@Entity(tableName = "loan")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: LoanType,
    val counterpartyName: String,
    val principalMinor: Long,
    val totalDueMinor: Long,
    val chargesLabel: String? = null,
    val startDate: LocalDate,
    val dueDate: LocalDate,
    val notes: String? = null,
    val reminderMode: ReminderMode = ReminderMode.DEFAULT,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "1") val installmentCount: Int = 1,
    val firstInstallmentDate: LocalDate? = null,
    val installmentPlan: String? = null
)
