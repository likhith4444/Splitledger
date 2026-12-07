package com.splitledger.ledger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Turns net balances into a short list of payments.
 * Positive balance = the user is owed money. Negative balance = the user owes money.
 *
 * Greedy algorithm: repeatedly match the largest debtor with the largest creditor.
 * Runs in O(n log n) and produces at most n - 1 transfers.
 */
public final class SettlementCalculator {

    private record Entry(long userId, long amountCents) {
    }

    private static final Comparator<Entry> LARGEST_FIRST =
            Comparator.comparingLong(Entry::amountCents).reversed()
                    .thenComparingLong(Entry::userId);

    private SettlementCalculator() {
    }

    public static List<Transfer> settle(Map<Long, Long> balances) {
        long total = balances.values().stream().mapToLong(Long::longValue).sum();
        if (total != 0) {
            throw new IllegalArgumentException("Balances must sum to zero, but sum to " + total);
        }

        PriorityQueue<Entry> creditors = new PriorityQueue<>(LARGEST_FIRST);
        PriorityQueue<Entry> debtors = new PriorityQueue<>(LARGEST_FIRST);

        for (Map.Entry<Long, Long> balance : balances.entrySet()) {
            long amount = balance.getValue();
            if (amount > 0) {
                creditors.add(new Entry(balance.getKey(), amount));
            } else if (amount < 0) {
                debtors.add(new Entry(balance.getKey(), -amount));
            }
        }

        List<Transfer> transfers = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Entry creditor = creditors.poll();
            Entry debtor = debtors.poll();
            long payment = Math.min(creditor.amountCents(), debtor.amountCents());

            transfers.add(new Transfer(debtor.userId(), creditor.userId(), payment));

            if (creditor.amountCents() > payment) {
                creditors.add(new Entry(creditor.userId(), creditor.amountCents() - payment));
            }
            if (debtor.amountCents() > payment) {
                debtors.add(new Entry(debtor.userId(), debtor.amountCents() - payment));
            }
        }
        return transfers;
    }
}
