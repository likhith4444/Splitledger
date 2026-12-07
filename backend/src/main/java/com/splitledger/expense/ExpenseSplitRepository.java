package com.splitledger.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ExpenseSplitRepository extends JpaRepository<ExpenseSplit, ExpenseSplitId> {

    /** Total owed (shares) per user in a group: rows of [userId, sumCents]. */
    @Query("""
            select s.id.userId, sum(s.shareCents)
            from ExpenseSplit s, Expense e
            where e.id = s.id.expenseId and e.groupId = :groupId
            group by s.id.userId
            """)
    List<Object[]> totalShareByUser(@Param("groupId") Long groupId);

    /** Number of participants per expense: rows of [expenseId, count]. */
    @Query("""
            select s.id.expenseId, count(s)
            from ExpenseSplit s
            where s.id.expenseId in :expenseIds
            group by s.id.expenseId
            """)
    List<Object[]> countByExpense(@Param("expenseIds") Collection<Long> expenseIds);

    @Modifying
    @Query("delete from ExpenseSplit s where s.id.expenseId = :expenseId")
    void deleteByExpenseId(@Param("expenseId") Long expenseId);
}
