package com.bootscreen.debtnote.data.db
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
@Entity(tableName = "payment", foreignKeys = [ForeignKey(entity = LoanEntity::class, parentColumns = ["id"], childColumns = ["loanId"], onDelete = ForeignKey.CASCADE)], indices = [Index(value = ["loanId"])])
data class PaymentEntity(
 @PrimaryKey(autoGenerate = true) val id: Long = 0,
 val loanId: Long,
 val amountMinor: Long,
 val paidOn: LocalDate,
 val note: String? = null,
 val createdAt: Long,
 val receiptImageBase64: String? = null,
 val installmentNumber: Int? = null
)
data class PaymentTotal(val loanId: Long, val paidMinor: Long)
