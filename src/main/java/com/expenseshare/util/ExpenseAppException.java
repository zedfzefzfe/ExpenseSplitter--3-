package com.expenseshare.util;

public class ExpenseAppException extends Exception {
    public ExpenseAppException(String message) {
        super(message);
    }

    public ExpenseAppException(String message, Throwable cause) {
        super(message, cause);
    }
}
