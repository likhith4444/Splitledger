package com.splitledger.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByGroupIdOrderByCreatedAtDescIdDesc(Long groupId);

    /** Total paid per user in a group: rows of [userId, sumCents]. */
    @Query("select e.paidBy, sum(e.amountCents) from Expense e where e.groupId = :groupId group by e.paidBy")
    List<Object[]> totalPaidByUser(@Param("groupId") Long groupId);
}
