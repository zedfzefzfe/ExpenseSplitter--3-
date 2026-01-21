package com.expenseshare.model;

import java.math.BigDecimal;

/**
 * Represents a suggested payment to settle debts.
 */
public class SettlementTransaction {
    private int fromUserId;
    private int toUserId;
    private BigDecimal amount;
    private String currency;

    public SettlementTransaction(int fromUserId, int toUserId, BigDecimal amount, String currency) {
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.amount = amount;
        this.currency = currency;
    }

    public int getFromUserId() {
        return fromUserId;
    }

    public int getToUserId() {
        return toUserId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }
    
    @Override
    public String toString() {
        return String.format("User %d pays User %d: %s %s", fromUserId, toUserId, amount, currency);
    }
}
