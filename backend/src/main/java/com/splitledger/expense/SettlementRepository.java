package com.splitledger.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    /** Total sent per user in a group: rows of [userId, sumCents]. */
    @Query("select s.fromUser, sum(s.amountCents) from Settlement s where s.groupId = :groupId group by s.fromUser")
    List<Object[]> totalSentByUser(@Param("groupId") Long groupId);

    /** Total received per user in a group: rows of [userId, sumCents]. */
    @Query("select s.toUser, sum(s.amountCents) from Settlement s where s.groupId = :groupId group by s.toUser")
    List<Object[]> totalReceivedByUser(@Param("groupId") Long groupId);
}
