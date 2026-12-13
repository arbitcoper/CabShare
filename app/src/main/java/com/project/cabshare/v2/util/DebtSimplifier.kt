package com.project.cabshare.v2.util

import com.project.cabshare.v2.domain.model.Expense
import kotlin.math.min

data class DebtTransfer(
    val fromUid: String,
    val toUid: String,
    val amountPaise: Long
)

/**
 * Computes minimum cash-flow settlements across a ride's expenses in integer paise (INR).
 */
object DebtSimplifier {

    fun calculateNetBalancesPaise(expenses: List<Expense>): Map<String, Long> {
        val net = mutableMapOf<String, Long>()
        for (expense in expenses) {
            if (expense.amountPaise <= 0L) continue
            net[expense.paidByUid] = (net[expense.paidByUid] ?: 0L) + expense.amountPaise
            for ((uid, share) in expense.splits) {
                net[uid] = (net[uid] ?: 0L) - share
            }
        }
        return net
    }

    fun simplifyDebts(expenses: List<Expense>): List<DebtTransfer> {
        val net = calculateNetBalancesPaise(expenses)
        val debtors = net.entries
            .filter { it.value < 0L }
            .map { it.key to -it.value }
            .sortedByDescending { it.second }
            .toMutableList()
        val creditors = net.entries
            .filter { it.value > 0L }
            .map { it.key to it.value }
            .sortedByDescending { it.second }
            .toMutableList()

        val transfers = mutableListOf<DebtTransfer>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val (debtorUid, oweAmount) = debtors[i]
            val (creditorUid, owedAmount) = creditors[j]
            val settle = min(oweAmount, owedAmount)
            if (settle > 0L) {
                transfers.add(DebtTransfer(fromUid = debtorUid, toUid = creditorUid, amountPaise = settle))
            }
            val remOwe = oweAmount - settle
            val remOwed = owedAmount - settle
            if (remOwe == 0L) i++ else debtors[i] = debtorUid to remOwe
            if (remOwed == 0L) j++ else creditors[j] = creditorUid to remOwed
        }
        return transfers
    }
}
