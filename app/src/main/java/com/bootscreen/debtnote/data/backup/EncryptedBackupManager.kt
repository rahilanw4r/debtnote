package com.bootscreen.debtnote.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import com.bootscreen.debtnote.data.db.DebtNoteDatabase
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import java.time.LocalDate
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.ReminderMode
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EncryptedBackupManager @Inject constructor(
    private val database: DebtNoteDatabase,
    @ApplicationContext private val context: Context
) {
    suspend fun export(uri: Uri, password: CharArray) {
        require(password.size >= 8) { "Use a backup password with at least 8 characters." }
        val payload = database.openHelper.readableDatabase.let { db ->
            val bytes = ByteArrayOutputStream()
            DataOutputStream(bytes).use { out ->
                out.writeUTF(MAGIC_TEXT)
                out.writeInt(FORMAT_VERSION)
                db.query("SELECT * FROM loan ORDER BY id").use { cursor ->
                    out.writeInt(cursor.count)
                    while (cursor.moveToNext()) {
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("id")))
                        out.writeUTF(cursor.getString(cursor.getColumnIndexOrThrow("type")))
                        out.writeUTF(cursor.getString(cursor.getColumnIndexOrThrow("counterpartyName")))
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("principalMinor")))
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("totalDueMinor")))
                        out.writeNullable(cursor.getString(cursor.getColumnIndexOrThrow("chargesLabel")))
                        out.writeUTF(cursor.getString(cursor.getColumnIndexOrThrow("startDate")))
                        out.writeUTF(cursor.getString(cursor.getColumnIndexOrThrow("dueDate")))
                        out.writeNullable(cursor.getString(cursor.getColumnIndexOrThrow("notes")))
                        out.writeUTF(cursor.getString(cursor.getColumnIndexOrThrow("reminderMode")))
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("createdAt")))
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("updatedAt")))
                        out.writeInt(cursor.getInt(cursor.getColumnIndexOrThrow("installmentCount")))
                        out.writeNullable(cursor.getString(cursor.getColumnIndexOrThrow("firstInstallmentDate")))
                        out.writeNullable(cursor.getString(cursor.getColumnIndexOrThrow("installmentPlan")))
                    }
                }
                db.query("SELECT * FROM payment ORDER BY id").use { cursor ->
                    out.writeInt(cursor.count)
                    while (cursor.moveToNext()) {
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("id")))
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("loanId")))
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("amountMinor")))
                        out.writeUTF(cursor.getString(cursor.getColumnIndexOrThrow("paidOn")))
                        out.writeNullable(cursor.getString(cursor.getColumnIndexOrThrow("note")))
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("createdAt")))
                        out.writeNullableLarge(cursor.getString(cursor.getColumnIndexOrThrow("receiptImageBase64")))
                        val installmentIndex = cursor.getColumnIndexOrThrow("installmentNumber")
                        out.writeBoolean(!cursor.isNull(installmentIndex))
                        if (!cursor.isNull(installmentIndex)) out.writeInt(cursor.getInt(installmentIndex))
                    }
                }
                db.query("SELECT * FROM reminder_rule ORDER BY id").use { cursor ->
                    out.writeInt(cursor.count)
                    while (cursor.moveToNext()) {
                        out.writeLong(cursor.getLong(cursor.getColumnIndexOrThrow("id")))
                        val loanIndex = cursor.getColumnIndexOrThrow("loanId")
                        out.writeBoolean(!cursor.isNull(loanIndex))
                        if (!cursor.isNull(loanIndex)) out.writeLong(cursor.getLong(loanIndex))
                        out.writeInt(cursor.getInt(cursor.getColumnIndexOrThrow("daysBefore")))
                        out.writeInt(cursor.getInt(cursor.getColumnIndexOrThrow("minuteOfDay")))
                        out.writeBoolean(cursor.getInt(cursor.getColumnIndexOrThrow("enabled")) != 0)
                    }
                }
            }
            bytes.toByteArray()
        }
        val encrypted = encrypt(payload, password)
        writeEncryptedToUri(uri, encrypted)
    }

    private fun writeEncryptedToUri(uri: Uri, encrypted: ByteArray) {
        val resolver = context.contentResolver
        var wrote = false

        // Prefer ParcelFileDescriptor with explicit flush + fsync so SAF providers persist bytes reliably.
        runCatching {
            resolver.openFileDescriptor(uri, "rw") ?: resolver.openFileDescriptor(uri, "w")
        }.getOrNull()?.use { pfd ->
            FileOutputStream(pfd.fileDescriptor).use { out ->
                runCatching { out.channel.truncate(0L) }
                out.write(encrypted)
                out.flush()
                runCatching { out.fd.sync() }
                wrote = true
            }
        }

        if (!wrote) {
            val stream = runCatching { resolver.openOutputStream(uri, "w") }.getOrNull()
                ?: runCatching { resolver.openOutputStream(uri) }.getOrNull()
                ?: error("Could not open the selected backup destination.")
            stream.use { out ->
                out.write(encrypted)
                out.flush()
                wrote = true
            }
        }

        // Verify the written file actually has data (guards against OEM SAF providers leaving 0-byte files).
        val writtenSize = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                }
                total
            } ?: -1L
        }.getOrDefault(-1L)

        if (writtenSize == 0L || (writtenSize > 0L && writtenSize < encrypted.size.toLong())) {
            runCatching { DocumentsContract.deleteDocument(resolver, uri) }
            error("Backup file could not be written properly ($writtenSize bytes). Try saving to Downloads or Internal storage.")
        }
    }

    suspend fun import(uri: Uri, password: CharArray) {
        require(password.size >= 8) { "Enter the password used when this backup was created." }
        val encrypted = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not open the selected backup file.")
        require(encrypted.isNotEmpty()) { "This backup file is empty (0 bytes). Please export a new backup." }
        require(encrypted.size <= MAX_BACKUP_BYTES) { "Backup file is too large." }
        val decoded = decrypt(encrypted, password)
        val input = DataInputStream(ByteArrayInputStream(decoded))
        require(input.readUTF() == MAGIC_TEXT) { "This is not a DebtNote backup." }
        val formatVersion = input.readInt()
        require(formatVersion in 1..FORMAT_VERSION) { "This backup format is not supported by this version." }

        val loans = List(input.readCount()) {
            LoanBackup(
                id = input.readLong(), type = input.readUTF(), name = input.readUTF(),
                principal = input.readLong(), totalDue = input.readLong(),
                charges = input.readNullable(), startDate = input.readUTF(), dueDate = input.readUTF(),
                notes = input.readNullable(), reminderMode = input.readUTF(),
                createdAt = input.readLong(), updatedAt = input.readLong(),
                installmentCount = if (formatVersion >= 3) input.readInt() else 1,
                firstInstallmentDate = if (formatVersion >= 3) input.readNullable() else null,
                installmentPlan = if (formatVersion >= 4) input.readNullable() else null
            )
        }
        val payments = List(input.readCount()) {
            val id = input.readLong()
            val loanId = input.readLong()
            val amount = input.readLong()
            val paidOn = input.readUTF()
            val note = input.readNullable()
            val createdAt = input.readLong()
            val receipt = if (formatVersion >= 2) input.readNullableLarge() else null
            val installmentNumber = if (formatVersion >= 5 && input.readBoolean()) input.readInt() else null
            PaymentBackup(id, loanId, amount, paidOn, note, createdAt, receipt, installmentNumber)
        }
        val rules = List(input.readCount()) {
            val id = input.readLong()
            val loanId = if (input.readBoolean()) input.readLong() else null
            RuleBackup(id, loanId, input.readInt(), input.readInt(), input.readBoolean())
        }
        require(input.available() == 0) { "Backup contains unexpected trailing data." }
        val loanIds = loans.mapTo(hashSetOf()) { it.id }
        require(loanIds.size == loans.size && loans.all {
            it.id > 0 && it.principal > 0 && it.totalDue >= it.principal &&
                it.installmentCount in 1..60 &&
                (it.installmentCount == 1 || it.firstInstallmentDate != null) &&
                runCatching { LoanType.valueOf(it.type); ReminderMode.valueOf(it.reminderMode); LocalDate.parse(it.startDate); LocalDate.parse(it.dueDate); it.firstInstallmentDate?.let(LocalDate::parse) }.isSuccess
        }) { "Backup contains invalid loan data." }
        require(payments.map { it.id }.toSet().size == payments.size && payments.all { p ->
            p.id > 0 && p.loanId in loanIds && p.amount > 0 && runCatching { LocalDate.parse(p.paidOn) }.isSuccess
        }) { "Backup contains invalid payment data." }
        val loanTotals = loans.associateBy { it.id }
        val paidByLoan = payments.groupBy { it.loanId }.mapValues { (_, rows) -> rows.sumOf { it.amount } }
        require(paidByLoan.all { (loanId, paid) -> paid <= (loanTotals[loanId]?.totalDue ?: -1L) }) {
            "Backup contains payments above an entry's total due."
        }
        require(rules.map { it.id }.toSet().size == rules.size && rules.all {
            it.id > 0 && it.days in 0..30 && it.minute in 0..1439 && (it.loanId == null || it.loanId in loanIds)
        }) { "Backup contains invalid reminder rules." }

        val db = database.openHelper.writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM payment")
            db.execSQL("DELETE FROM reminder_rule")
            db.execSQL("DELETE FROM loan")
            loans.forEach { loan ->
                db.execSQL(
                    "INSERT INTO loan (id,type,counterpartyName,principalMinor,totalDueMinor,chargesLabel,startDate,dueDate,notes,reminderMode,createdAt,updatedAt,installmentCount,firstInstallmentDate,installmentPlan) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    arrayOf(loan.id, loan.type, loan.name, loan.principal, loan.totalDue, loan.charges,
                        loan.startDate, loan.dueDate, loan.notes, loan.reminderMode, loan.createdAt, loan.updatedAt,
                        loan.installmentCount, loan.firstInstallmentDate, loan.installmentPlan)
                )
            }
            payments.forEach { payment ->
                db.execSQL(
                    "INSERT INTO payment (id,loanId,amountMinor,paidOn,note,createdAt,receiptImageBase64,installmentNumber) VALUES (?,?,?,?,?,?,?,?)",
                    arrayOf(payment.id, payment.loanId, payment.amount, payment.paidOn, payment.note, payment.createdAt, payment.receiptImageBase64, payment.installmentNumber)
                )
            }
            rules.forEach { rule ->
                db.execSQL(
                    "INSERT INTO reminder_rule (id,loanId,daysBefore,minuteOfDay,enabled) VALUES (?,?,?,?,?)",
                    arrayOf(rule.id, rule.loanId, rule.days, rule.minute, if (rule.enabled) 1 else 0)
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        database.invalidationTracker.refreshVersionsAsync()
    }

    private fun encrypt(plain: ByteArray, password: CharArray): ByteArray {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val iv = ByteArray(12).also(SecureRandom()::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plain)
        return ByteArrayOutputStream().use { bytes ->
            DataOutputStream(bytes).use { out ->
                out.write(MAGIC_HEADER)
                out.write(salt)
                out.write(iv)
                out.write(encrypted)
            }
            bytes.toByteArray()
        }
    }

    private fun decrypt(file: ByteArray, password: CharArray): ByteArray {
        require(file.size >= HEADER_SIZE + 16) { "Backup file is incomplete." }
        require(file.copyOfRange(0, MAGIC_HEADER.size).contentEquals(MAGIC_HEADER)) { "Unrecognized backup file." }
        val salt = file.copyOfRange(MAGIC_HEADER.size, MAGIC_HEADER.size + SALT_SIZE)
        val ivStart = MAGIC_HEADER.size + SALT_SIZE
        val iv = file.copyOfRange(ivStart, ivStart + IV_SIZE)
        val encrypted = file.copyOfRange(HEADER_SIZE, file.size)
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
                doFinal(encrypted)
            }
        } catch (_: Exception) {
            throw IllegalArgumentException("Incorrect password or damaged backup file.")
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, 256)
        return try {
            SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private data class LoanBackup(
        val id: Long, val type: String, val name: String, val principal: Long, val totalDue: Long,
        val charges: String?, val startDate: String, val dueDate: String, val notes: String?,
        val reminderMode: String, val createdAt: Long, val updatedAt: Long,
        val installmentCount: Int, val firstInstallmentDate: String?, val installmentPlan: String?
    )
    private data class PaymentBackup(
        val id: Long, val loanId: Long, val amount: Long, val paidOn: String,
        val note: String?, val createdAt: Long, val receiptImageBase64: String?, val installmentNumber: Int?
    )
    private data class RuleBackup(val id: Long, val loanId: Long?, val days: Int, val minute: Int, val enabled: Boolean)

    private fun DataOutputStream.writeNullable(value: String?) {
        writeBoolean(value != null)
        if (value != null) writeUTF(value)
    }
    private fun DataInputStream.readNullable(): String? = if (readBoolean()) readUTF() else null
    private fun DataOutputStream.writeNullableLarge(value: String?) { writeBoolean(value != null); if (value != null) { val bytes = value.toByteArray(Charsets.UTF_8); require(bytes.size <= MAX_RECEIPT_BYTES); writeInt(bytes.size); write(bytes) } }
    private fun DataInputStream.readNullableLarge(): String? { if (!readBoolean()) return null; val size = readInt(); require(size in 1..MAX_RECEIPT_BYTES && size <= available()); val bytes = ByteArray(size); readFully(bytes); return bytes.toString(Charsets.UTF_8) }
    private fun DataInputStream.readCount(): Int = readInt().also {
        require(it in 0..MAX_RECORDS) { "Backup contains an invalid record count." }
    }

    companion object {
        private const val MAGIC_TEXT = "DebtNoteBackup"
        private val MAGIC_HEADER = byteArrayOf(0x44, 0x4E, 0x42, 0x4B, 0x31)
        private const val FORMAT_VERSION = 5
        private const val MAX_RECEIPT_BYTES = 3 * 1024 * 1024
        private const val PBKDF2_ITERATIONS = 210_000
        private const val SALT_SIZE = 16
        private const val IV_SIZE = 12
        private const val HEADER_SIZE = 5 + SALT_SIZE + IV_SIZE
        private const val MAX_RECORDS = 100_000
        private const val MAX_BACKUP_BYTES = 50 * 1024 * 1024
        val DEFAULT_PASSPHRASE: CharArray
            get() = "DebtNote-Offline-AES256-Backup-v2".toCharArray()
    }
}
