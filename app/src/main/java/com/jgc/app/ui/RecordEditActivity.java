package com.jgc.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.jgc.app.R;
import com.jgc.app.data.DiaryLedgerDbHelper;
import com.jgc.app.data.SessionStore;
import com.jgc.app.model.Category;
import com.jgc.app.model.LedgerRecord;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecordEditActivity extends Activity {
    private static final String[] TYPE_LABELS = {"收入", "支出"};

    private DiaryLedgerDbHelper dbHelper;
    private int userId;
    private int recordId = -1;
    private int pendingCategoryId = -1;
    private String recordDate;

    private TextView tvEditTitle;
    private TextView tvRecordDate;
    private EditText etRecordTitle;
    private EditText etAmount;
    private EditText etMemo;
    private Spinner spRecordType;
    private Spinner spRecordCategory;
    private Button btnDeleteRecord;
    private ArrayAdapter<Category> categoryAdapter;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new DiaryLedgerDbHelper(this);
        userId = getIntent().getIntExtra("user_id", new SessionStore(this).getUserId());
        recordId = getIntent().getIntExtra("record_id", -1);
        if (dbHelper.findUserById(userId) == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_record_edit);
        bindViews();
        setupTypeSpinner();
        bindEvents();

        if (savedInstanceState != null) {
            recordDate = savedInstanceState.getString("record_date", today());
        } else {
            recordDate = today();
            loadRecordIfNeeded();
        }
        tvRecordDate.setText(recordDate);
        btnDeleteRecord.setVisibility(recordId > 0 ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (spRecordType != null) {
            loadCategorySpinner();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("record_date", recordDate);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    private void bindViews() {
        tvEditTitle = findViewById(R.id.tvEditTitle);
        tvRecordDate = findViewById(R.id.tvRecordDate);
        etRecordTitle = findViewById(R.id.etRecordTitle);
        etAmount = findViewById(R.id.etAmount);
        etMemo = findViewById(R.id.etMemo);
        spRecordType = findViewById(R.id.spRecordType);
        spRecordCategory = findViewById(R.id.spRecordCategory);
        btnDeleteRecord = findViewById(R.id.btnDeleteRecord);
        tvEditTitle.setText(recordId > 0 ? "编辑账目" : "新增账目");
    }

    private void setupTypeSpinner() {
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, TYPE_LABELS);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spRecordType.setAdapter(typeAdapter);

        categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spRecordCategory.setAdapter(categoryAdapter);
    }

    private void bindEvents() {
        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnPickDate = findViewById(R.id.btnPickDate);
        Button btnSaveRecord = findViewById(R.id.btnSaveRecord);

        btnBack.setOnClickListener(v -> finish());
        btnPickDate.setOnClickListener(v -> pickDate());
        tvRecordDate.setOnClickListener(v -> pickDate());
        btnSaveRecord.setOnClickListener(v -> saveRecord());
        btnDeleteRecord.setOnClickListener(v -> deleteRecord());

        spRecordType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadCategorySpinner();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void loadRecordIfNeeded() {
        if (recordId <= 0) {
            spRecordType.setSelection(1);
            return;
        }

        LedgerRecord record = dbHelper.getRecord(recordId, userId);
        if (record == null) {
            Toast.makeText(this, "账目不存在", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        etRecordTitle.setText(record.getTitle());
        etAmount.setText(String.format(Locale.CHINA, "%.2f", record.getAmount()));
        etMemo.setText(record.getMemo());
        recordDate = record.getRecordDate();
        pendingCategoryId = record.getCategoryId();
        spRecordType.setSelection(record.isIncome() ? 0 : 1);
    }

    private void loadCategorySpinner() {
        String type = getSelectedType();
        List<Category> categories = dbHelper.getCategories(userId, type);
        categoryAdapter.clear();
        categoryAdapter.addAll(categories);
        categoryAdapter.notifyDataSetChanged();

        if (pendingCategoryId > 0) {
            for (int i = 0; i < categoryAdapter.getCount(); i++) {
                if (categoryAdapter.getItem(i).getId() == pendingCategoryId) {
                    spRecordCategory.setSelection(i);
                    pendingCategoryId = -1;
                    return;
                }
            }
        }
    }

    private void saveRecord() {
        String title = etRecordTitle.getText().toString().trim();
        String amountText = etAmount.getText().toString().trim();
        String memo = etMemo.getText().toString().trim();

        if (title.length() == 0) {
            etRecordTitle.requestFocus();
            Toast.makeText(this, "请输入账目标题", Toast.LENGTH_SHORT).show();
            return;
        }
        if (amountText.length() == 0) {
            etAmount.requestFocus();
            Toast.makeText(this, "请输入金额", Toast.LENGTH_SHORT).show();
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            etAmount.requestFocus();
            Toast.makeText(this, "金额格式不正确", Toast.LENGTH_SHORT).show();
            return;
        }
        if (amount <= 0) {
            etAmount.requestFocus();
            Toast.makeText(this, "金额必须大于0", Toast.LENGTH_SHORT).show();
            return;
        }
        if (categoryAdapter.getCount() == 0) {
            Toast.makeText(this, "请先到类别管理中添加类别", Toast.LENGTH_SHORT).show();
            return;
        }

        Category category = (Category) spRecordCategory.getSelectedItem();
        String type = getSelectedType();
        try {
            if (recordId > 0) {
                dbHelper.updateRecord(recordId, userId, category.getId(), type, title, amount, recordDate, memo);
                Toast.makeText(this, "账目已更新", Toast.LENGTH_SHORT).show();
            } else {
                dbHelper.addRecord(userId, category.getId(), type, title, amount, recordDate, memo);
                Toast.makeText(this, "账目已新增", Toast.LENGTH_SHORT).show();
            }
            finish();
        } catch (SQLiteConstraintException e) {
            Toast.makeText(this, "保存失败，请检查类别与金额", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteRecord() {
        if (recordId <= 0) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("删除账目")
                .setMessage("确定删除这笔账目吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    dbHelper.deleteRecord(recordId, userId);
                    Toast.makeText(this, "账目已删除", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }

    private void pickDate() {
        Calendar calendar = Calendar.getInstance();
        try {
            Date date = dateFormat.parse(recordDate);
            if (date != null) {
                calendar.setTime(date);
            }
        } catch (ParseException ignored) {
        }

        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, dayOfMonth);
                    recordDate = dateFormat.format(picked.getTime());
                    tvRecordDate.setText(recordDate);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private String getSelectedType() {
        return spRecordType.getSelectedItemPosition() == 0 ? Category.TYPE_INCOME : Category.TYPE_EXPENSE;
    }

    private String today() {
        return dateFormat.format(new Date());
    }
}

