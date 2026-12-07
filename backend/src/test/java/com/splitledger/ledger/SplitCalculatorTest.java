package com.splitledger.ledger;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SplitCalculatorTest {

    @Test
    void splitsEvenlyWhenAmountDivides() {
        Map<Long, Long> shares = SplitCalculator.splitEqually(9000, List.of(1L, 2L, 3L));

        assertThat(shares).containsExactly(
                Map.entry(1L, 3000L), Map.entry(2L, 3000L), Map.entry(3L, 3000L));
    }

    @Test
    void givesLeftoverCentsToLowestUserIds() {
        Map<Long, Long> shares = SplitCalculator.splitEqually(1000, List.of(3L, 1L, 2L));

        assertThat(shares).containsExactly(
                Map.entry(1L, 334L), Map.entry(2L, 333L), Map.entry(3L, 333L));
    }

    @Test
    void sharesAlwaysAddUpToTheTotal() {
        for (long amount = 1; amount <= 500; amount++) {
            for (int people = 1; people <= 7; people++) {
                List<Long> ids = new ArrayList<>();
                for (long id = 1; id <= people; id++) {
                    ids.add(id);
                }
                long sum = SplitCalculator.splitEqually(amount, ids).values().stream()
                        .mapToLong(Long::longValue).sum();
                assertThat(sum).isEqualTo(amount);
            }
        }
    }

    @Test
    void ignoresDuplicateParticipants() {
        Map<Long, Long> shares = SplitCalculator.splitEqually(600, List.of(1L, 2L, 2L));

        assertThat(shares).containsExactly(Map.entry(1L, 300L), Map.entry(2L, 300L));
    }

    @Test
    void rejectsZeroOrNegativeAmounts() {
        assertThatThrownBy(() -> SplitCalculator.splitEqually(0, List.of(1L)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SplitCalculator.splitEqually(-100, List.of(1L)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsEmptyParticipants() {
        assertThatThrownBy(() -> SplitCalculator.splitEqually(100, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
