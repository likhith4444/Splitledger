package com.splitledger.ledger;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Splits an amount equally between participants, exact to the cent.
 * Leftover cents go to the participants with the lowest user ids, so results are deterministic
 * and the shares always add up to the original amount.
 */
public final class SplitCalculator {

    private SplitCalculator() {
    }

    public static Map<Long, Long> splitEqually(long amountCents, Collection<Long> userIds) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (userIds == null || userIds.isEmpty()) {
            throw new IllegalArgumentException("At least one participant is required");
        }

        List<Long> participants = userIds.stream().distinct().sorted().toList();
        int count = participants.size();
        long baseShare = amountCents / count;
        long remainder = amountCents % count;

        Map<Long, Long> shares = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            long extraCent = i < remainder ? 1 : 0;
            shares.put(participants.get(i), baseShare + extraCent);
        }
        return shares;
    }
}
