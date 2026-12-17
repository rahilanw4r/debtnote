package com.bootscreen.debtnote.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminder_rule",
    indices = [Index(value = ["loanId"])]
)
data class ReminderRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanId: Long?,
    val daysBefore: Int,
    val minuteOfDay: Int,
    val enabled: Boolean = true
) {
    init {
        require(daysBefore in 0..30)
        require(minuteOfDay in 0..1439)
    }
}
