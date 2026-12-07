package com.splitledger.group;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExpenseGroupRepository extends JpaRepository<ExpenseGroup, Long> {

    @Query("""
            select g from ExpenseGroup g
            where g.id in (select m.id.groupId from GroupMember m where m.id.userId = :userId)
            order by g.createdAt desc, g.id desc
            """)
    List<ExpenseGroup> findAllForUser(@Param("userId") Long userId);
}
