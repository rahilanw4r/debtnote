package com.bootscreen.debtnote.di

import com.bootscreen.debtnote.data.repo.LoanRepository
import com.bootscreen.debtnote.data.repo.RoomLoanRepository
import com.bootscreen.debtnote.data.repo.PaymentRepository
import com.bootscreen.debtnote.data.repo.RoomPaymentRepository
import com.bootscreen.debtnote.data.repo.ReminderRuleRepository
import com.bootscreen.debtnote.data.repo.RoomReminderRuleRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindLoanRepository(implementation: RoomLoanRepository): LoanRepository
    @Binds @Singleton abstract fun bindPaymentRepository(implementation: RoomPaymentRepository): PaymentRepository
    @Binds @Singleton abstract fun bindReminderRuleRepository(implementation: RoomReminderRuleRepository): ReminderRuleRepository
}
