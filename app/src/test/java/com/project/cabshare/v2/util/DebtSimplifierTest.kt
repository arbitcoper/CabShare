package com.project.cabshare.v2.util

import com.project.cabshare.v2.domain.model.Expense
import com.project.cabshare.v2.domain.model.SplitType
import org.junit.Assert.assertEquals
import org.junit.Test

class DebtSimplifierTest {

    @Test
    fun `simplifyDebts minimizes transactions across multiple expenses`() {
        val expenses = listOf(
            Expense(
                expenseId = "e1",
                paidByUid = "u1",
                title = "Airport Cab",
                amountPaise = 60000L, // Rs 600
                splitType = SplitType.EQUAL,
                splits = mapOf("u1" to 20000L, "u2" to 20000L, "u3" to 20000L)
            ),
            Expense(
                expenseId = "e2",
                paidByUid = "u2",
                title = "Toll",
                amountPaise = 15000L, // Rs 150
                splitType = SplitType.EQUAL,
                splits = mapOf("u1" to 5000L, "u2" to 5000L, "u3" to 5000L)
            )
        )

        val transfers = DebtSimplifier.simplifyDebts(expenses)
        // u1 net: +600 - 250 = +350; u2 net: +150 - 250 = -100; u3 net: -250
        assertEquals(2, transfers.size)
        val totalToU1 = transfers.filter { it.toUid == "u1" }.sumOf { it.amountPaise }
        assertEquals(35000L, totalToU1)
    }
}
