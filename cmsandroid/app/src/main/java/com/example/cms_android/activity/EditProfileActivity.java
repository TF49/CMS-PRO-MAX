package com.example.cms_android.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cms_android.R;
import com.example.cms_android.auth.CurrentUserResponse;
import com.example.cms_android.auth.ProfileUpdateRequest;
import com.example.cms_android.auth.User;
import com.example.cms_android.network.ApiService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class EditProfileActivity extends AuthenticatedActivity {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private ApiService apiService;
    private ExecutorService executorService;

    private TextInputEditText etUsername;
    private TextInputEditText etPhone;
    private TextInputEditText etEmail;
    private ProgressBar progressBar;
    private View contentScroll;
    private MaterialButton btnSave;

    @Override
    protected void onAuthenticatedCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);

        View headerBar = findViewById(R.id.header_bar);
        ViewCompat.setOnApplyWindowInsetsListener(headerBar, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), systemBars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        apiService = new ApiService();
        executorService = Executors.newSingleThreadExecutor();

        etUsername = findViewById(R.id.et_username);
        etPhone = findViewById(R.id.et_phone);
        etEmail = findViewById(R.id.et_email);
        progressBar = findViewById(R.id.progress_bar);
        contentScroll = findViewById(R.id.content_scroll);
        btnSave = findViewById(R.id.btn_save);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveProfile());

        loadUserInfo();
    }

    private void loadUserInfo() {
        showLoading(true);
        executorService.execute(() -> {
            try {
                CurrentUserResponse response = apiService.getCurrentUser();
                runOnUiThread(() -> {
                    showLoading(false);
                    if (response.isSuccess() && response.getData() != null) {
                        fillForm(response.getData());
                    } else {
                        fillForm(tokenManager.getUserInfo());
                        String message = response.getMessage() != null ? response.getMessage() : "获取用户信息失败";
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    showLoading(false);
                    fillForm(tokenManager.getUserInfo());
                    Toast.makeText(this, "网络错误，请稍后重试", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void fillForm(User user) {
        if (user == null) {
            return;
        }
        etUsername.setText(user.getUsername() != null ? user.getUsername() : "");
        etPhone.setText(user.getPhone() != null ? user.getPhone() : "");
        etEmail.setText(user.getEmail() != null ? user.getEmail() : "");
    }

    private void saveProfile() {
        String username = getText(etUsername);
        String phone = getText(etPhone);
        String email = getText(etEmail);

        if (!validateForm(username, phone, email)) {
            return;
        }

        showLoading(true);
        ProfileUpdateRequest request = new ProfileUpdateRequest(username, phone, email);

        executorService.execute(() -> {
            try {
                CurrentUserResponse response = apiService.updateProfile(request);
                runOnUiThread(() -> {
                    showLoading(false);
                    if (response.isSuccess()) {
                        if (response.getData() != null) {
                            syncLocalUserInfo(response.getData());
                        }
                        Toast.makeText(this, "资料保存成功", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        String message = response.getMessage() != null ? response.getMessage() : "资料保存失败";
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(this, "网络错误，请稍后重试", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void syncLocalUserInfo(User user) {
        tokenManager.saveUserInfo(user);
        if (user.getUsername() != null) {
            tokenManager.saveUsername(user.getUsername());
        }
    }

    private boolean validateForm(String username, String phone, String email) {
        if (username.isEmpty()) {
            Toast.makeText(this, "用户名不能为空", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (username.length() < 3 || username.length() > 20) {
            Toast.makeText(this, "用户名长度必须在3-20个字符之间", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            Toast.makeText(this, "请输入正确的手机号", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            Toast.makeText(this, "请输入正确的邮箱地址", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        contentScroll.setVisibility(show ? View.GONE : View.VISIBLE);
        btnSave.setEnabled(!show);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}
