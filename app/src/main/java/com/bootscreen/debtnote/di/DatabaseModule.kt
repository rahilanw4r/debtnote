package com.bootscreen.debtnote.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bootscreen.debtnote.data.db.DebtNoteDatabase
import com.bootscreen.debtnote.data.db.KeystorePassphraseProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS loan (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    type TEXT NOT NULL,
                    counterpartyName TEXT NOT NULL,
                    principalMinor INTEGER NOT NULL,
                    totalDueMinor INTEGER NOT NULL,
                    chargesLabel TEXT,
                    startDate TEXT NOT NULL,
                    dueDate TEXT NOT NULL,
                    notes TEXT,
                    reminderMode TEXT NOT NULL,
                    createdAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )
            """.trimIndent())
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS payment (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    loanId INTEGER NOT NULL,
                    amountMinor INTEGER NOT NULL,
                    paidOn TEXT NOT NULL,
                    note TEXT,
                    createdAt INTEGER NOT NULL,
                    FOREIGN KEY(loanId) REFERENCES loan(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS index_payment_loanId ON payment(loanId)")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS reminder_rule (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    loanId INTEGER,
                    daysBefore INTEGER NOT NULL,
                    minuteOfDay INTEGER NOT NULL,
                    enabled INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS index_reminder_rule_loanId ON reminder_rule(loanId)")
            db.execSQL("INSERT INTO reminder_rule (loanId, daysBefore, minuteOfDay, enabled) VALUES (NULL, 3, 540, 1)")
            db.execSQL("INSERT INTO reminder_rule (loanId, daysBefore, minuteOfDay, enabled) VALUES (NULL, 1, 540, 1)")
            db.execSQL("INSERT INTO reminder_rule (loanId, daysBefore, minuteOfDay, enabled) VALUES (NULL, 0, 540, 1)")
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE payment ADD COLUMN receiptImageBase64 TEXT")
        }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE loan ADD COLUMN installmentCount INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE loan ADD COLUMN firstInstallmentDate TEXT")
        }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE loan ADD COLUMN installmentPlan TEXT")
        }
    }

    private val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE payment ADD COLUMN installmentNumber INTEGER")
        }
    }

    @Provides
    @Singleton
    fun passphraseProvider(@ApplicationContext context: Context) = KeystorePassphraseProvider(context)

    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
        key: KeystorePassphraseProvider
    ): DebtNoteDatabase {
        System.loadLibrary("sqlcipher")
        val factory = SupportOpenHelperFactory(key.getPassphrase())
        return Room.databaseBuilder(context, DebtNoteDatabase::class.java, "debtnote.db")
            .openHelperFactory(factory)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
            .build()
    }

    @Provides fun loanDao(database: DebtNoteDatabase) = database.loanDao()
    @Provides fun paymentDao(database: DebtNoteDatabase) = database.paymentDao()
    @Provides fun reminderRuleDao(database: DebtNoteDatabase) = database.reminderRuleDao()
}
