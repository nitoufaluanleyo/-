package com.jgc.app.model;

public class Category {
    public static final String TYPE_INCOME = "income";
    public static final String TYPE_EXPENSE = "expense";

    private final int id;
    private final int userId;
    private final String name;
    private final String type;
    private final String color;
    private final boolean defaultCategory;

    public Category(int id, int userId, String name, String type, String color, boolean defaultCategory) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.type = type;
        this.color = color;
        this.defaultCategory = defaultCategory;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getColor() {
        return color;
    }

    public boolean isDefaultCategory() {
        return defaultCategory;
    }

    public String getTypeLabel() {
        return TYPE_INCOME.equals(type) ? "收入" : "支出";
    }

    @Override
    public String toString() {
        return name;
    }
}

