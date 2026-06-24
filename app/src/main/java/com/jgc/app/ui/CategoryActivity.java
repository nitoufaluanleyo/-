package com.jgc.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.jgc.app.R;
import com.jgc.app.data.DiaryLedgerDbHelper;
import com.jgc.app.data.SessionStore;
import com.jgc.app.model.Category;

import java.util.List;

public class CategoryActivity extends Activity {
    private static final String[] FILTER_LABELS = {"全部类别", "只看收入", "只看支出"};
    private static final String[] TYPE_LABELS = {"收入", "支出"};
    private static final String[] COLOR_LABELS = {"松石绿", "森林绿", "海蓝", "珊瑚红", "琥珀橙", "紫罗兰", "咖啡棕"};
    private static final String[] COLOR_VALUES = {"#1D6F73", "#2E8B57", "#3F7ECA", "#E76F51", "#F2A65A", "#7B61FF", "#8D6E63"};

    private DiaryLedgerDbHelper dbHelper;
    private int userId;
    private int selectedCategoryId = -1;

    private Spinner spFilterType;
    private Spinner spCategoryType;
    private Spinner spCategoryColor;
    private EditText etCategoryName;
    private TextView tvCategoryFormTitle;
    private Button btnDeleteCategory;
    private CategoryAdapter categoryAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new DiaryLedgerDbHelper(this);
        userId = getIntent().getIntExtra("user_id", new SessionStore(this).getUserId());
        if (dbHelper.findUserById(userId) == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_category);
        bindViews();
        setupSpinners();
        bindEvents();
        clearForm();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (categoryAdapter != null) {
            loadCategories();
        }
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    private void bindViews() {
        spFilterType = findViewById(R.id.spFilterType);
        spCategoryType = findViewById(R.id.spCategoryType);
        spCategoryColor = findViewById(R.id.spCategoryColor);
        etCategoryName = findViewById(R.id.etCategoryName);
        tvCategoryFormTitle = findViewById(R.id.tvCategoryFormTitle);
        btnDeleteCategory = findViewById(R.id.btnDeleteCategory);

        ListView listCategories = findViewById(R.id.listCategories);
        TextView empty = findViewById(R.id.tvEmptyCategories);
        categoryAdapter = new CategoryAdapter(this);
        listCategories.setAdapter(categoryAdapter);
        listCategories.setEmptyView(empty);
    }

    private void setupSpinners() {
        setSpinnerAdapter(spFilterType, FILTER_LABELS);
        setSpinnerAdapter(spCategoryType, TYPE_LABELS);
        setSpinnerAdapter(spCategoryColor, COLOR_LABELS);
    }

    private void bindEvents() {
        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnMenu = findViewById(R.id.btnCategoryMenu);
        Button btnSaveCategory = findViewById(R.id.btnSaveCategory);
        Button btnClearCategory = findViewById(R.id.btnClearCategory);
        ListView listCategories = findViewById(R.id.listCategories);

        btnBack.setOnClickListener(v -> finish());
        btnMenu.setOnClickListener(v -> showCategoryMenu(btnMenu));
        btnSaveCategory.setOnClickListener(v -> saveCategory());
        btnClearCategory.setOnClickListener(v -> clearForm());
        btnDeleteCategory.setOnClickListener(v -> deleteSelectedCategory());

        spFilterType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadCategories();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spCategoryType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (selectedCategoryId < 0) {
                    spCategoryColor.setSelection(position == 0 ? 1 : 3);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        listCategories.setOnItemClickListener((parent, view, position, id) -> {
            Category category = categoryAdapter.getItem(position);
            selectedCategoryId = category.getId();
            tvCategoryFormTitle.setText("编辑类别");
            etCategoryName.setText(category.getName());
            spCategoryType.setSelection(Category.TYPE_INCOME.equals(category.getType()) ? 0 : 1);
            spCategoryColor.setSelection(findColorIndex(category.getColor()));
            btnDeleteCategory.setEnabled(true);
            Toast.makeText(this, "已选择：" + category.getName(), Toast.LENGTH_SHORT).show();
        });
    }

    private void showCategoryMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor);
        popupMenu.getMenuInflater().inflate(R.menu.menu_category, popupMenu.getMenu());
        popupMenu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_seed_categories) {
                dbHelper.seedDefaultCategories(userId);
                loadCategories();
                Toast.makeText(this, "已补齐默认类别", Toast.LENGTH_SHORT).show();
                return true;
            }
            if (id == R.id.menu_clear_form) {
                clearForm();
                return true;
            }
            return false;
        });
        popupMenu.show();
    }

    private void saveCategory() {
        String name = etCategoryName.getText().toString().trim();
        if (name.length() == 0) {
            etCategoryName.requestFocus();
            Toast.makeText(this, "请输入类别名称", Toast.LENGTH_SHORT).show();
            return;
        }

        String type = spCategoryType.getSelectedItemPosition() == 0 ? Category.TYPE_INCOME : Category.TYPE_EXPENSE;
        String color = COLOR_VALUES[spCategoryColor.getSelectedItemPosition()];

        try {
            if (selectedCategoryId < 0) {
                dbHelper.addCategory(userId, name, type, color, false);
                Toast.makeText(this, "类别已新增", Toast.LENGTH_SHORT).show();
            } else {
                dbHelper.updateCategory(selectedCategoryId, userId, name, type, color);
                Toast.makeText(this, "类别已更新", Toast.LENGTH_SHORT).show();
            }
            clearForm();
            loadCategories();
        } catch (SQLiteConstraintException e) {
            Toast.makeText(this, "同类型下不能重复添加该类别", Toast.LENGTH_SHORT).show();
        } catch (IllegalStateException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteSelectedCategory() {
        if (selectedCategoryId < 0) {
            Toast.makeText(this, "请先从列表选择类别", Toast.LENGTH_SHORT).show();
            return;
        }
        if (dbHelper.categoryHasRecords(selectedCategoryId, userId)) {
            Toast.makeText(this, "该类别已有账目，不能删除", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("删除类别")
                .setMessage("确定删除该类别吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    dbHelper.deleteCategory(selectedCategoryId, userId);
                    clearForm();
                    loadCategories();
                    Toast.makeText(this, "类别已删除", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void loadCategories() {
        String filter = getFilterType();
        List<Category> categories = dbHelper.getCategories(userId, filter);
        categoryAdapter.setCategories(categories);
    }

    private String getFilterType() {
        int position = spFilterType.getSelectedItemPosition();
        if (position == 1) {
            return Category.TYPE_INCOME;
        }
        if (position == 2) {
            return Category.TYPE_EXPENSE;
        }
        return "";
    }

    private void clearForm() {
        selectedCategoryId = -1;
        tvCategoryFormTitle.setText("新增类别");
        etCategoryName.setText("");
        spCategoryType.setSelection(0);
        spCategoryColor.setSelection(1);
        btnDeleteCategory.setEnabled(false);
    }

    private void setSpinnerAdapter(Spinner spinner, String[] data) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, data);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private int findColorIndex(String color) {
        for (int i = 0; i < COLOR_VALUES.length; i++) {
            if (COLOR_VALUES[i].equalsIgnoreCase(color)) {
                return i;
            }
        }
        return 0;
    }
}

