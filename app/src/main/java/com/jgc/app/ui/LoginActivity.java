package com.jgc.app.ui;

import android.content.Intent;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import android.app.Activity;

import com.jgc.app.R;
import com.jgc.app.data.DiaryLedgerDbHelper;
import com.jgc.app.data.SessionStore;
import com.jgc.app.model.User;

public class LoginActivity extends Activity {
    private DiaryLedgerDbHelper dbHelper;
    private SessionStore sessionStore;
    private EditText etUsername;
    private EditText etPassword;
    private CheckBox cbRemember;
    private TextView tvLoginTip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new DiaryLedgerDbHelper(this);
        sessionStore = new SessionStore(this);

        if (savedInstanceState == null && tryAutoLogin()) {
            return;
        }

        setContentView(R.layout.activity_login);
        bindViews();
        bindEvents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (etUsername != null && etUsername.getText().length() == 0) {
            etUsername.setText(sessionStore.getUsername());
        }
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    private void bindViews() {
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        tvLoginTip = findViewById(R.id.tvLoginTip);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnRegister = findViewById(R.id.btnRegister);

        etUsername.setText(sessionStore.getUsername());
        cbRemember.setChecked(sessionStore.isRememberLogin());

        btnLogin.setOnClickListener(v -> login());
        btnRegister.setOnClickListener(v -> register());
    }

    private void bindEvents() {
        cbRemember.setOnCheckedChangeListener((buttonView, isChecked) -> {
            String tip = isChecked
                    ? "免密码登录会保存用户名和登录令牌，下次打开自动进入首页。"
                    : "关闭后只保留最近输入的用户名。";
            tvLoginTip.setText(tip);
        });

        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                login();
                return true;
            }
            return false;
        });
    }

    private boolean tryAutoLogin() {
        if (!sessionStore.isRememberLogin()) {
            return false;
        }
        int userId = sessionStore.getUserId();
        User user = dbHelper.findUserById(userId);
        String savedHash = sessionStore.getAuthHash();
        if (user != null && savedHash.equals(dbHelper.getPasswordHash(userId))) {
            Toast.makeText(this, "已免密码登录", Toast.LENGTH_SHORT).show();
            openMain(user);
            return true;
        }
        sessionStore.clearAutoLogin();
        return false;
    }

    private void login() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();
        if (!validateInput(username, password)) {
            return;
        }

        User user = dbHelper.login(username, password);
        if (user == null) {
            Toast.makeText(this, "用户名或密码错误", Toast.LENGTH_SHORT).show();
            return;
        }

        sessionStore.saveLogin(
                user.getId(),
                user.getUsername(),
                dbHelper.getPasswordHash(user.getId()),
                cbRemember.isChecked()
        );
        openMain(user);
    }

    private void register() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();
        if (!validateInput(username, password)) {
            return;
        }

        try {
            long userId = dbHelper.registerUser(username, password);
            User user = dbHelper.findUserById((int) userId);
            if (user == null) {
                Toast.makeText(this, "注册失败，请重试", Toast.LENGTH_SHORT).show();
                return;
            }
            sessionStore.saveLogin(
                    user.getId(),
                    user.getUsername(),
                    dbHelper.getPasswordHash(user.getId()),
                    cbRemember.isChecked()
            );
            Toast.makeText(this, "注册成功，已生成默认类别", Toast.LENGTH_SHORT).show();
            openMain(user);
        } catch (SQLiteConstraintException e) {
            Toast.makeText(this, "用户名已存在或格式不符合要求", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean validateInput(String username, String password) {
        if (username.length() < 3 || username.length() > 20) {
            etUsername.requestFocus();
            Toast.makeText(this, "用户名需要3-20位", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (password.length() < 6) {
            etPassword.requestFocus();
            Toast.makeText(this, "密码至少6位", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void openMain(User user) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("user_id", user.getId());
        intent.putExtra("username", user.getUsername());
        startActivity(intent);
        finish();
    }
}

