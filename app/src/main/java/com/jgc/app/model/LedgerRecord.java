package com.jgc.app.model;

public class LedgerRecord {
    private final int id;
    private final int userId;
    private final int categoryId;
    private final String type;
    private final String title;
    private final double amount;
    private final String recordDate;
    private final String memo;
    private final String categoryName;
    private final String categoryColor;

    public LedgerRecord(
            int id,
            int userId,
            int categoryId,
            String type,
            String title,
            double amount,
            String recordDate,
            String memo,
            String categoryName,
            String categoryColor
    ) {
        this.id = id;
        this.userId = userId;
        this.categoryId = categoryId;
        this.type = type;
        this.title = title;
        this.amount = amount;
        this.recordDate = recordDate;
        this.memo = memo;
        this.categoryName = categoryName;
        this.categoryColor = categoryColor;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public double getAmount() {
        return amount;
    }

    public String getRecordDate() {
        return recordDate;
    }

    public String getMemo() {
        return memo;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getCategoryColor() {
        return categoryColor;
    }

    public boolean isIncome() {
        return Category.TYPE_INCOME.equals(type);
    }
}

