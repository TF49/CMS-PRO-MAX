package com.example.cms_android.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cms_android.R;
import com.example.cms_android.auth.CurrentUserResponse;
import com.example.cms_android.auth.User;
import com.example.cms_android.network.ApiService;
import com.example.cms_android.utils.AuthHelper;
import com.example.cms_android.websocket.WebSocketManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UserProfileActivity extends AuthenticatedActivity {

    private ApiService apiService;
    private ExecutorService executorService;

    private ProgressBar progressBar;
    private View contentScroll;
    private TextView tvUsername;
    private TextView tvRole;
    private TextView tvPhone;
    private TextView tvEmail;

    private boolean skipNextResumeLoad = false;

    @Override
    protected void onAuthenticatedCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_user_profile);

        View headerBar = findViewById(R.id.header_bar);
        ViewCompat.setOnApplyWindowInsetsListener(headerBar, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), systemBars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        apiService = new ApiService();
        executorService = Executors.newSingleThreadExecutor();

        initViews();
        setupMenuItems();
        skipNextResumeLoad = true;
        loadUserInfo();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tokenManager == null || !tokenManager.isLoggedIn()) {
            AuthHelper.requireLogin(this, tokenManager);
            return;
        }
        if (skipNextResumeLoad) {
            skipNextResumeLoad = false;
            return;
        }
        loadUserInfo();
    }

    private void initViews() {
        progressBar = findViewById(R.id.progress_bar);
        contentScroll = findViewById(R.id.content_scroll);
        tvUsername = findViewById(R.id.tv_profile_username);
        tvRole = findViewById(R.id.tv_profile_role);
        tvPhone = findViewById(R.id.tv_profile_phone);
        tvEmail = findViewById(R.id.tv_profile_email);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        findViewById(R.id.btn_logout_profile).setOnClickListener(v -> showLogoutConfirmDialog());
    }

    private void setupMenuItems() {
        setupMenuItem(R.id.item_change_password, R.drawable.ic_lock_rounded, "修改密码",
                v -> startActivity(new Intent(this, ChangePasswordActivity.class)));

        setupMenuItem(R.id.item_edit_profile, R.drawable.ic_person_rounded, "编辑资料",
                v -> startActivity(new Intent(this, EditProfileActivity.class)));

        setupMenuItem(R.id.item_about, R.drawable.ic_hospital_rounded, "关于我们", v -> showAboutDialog());
    }

    private void setupMenuItem(int includeId, int iconRes, String title, View.OnClickListener listener) {
        View item = findViewById(includeId);
        ImageView icon = item.findViewById(R.id.iv_setting_icon);
        TextView titleView = item.findViewById(R.id.tv_setting_title);
        icon.setImageResource(iconRes);
        titleView.setText(title);
        item.setOnClickListener(listener);
    }

    private void loadUserInfo() {
        showLoading(true);
        executorService.execute(() -> {
            try {
                CurrentUserResponse response = apiService.getCurrentUser();
                runOnUiThread(() -> {
                    showLoading(false);
                    if (response.isSuccess() && response.getData() != null) {
                        applyUserInfo(response.getData());
                    } else {
                        String message = response.getMessage() != null ? response.getMessage() : "获取用户信息失败";
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                        applyUserInfo(tokenManager.getUserInfo());
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(this, "网络错误，请稍后重试", Toast.LENGTH_SHORT).show();
                    applyUserInfo(tokenManager.getUserInfo());
                });
            }
        });
    }

    private void applyUserInfo(User user) {
        if (user == null) {
            tvUsername.setText("未登录");
            tvRole.setText("普通用户");
            tvPhone.setVisibility(View.GONE);
            tvEmail.setVisibility(View.GONE);
            return;
        }

        tokenManager.saveUserInfo(user);
        if (user.getUsername() != null) {
            tokenManager.saveUsername(user.getUsername());
        }

        tvUsername.setText(user.getUsername() != null ? user.getUsername() : "未知用户");
        tvRole.setText(getRoleName(user.getRole()));

        if (user.getPhone() != null && !user.getPhone().isEmpty()) {
            tvPhone.setText(user.getPhone());
            tvPhone.setVisibility(View.VISIBLE);
        } else {
            tvPhone.setVisibility(View.GONE);
        }

        if (user.getEmail() != null && !user.getEmail().isEmpty()) {
            tvEmail.setText(user.getEmail());
            tvEmail.setVisibility(View.VISIBLE);
        } else {
            tvEmail.setVisibility(View.GONE);
        }
    }

    private String getRoleName(String role) {
        if (role == null) {
            return "未知角色";
        }
        switch (role.toUpperCase()) {
            case "ADMIN":
                return "管理员";
            case "USER":
                return "普通用户";
            default:
                return role;
        }
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("关于我们")
                .setMessage("人口普查管理系统 v1.0.0\n\n基于 Android 原生开发\n\n© 2026 人口普查管理系统")
                .setPositiveButton("确定", null)
                .show();
    }

    private void showLogoutConfirmDialog() {
        new AlertDialog.Builder(this)
                .setTitle("确认退出")
                .setMessage("确定要退出登录吗？")
                .setPositiveButton("确定", (dialog, which) -> logout())
                .setNegativeButton("取消", null)
                .show();
    }

    private void logout() {
        WebSocketManager.getInstance().disconnect();
        tokenManager.clearToken();
        ApiService.setAuthToken(null);

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        contentScroll.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}
