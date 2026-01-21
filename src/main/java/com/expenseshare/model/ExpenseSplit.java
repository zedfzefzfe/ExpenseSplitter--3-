package com.expenseshare.model;

import java.math.BigDecimal;

/**
 * Represents how an expense is split among users.
 */
public class ExpenseSplit {
    private int id;
    private int expenseId;
    private int userId;
    private BigDecimal shareAmount;

    public ExpenseSplit() {}

    public ExpenseSplit(int expenseId, int userId, BigDecimal shareAmount) {
        this.expenseId = expenseId;
        this.userId = userId;
        this.shareAmount = shareAmount;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getExpenseId() {
        return expenseId;
    }

    public void setExpenseId(int expenseId) {
        this.expenseId = expenseId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public BigDecimal getShareAmount() {
        return shareAmount;
    }

    public void setShareAmount(BigDecimal shareAmount) {
        this.shareAmount = shareAmount;
    }
}
