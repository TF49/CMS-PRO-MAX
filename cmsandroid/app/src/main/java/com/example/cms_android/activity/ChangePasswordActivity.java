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
import com.example.cms_android.auth.ApiMessageResponse;
import com.example.cms_android.auth.ChangePasswordRequest;
import com.example.cms_android.network.ApiService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChangePasswordActivity extends AuthenticatedActivity {

    private ApiService apiService;
    private ExecutorService executorService;

    private TextInputEditText etOldPassword;
    private TextInputEditText etNewPassword;
    private TextInputEditText etConfirmPassword;
    private ProgressBar progressBar;
    private View contentScroll;
    private MaterialButton btnSubmit;

    @Override
    protected void onAuthenticatedCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_change_password);

        View headerBar = findViewById(R.id.header_bar);
        ViewCompat.setOnApplyWindowInsetsListener(headerBar, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), systemBars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        apiService = new ApiService();
        executorService = Executors.newSingleThreadExecutor();

        etOldPassword = findViewById(R.id.et_old_password);
        etNewPassword = findViewById(R.id.et_new_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        progressBar = findViewById(R.id.progress_bar);
        contentScroll = findViewById(R.id.content_scroll);
        btnSubmit = findViewById(R.id.btn_submit);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        btnSubmit.setOnClickListener(v -> submitChangePassword());
    }

    private void submitChangePassword() {
        String oldPassword = getText(etOldPassword);
        String newPassword = getText(etNewPassword);
        String confirmPassword = getText(etConfirmPassword);

        if (!validateForm(oldPassword, newPassword, confirmPassword)) {
            return;
        }

        showLoading(true);
        ChangePasswordRequest request = new ChangePasswordRequest(oldPassword, newPassword);

        executorService.execute(() -> {
            try {
                ApiMessageResponse response = apiService.changePassword(request);
                runOnUiThread(() -> {
                    showLoading(false);
                    if (response.isSuccess()) {
                        Toast.makeText(this, "密码修改成功", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        String message = response.getMessage() != null ? response.getMessage() : "密码修改失败";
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

    private boolean validateForm(String oldPassword, String newPassword, String confirmPassword) {
        if (oldPassword.isEmpty()) {
            Toast.makeText(this, "当前密码不能为空", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (newPassword.isEmpty()) {
            Toast.makeText(this, "新密码不能为空", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (newPassword.length() < 6 || newPassword.length() > 20) {
            Toast.makeText(this, "新密码长度必须在6-20个字符之间", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (newPassword.equals(oldPassword)) {
            Toast.makeText(this, "新密码不能与当前密码相同", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (confirmPassword.isEmpty()) {
            Toast.makeText(this, "确认密码不能为空", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!newPassword.equals(confirmPassword)) {
            Toast.makeText(this, "两次输入的密码不一致", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (contentScroll != null) {
            contentScroll.setVisibility(show ? View.GONE : View.VISIBLE);
        }
        btnSubmit.setEnabled(!show);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}
