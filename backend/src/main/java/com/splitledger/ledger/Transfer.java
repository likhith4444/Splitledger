package com.splitledger.ledger;

/** One suggested payment: fromUserId pays toUserId the given amount in cents. */
public record Transfer(long fromUserId, long toUserId, long amountCents) {
}
