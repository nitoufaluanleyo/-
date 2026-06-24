package com.jgc.app.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.jgc.app.R;
import com.jgc.app.data.DiaryLedgerDbHelper;
import com.jgc.app.data.SessionStore;
import com.jgc.app.model.Category;
import com.jgc.app.model.LedgerRecord;
import com.jgc.app.model.User;

import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private DiaryLedgerDbHelper dbHelper;
    private SessionStore sessionStore;
    private int userId;
    private String currentFilter = "";

    private TextView tvWelcome;
    private TextView tvBalance;
    private TextView tvIncome;
    private TextView tvExpense;
    private EditText etSearch;
    private Button btnFilterAll;
    private Button btnFilterIncome;
    private Button btnFilterExpense;
    private LedgerRecordAdapter recordAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new DiaryLedgerDbHelper(this);
        sessionStore = new SessionStore(this);

        userId = getIntent().getIntExtra("user_id", sessionStore.getUserId());
        if (!ensureUser()) {
            return;
        }

        setContentView(R.layout.activity_main);
        bindViews();
        bindEvents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (recordAdapter != null) {
            refresh();
        }
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    private boolean ensureUser() {
        User user = dbHelper.findUserById(userId);
        if (user == null) {
            sessionStore.clearAutoLogin();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return false;
        }
        return true;
    }

    private void bindViews() {
        User user = dbHelper.findUserById(userId);
        tvWelcome = findViewById(R.id.tvWelcome);
        tvBalance = findViewById(R.id.tvBalance);
        tvIncome = findViewById(R.id.tvIncome);
        tvExpense = findViewById(R.id.tvExpense);
        etSearch = findViewById(R.id.etSearch);
        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterIncome = findViewById(R.id.btnFilterIncome);
        btnFilterExpense = findViewById(R.id.btnFilterExpense);
        ListView listRecords = findViewById(R.id.listRecords);
        TextView empty = findViewById(R.id.tvEmptyRecords);

        tvWelcome.setText(user == null ? "欢迎回来" : user.getUsername() + "，欢迎回来");
        recordAdapter = new LedgerRecordAdapter(this);
        listRecords.setAdapter(recordAdapter);
        listRecords.setEmptyView(empty);
    }

    private void bindEvents() {
        Button btnAddRecord = findViewById(R.id.btnAddRecord);
        ImageButton btnMenu = findViewById(R.id.btnMenu);
        ListView listRecords = findViewById(R.id.listRecords);

        btnAddRecord.setOnClickListener(v -> openRecordEditor(-1));
        btnFilterAll.setOnClickListener(v -> setFilter(""));
        btnFilterIncome.setOnClickListener(v -> setFilter(Category.TYPE_INCOME));
        btnFilterExpense.setOnClickListener(v -> setFilter(Category.TYPE_EXPENSE));

        listRecords.setOnItemClickListener((parent, view, position, id) -> {
            LedgerRecord record = recordAdapter.getItem(position);
            openRecordEditor(record.getId());
        });

        btnMenu.setOnClickListener(v -> showMainMenu(btnMenu));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadRecords();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void showMainMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor);
        popupMenu.getMenuInflater().inflate(R.menu.menu_main, popupMenu.getMenu());
        popupMenu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_add_record) {
                openRecordEditor(-1);
                return true;
            }
            if (id == R.id.menu_categories) {
                openCategoryManager();
                return true;
            }
            if (id == R.id.menu_logout) {
                sessionStore.clearAutoLogin();
                Toast.makeText(this, "已退出登录", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return true;
            }
            return false;
        });
        popupMenu.show();
    }

    private void refresh() {
        double[] summary = dbHelper.getSummary(userId);
        double income = summary[0];
        double expense = summary[1];
        double balance = income - expense;

        tvBalance.setText("结余 " + money(balance));
        tvIncome.setText("收入 " + money(income));
        tvExpense.setText("支出 " + money(expense));
        loadRecords();
        updateFilterButtons();
    }

    private void loadRecords() {
        String keyword = etSearch == null ? "" : etSearch.getText().toString();
        List<LedgerRecord> records = dbHelper.getRecords(userId, currentFilter, keyword);
        recordAdapter.setRecords(records);
    }

    private void setFilter(String filter) {
        currentFilter = filter;
        updateFilterButtons();
        loadRecords();
    }

    private void updateFilterButtons() {
        styleFilter(btnFilterAll, currentFilter.length() == 0);
        styleFilter(btnFilterIncome, Category.TYPE_INCOME.equals(currentFilter));
        styleFilter(btnFilterExpense, Category.TYPE_EXPENSE.equals(currentFilter));
    }

    private void styleFilter(Button button, boolean selected) {
        if (selected) {
            button.setBackgroundResource(R.drawable.bg_chip_selected);
            button.setTextColor(0xffffffff);
        } else {
            button.setBackgroundResource(R.drawable.bg_chip);
            button.setTextColor(0xff162124);
        }
    }

    private void openRecordEditor(int recordId) {
        Intent intent = new Intent(this, RecordEditActivity.class);
        intent.putExtra("user_id", userId);
        if (recordId > 0) {
            intent.putExtra("record_id", recordId);
        }
        startActivity(intent);
    }

    private void openCategoryManager() {
        Intent intent = new Intent(this, CategoryActivity.class);
        intent.putExtra("user_id", userId);
        startActivity(intent);
    }

    private String money(double amount) {
        return String.format(Locale.CHINA, "¥%.2f", amount);
    }
}

