package com.bootscreen.debtnote.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bootscreen.debtnote.core.designsystem.CoinBuddyIllustration
import com.bootscreen.debtnote.core.designsystem.DebtNoteCard
import com.bootscreen.debtnote.core.designsystem.LocalDebtNoteAccents
import com.bootscreen.debtnote.core.designsystem.LockBuddyIllustration
import com.bootscreen.debtnote.core.designsystem.PillPrimaryButton
import com.bootscreen.debtnote.core.designsystem.PillSecondaryButton

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val accents = LocalDebtNoteAccents.current
    var page by remember { mutableIntStateOf(0) }
    val pages = listOf(
        "Keep every repayment clear" to "Track money you've borrowed and lent with calm balances, due dates, and payment history.",
        "Your data stays yours" to "Everything lives offline on this device inside an encrypted database. No accounts, no cloud, no tracking."
    )

    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DebtNoteCard(
            cornerRadius = 28.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.Start
            ) {
                if (page == 0) {
                    CoinBuddyIllustration(size = 88.dp)
                } else {
                    LockBuddyIllustration(size = 88.dp)
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    "DEBTNOTE",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (page == 0) accents.orange else accents.lavender
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    pages[page].first,
                    style = MaterialTheme.typography.displaySmall
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    pages[page].second,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(26.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { index ->
                        Surface(
                            color = if (index == page) MaterialTheme.colorScheme.primary else accents.pill,
                            shape = CircleShape
                        ) {
                            Spacer(Modifier.height(6.dp).width(if (index == page) 28.dp else 10.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        PillPrimaryButton(
            text = if (page == pages.lastIndex) "Get started" else "Continue",
            onClick = { if (page == pages.lastIndex) onComplete() else page++ },
            modifier = Modifier.fillMaxWidth()
        )
        if (page == 0) {
            Spacer(Modifier.height(10.dp))
            PillSecondaryButton(
                text = "Skip introduction",
                onClick = onComplete,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
