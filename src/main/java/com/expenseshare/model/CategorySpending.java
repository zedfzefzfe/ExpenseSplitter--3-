package com.expenseshare.model;

public class CategorySpending {
    private String categoryName;
    private String categoryColor;
    private String iconLiteral;
    private double totalAmount;
    private int transactionCount;
    private double percentage;

    public CategorySpending() {
    }

    public CategorySpending(String categoryName, String categoryColor, String iconLiteral, double totalAmount,
            int transactionCount, double percentage) {
        this.categoryName = categoryName;
        this.categoryColor = categoryColor;
        this.iconLiteral = iconLiteral;
        this.totalAmount = totalAmount;
        this.transactionCount = transactionCount;
        this.percentage = percentage;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategoryColor() {
        return categoryColor;
    }

    public void setCategoryColor(String categoryColor) {
        this.categoryColor = categoryColor;
    }

    public String getIconLiteral() {
        return iconLiteral;
    }

    public void setIconLiteral(String iconLiteral) {
        this.iconLiteral = iconLiteral;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public int getTransactionCount() {
        return transactionCount;
    }

    public void setTransactionCount(int transactionCount) {
        this.transactionCount = transactionCount;
    }

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }
}
