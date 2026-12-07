package com.splitledger.expense;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "expense_splits")
public class ExpenseSplit {

    @EmbeddedId
    private ExpenseSplitId id;

    @Column(name = "share_cents", nullable = false)
    private long shareCents;

    protected ExpenseSplit() {
        // required by JPA
    }

    public ExpenseSplit(Long expenseId, Long userId, long shareCents) {
        this.id = new ExpenseSplitId(expenseId, userId);
        this.shareCents = shareCents;
    }

    public ExpenseSplitId getId() { return id; }
    public long getShareCents() { return shareCents; }
}
