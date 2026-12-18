package com.bootscreen.debtnote.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [AppMetadataEntity::class, LoanEntity::class, PaymentEntity::class, ReminderRuleEntity::class],
    version = 6,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class DebtNoteDatabase : RoomDatabase() {
    abstract fun loanDao(): LoanDao
    abstract fun paymentDao(): PaymentDao
    abstract fun reminderRuleDao(): ReminderRuleDao
}
