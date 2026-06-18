package com.example.cms_android.utils;

import android.app.Activity;
import android.content.Intent;

import com.example.cms_android.activity.LoginActivity;
import com.example.cms_android.network.ApiService;

public final class AuthHelper {

    private AuthHelper() {
    }

    public static boolean requireLogin(Activity activity, TokenManager tokenManager) {
        if (tokenManager == null || !tokenManager.isLoggedIn()) {
            Intent intent = new Intent(activity, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            activity.finish();
            return false;
        }

        ApiService.setAuthToken(tokenManager.getToken());
        return true;
    }
}
