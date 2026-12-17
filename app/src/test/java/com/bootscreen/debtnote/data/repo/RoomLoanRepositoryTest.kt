package com.bootscreen.debtnote.data.repo

import com.bootscreen.debtnote.data.db.LoanDao
import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoomLoanRepositoryTest {
    @Test fun insertsAndUpdatesEntries() = runBlocking {
        val dao = FakeLoanDao()
        val repository = RoomLoanRepository(dao)
        val first = sampleLoan()
        val id = repository.save(first)
        assertEquals(1L, id)
        val inserted = repository.get(id)!!
        assertEquals("Asha", inserted.counterpartyName)

        repository.save(inserted.copy(counterpartyName = "Asha Sharma", updatedAt = 2L))
        assertEquals("Asha Sharma", repository.get(id)?.counterpartyName)
    }

    @Test fun rejectsInvalidLoanDataBeforeWriting() = runBlocking {
        val repository = RoomLoanRepository(FakeLoanDao())

        val blankName = runCatching { repository.save(sampleLoan().copy(counterpartyName = "   ")) }.exceptionOrNull()
        val zeroPrincipal = runCatching { repository.save(sampleLoan().copy(principalMinor = 0L)) }.exceptionOrNull()
        val totalBelowPrincipal = runCatching {
            repository.save(sampleLoan().copy(totalDueMinor = 9_999L))
        }.exceptionOrNull()
        val dueBeforeStart = runCatching {
            repository.save(sampleLoan().copy(dueDate = LocalDate.of(2026, 11, 30)))
        }.exceptionOrNull()

        assertEquals(true, blankName is IllegalArgumentException)
        assertEquals(true, zeroPrincipal is IllegalArgumentException)
        assertEquals(true, totalBelowPrincipal is IllegalArgumentException)
        assertEquals(true, dueBeforeStart is IllegalArgumentException)
    }

    @Test fun refusesTotalBelowPaymentsAlreadyRecorded() = runBlocking {
        val dao = FakeLoanDao()
        val repository = RoomLoanRepository(dao)
        val id = repository.save(sampleLoan())
        dao.setPaid(id, 10_501L)

        val error = runCatching {
            repository.save(repository.get(id)!!.copy(totalDueMinor = 10_500L))
        }.exceptionOrNull()

        assertEquals(true, error is IllegalArgumentException)
        assertEquals(10_500L, repository.get(id)?.totalDueMinor)
    }

    @Test fun deleteRemovesOnlyRequestedEntry() = runBlocking {
        val dao = FakeLoanDao()
        val repository = RoomLoanRepository(dao)
        val firstId = repository.save(sampleLoan())
        val secondId = repository.save(sampleLoan().copy(id = 0L, counterpartyName = "Ravi"))
        repository.delete(firstId)
        assertNull(repository.get(firstId))
        assertEquals("Ravi", repository.get(secondId)?.counterpartyName)
    }

    private fun sampleLoan() = LoanEntity(
        type = LoanType.BORROWED,
        counterpartyName = "Asha",
        principalMinor = 10_000,
        totalDueMinor = 10_500,
        startDate = LocalDate.of(2026, 12, 1),
        dueDate = LocalDate.of(2026, 12, 20),
        createdAt = 1L,
        updatedAt = 1L
    )

    private class FakeLoanDao : LoanDao {
        private val records = linkedMapOf<Long, LoanEntity>()
        private val flow = MutableStateFlow<List<LoanEntity>>(emptyList())
        private var nextId = 1L
        private val paidByLoan = mutableMapOf<Long, Long>()
        fun setPaid(loanId: Long, amount: Long) { paidByLoan[loanId] = amount }

        override fun observeAll(): Flow<List<LoanEntity>> = flow
        override fun observeByType(type: LoanType): Flow<List<LoanEntity>> =
            MutableStateFlow(flow.value.filter { it.type == type })

        override suspend fun findById(id: Long): LoanEntity? = records[id]
        override suspend fun totalPaid(loanId: Long): Long = paidByLoan[loanId] ?: 0L
        override suspend fun insert(loan: LoanEntity): Long {
            val id = nextId++
            records[id] = loan.copy(id = id)
            publish()
            return id
        }
        override suspend fun update(loan: LoanEntity) {
            records[loan.id] = loan
            publish()
        }
        override suspend fun delete(loan: LoanEntity) {
            records.remove(loan.id)
            publish()
        }
        private fun publish() { flow.value = records.values.toList() }
    }
}
