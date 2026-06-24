package com.jgc.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.jgc.app.model.Category;
import com.jgc.app.model.LedgerRecord;
import com.jgc.app.model.User;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DiaryLedgerDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "diary_ledger.db";
    private static final int DB_VERSION = 1;

    public DiaryLedgerDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "username TEXT NOT NULL UNIQUE CHECK(length(username) BETWEEN 3 AND 20), " +
                "password_hash TEXT NOT NULL CHECK(length(password_hash) = 64), " +
                "salt TEXT NOT NULL, " +
                "nickname TEXT NOT NULL DEFAULT '', " +
                "created_at TEXT NOT NULL" +
                ")");

        db.execSQL("CREATE TABLE categories (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "name TEXT NOT NULL CHECK(length(name) > 0), " +
                "type TEXT NOT NULL CHECK(type IN ('income', 'expense')), " +
                "color TEXT NOT NULL DEFAULT '#1D6F73', " +
                "is_default INTEGER NOT NULL DEFAULT 0 CHECK(is_default IN (0, 1)), " +
                "created_at TEXT NOT NULL, " +
                "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE, " +
                "UNIQUE(user_id, name, type)" +
                ")");

        db.execSQL("CREATE TABLE records (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "category_id INTEGER NOT NULL, " +
                "type TEXT NOT NULL CHECK(type IN ('income', 'expense')), " +
                "title TEXT NOT NULL CHECK(length(title) > 0), " +
                "amount REAL NOT NULL CHECK(amount > 0), " +
                "record_date TEXT NOT NULL, " +
                "memo TEXT DEFAULT '', " +
                "created_at TEXT NOT NULL, " +
                "updated_at TEXT NOT NULL, " +
                "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE RESTRICT" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS records");
        db.execSQL("DROP TABLE IF EXISTS categories");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    public long registerUser(String username, String password) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            String salt = PasswordUtil.createSalt();
            ContentValues values = new ContentValues();
            values.put("username", username);
            values.put("nickname", username);
            values.put("salt", salt);
            values.put("password_hash", PasswordUtil.sha256(salt, password));
            values.put("created_at", now());
            long userId = db.insertOrThrow("users", null, values);
            seedDefaultCategories(db, (int) userId);
            db.setTransactionSuccessful();
            return userId;
        } finally {
            db.endTransaction();
        }
    }

    public User login(String username, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                "users",
                new String[]{"id", "username", "nickname", "password_hash", "salt"},
                "username=?",
                new String[]{username},
                null,
                null,
                null
        );
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            String salt = cursor.getString(cursor.getColumnIndexOrThrow("salt"));
            String savedHash = cursor.getString(cursor.getColumnIndexOrThrow("password_hash"));
            String inputHash = PasswordUtil.sha256(salt, password);
            if (!savedHash.equals(inputHash)) {
                return null;
            }
            return readUser(cursor);
        } finally {
            cursor.close();
        }
    }

    public User findUserById(int userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                "users",
                new String[]{"id", "username", "nickname"},
                "id=?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null
        );
        try {
            return cursor.moveToFirst() ? readUser(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    public String getPasswordHash(int userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                "users",
                new String[]{"password_hash"},
                "id=?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null
        );
        try {
            return cursor.moveToFirst() ? cursor.getString(0) : "";
        } finally {
            cursor.close();
        }
    }

    public void seedDefaultCategories(int userId) {
        seedDefaultCategories(getWritableDatabase(), userId);
    }

    public List<Category> getCategories(int userId, String type) {
        SQLiteDatabase db = getReadableDatabase();
        String selection = "user_id=?";
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));
        if (type != null && type.length() > 0) {
            selection += " AND type=?";
            args.add(type);
        }

        Cursor cursor = db.query(
                "categories",
                new String[]{"id", "user_id", "name", "type", "color", "is_default"},
                selection,
                args.toArray(new String[0]),
                null,
                null,
                "CASE type WHEN 'income' THEN 0 ELSE 1 END, name ASC"
        );
        try {
            List<Category> categories = new ArrayList<>();
            while (cursor.moveToNext()) {
                categories.add(readCategory(cursor));
            }
            return categories;
        } finally {
            cursor.close();
        }
    }

    public Category getCategory(int categoryId, int userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                "categories",
                new String[]{"id", "user_id", "name", "type", "color", "is_default"},
                "id=? AND user_id=?",
                new String[]{String.valueOf(categoryId), String.valueOf(userId)},
                null,
                null,
                null
        );
        try {
            return cursor.moveToFirst() ? readCategory(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    public long addCategory(int userId, String name, String type, String color, boolean isDefault) {
        ContentValues values = categoryValues(userId, name, type, color, isDefault);
        values.put("created_at", now());
        return getWritableDatabase().insertOrThrow("categories", null, values);
    }

    public boolean updateCategory(int categoryId, int userId, String name, String type, String color) {
        Category current = getCategory(categoryId, userId);
        if (current == null) {
            return false;
        }
        if (!current.getType().equals(type) && categoryHasRecords(categoryId, userId)) {
            throw new IllegalStateException("已有账目的类别不能切换收入/支出类型");
        }
        ContentValues values = categoryValues(userId, name, type, color, current.isDefaultCategory());
        return getWritableDatabase().update(
                "categories",
                values,
                "id=? AND user_id=?",
                new String[]{String.valueOf(categoryId), String.valueOf(userId)}
        ) > 0;
    }

    public boolean deleteCategory(int categoryId, int userId) {
        return getWritableDatabase().delete(
                "categories",
                "id=? AND user_id=?",
                new String[]{String.valueOf(categoryId), String.valueOf(userId)}
        ) > 0;
    }

    public boolean categoryHasRecords(int categoryId, int userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM records WHERE category_id=? AND user_id=?",
                new String[]{String.valueOf(categoryId), String.valueOf(userId)}
        );
        try {
            return cursor.moveToFirst() && cursor.getInt(0) > 0;
        } finally {
            cursor.close();
        }
    }

    public long addRecord(int userId, int categoryId, String type, String title, double amount, String recordDate, String memo) {
        ensureCategoryMatches(userId, categoryId, type);
        ContentValues values = recordValues(userId, categoryId, type, title, amount, recordDate, memo);
        values.put("created_at", now());
        values.put("updated_at", now());
        return getWritableDatabase().insertOrThrow("records", null, values);
    }

    public boolean updateRecord(int recordId, int userId, int categoryId, String type, String title, double amount, String recordDate, String memo) {
        ensureCategoryMatches(userId, categoryId, type);
        ContentValues values = recordValues(userId, categoryId, type, title, amount, recordDate, memo);
        values.put("updated_at", now());
        return getWritableDatabase().update(
                "records",
                values,
                "id=? AND user_id=?",
                new String[]{String.valueOf(recordId), String.valueOf(userId)}
        ) > 0;
    }

    public boolean deleteRecord(int recordId, int userId) {
        return getWritableDatabase().delete(
                "records",
                "id=? AND user_id=?",
                new String[]{String.valueOf(recordId), String.valueOf(userId)}
        ) > 0;
    }

    public LedgerRecord getRecord(int recordId, int userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT r.id, r.user_id, r.category_id, r.type, r.title, r.amount, " +
                        "r.record_date, r.memo, c.name AS category_name, c.color AS category_color " +
                        "FROM records r INNER JOIN categories c ON r.category_id=c.id " +
                        "WHERE r.id=? AND r.user_id=?",
                new String[]{String.valueOf(recordId), String.valueOf(userId)}
        );
        try {
            return cursor.moveToFirst() ? readRecord(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    public List<LedgerRecord> getRecords(int userId, String type, String keyword) {
        SQLiteDatabase db = getReadableDatabase();
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT r.id, r.user_id, r.category_id, r.type, r.title, r.amount, ");
        sql.append("r.record_date, r.memo, c.name AS category_name, c.color AS category_color ");
        sql.append("FROM records r INNER JOIN categories c ON r.category_id=c.id ");
        sql.append("WHERE r.user_id=? ");
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));

        if (type != null && type.length() > 0) {
            sql.append("AND r.type=? ");
            args.add(type);
        }
        if (keyword != null && keyword.trim().length() > 0) {
            sql.append("AND (r.title LIKE ? OR r.memo LIKE ? OR c.name LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql.append("ORDER BY r.record_date DESC, r.id DESC");

        Cursor cursor = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        try {
            List<LedgerRecord> records = new ArrayList<>();
            while (cursor.moveToNext()) {
                records.add(readRecord(cursor));
            }
            return records;
        } finally {
            cursor.close();
        }
    }

    public double[] getSummary(int userId) {
        double income = 0;
        double expense = 0;
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT type, COALESCE(SUM(amount), 0) FROM records WHERE user_id=? GROUP BY type",
                new String[]{String.valueOf(userId)}
        );
        try {
            while (cursor.moveToNext()) {
                String type = cursor.getString(0);
                if (Category.TYPE_INCOME.equals(type)) {
                    income = cursor.getDouble(1);
                } else if (Category.TYPE_EXPENSE.equals(type)) {
                    expense = cursor.getDouble(1);
                }
            }
            return new double[]{income, expense};
        } finally {
            cursor.close();
        }
    }

    private User readUser(Cursor cursor) {
        return new User(
                cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("username")),
                cursor.getString(cursor.getColumnIndexOrThrow("nickname"))
        );
    }

    private Category readCategory(Cursor cursor) {
        return new Category(
                cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                cursor.getInt(cursor.getColumnIndexOrThrow("user_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                cursor.getString(cursor.getColumnIndexOrThrow("type")),
                cursor.getString(cursor.getColumnIndexOrThrow("color")),
                cursor.getInt(cursor.getColumnIndexOrThrow("is_default")) == 1
        );
    }

    private LedgerRecord readRecord(Cursor cursor) {
        return new LedgerRecord(
                cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                cursor.getInt(cursor.getColumnIndexOrThrow("user_id")),
                cursor.getInt(cursor.getColumnIndexOrThrow("category_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("type")),
                cursor.getString(cursor.getColumnIndexOrThrow("title")),
                cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
                cursor.getString(cursor.getColumnIndexOrThrow("record_date")),
                cursor.getString(cursor.getColumnIndexOrThrow("memo")),
                cursor.getString(cursor.getColumnIndexOrThrow("category_name")),
                cursor.getString(cursor.getColumnIndexOrThrow("category_color"))
        );
    }

    private ContentValues categoryValues(int userId, String name, String type, String color, boolean isDefault) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("name", name);
        values.put("type", type);
        values.put("color", color);
        values.put("is_default", isDefault ? 1 : 0);
        return values;
    }

    private ContentValues recordValues(int userId, int categoryId, String type, String title, double amount, String recordDate, String memo) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("category_id", categoryId);
        values.put("type", type);
        values.put("title", title);
        values.put("amount", amount);
        values.put("record_date", recordDate);
        values.put("memo", memo == null ? "" : memo);
        return values;
    }

    private void ensureCategoryMatches(int userId, int categoryId, String type) {
        Category category = getCategory(categoryId, userId);
        if (category == null || !category.getType().equals(type)) {
            throw new SQLiteConstraintException("类别不属于当前用户或类型不匹配");
        }
    }

    private void seedDefaultCategories(SQLiteDatabase db, int userId) {
        String[][] defaults = new String[][]{
                {Category.TYPE_INCOME, "工资", "#2E8B57"},
                {Category.TYPE_INCOME, "奖金", "#43A047"},
                {Category.TYPE_INCOME, "兼职", "#00897B"},
                {Category.TYPE_INCOME, "利息", "#3F7ECA"},
                {Category.TYPE_EXPENSE, "娱乐", "#D15B45"},
                {Category.TYPE_EXPENSE, "教育", "#7B61FF"},
                {Category.TYPE_EXPENSE, "交通", "#F2A65A"},
                {Category.TYPE_EXPENSE, "购物", "#C94C4C"},
                {Category.TYPE_EXPENSE, "生活用品", "#8D6E63"},
                {Category.TYPE_EXPENSE, "餐饮", "#E76F51"}
        };
        for (String[] item : defaults) {
            ContentValues values = categoryValues(userId, item[1], item[0], item[2], true);
            values.put("created_at", now());
            db.insertWithOnConflict("categories", null, values, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date());
    }
}

