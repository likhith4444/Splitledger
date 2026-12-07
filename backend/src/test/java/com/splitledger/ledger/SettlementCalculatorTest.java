package com.splitledger.ledger;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettlementCalculatorTest {

    @Test
    void tripExampleNeedsOnePayment() {
        // Alex paid $90, Ben $60, Chris $30. Fair share $60 each.
        Map<Long, Long> balances = Map.of(1L, 3000L, 2L, 0L, 3L, -3000L);

        List<Transfer> transfers = SettlementCalculator.settle(balances);

        assertThat(transfers).containsExactly(new Transfer(3L, 1L, 3000L));
    }

    @Test
    void noPaymentsWhenEveryoneIsEven() {
        assertThat(SettlementCalculator.settle(Map.of(1L, 0L, 2L, 0L))).isEmpty();
        assertThat(SettlementCalculator.settle(Map.of())).isEmpty();
    }

    @Test
    void matchesLargestDebtorWithLargestCreditor() {
        Map<Long, Long> balances = new LinkedHashMap<>();
        balances.put(1L, 5000L);
        balances.put(2L, 1000L);
        balances.put(3L, -2000L);
        balances.put(4L, -4000L);

        List<Transfer> transfers = SettlementCalculator.settle(balances);

        assertThat(transfers).containsExactly(
                new Transfer(4L, 1L, 4000L),
                new Transfer(3L, 1L, 1000L),
                new Transfer(3L, 2L, 1000L));
    }

    @Test
    void randomGroupsAlwaysSettleToZeroWithAtMostNMinusOnePayments() {
        Random random = new Random(42);

        for (int run = 0; run < 500; run++) {
            int people = 2 + random.nextInt(9);
            Map<Long, Long> balances = new HashMap<>();
            long runningTotal = 0;
            for (long id = 1; id < people; id++) {
                long amount = random.nextInt(20001) - 10000;
                balances.put(id, amount);
                runningTotal += amount;
            }
            balances.put((long) people, -runningTotal);

            List<Transfer> transfers = SettlementCalculator.settle(balances);

            Map<Long, Long> after = new HashMap<>(balances);
            for (Transfer t : transfers) {
                assertThat(t.amountCents()).isPositive();
                after.merge(t.fromUserId(), t.amountCents(), Long::sum);
                after.merge(t.toUserId(), -t.amountCents(), Long::sum);
            }
            assertThat(after.values()).allMatch(balance -> balance == 0);
            assertThat(transfers.size()).isLessThanOrEqualTo(people - 1);
        }
    }

    @Test
    void rejectsBalancesThatDoNotSumToZero() {
        assertThatThrownBy(() -> SettlementCalculator.settle(Map.of(1L, 100L, 2L, -50L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sum to 50");
    }
}
