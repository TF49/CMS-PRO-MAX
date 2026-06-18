package com.example.cms_android.activity;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cms_android.utils.AuthHelper;
import com.example.cms_android.utils.TokenManager;

/**
 * 需要登录才能访问的 Activity 基类。
 */
public abstract class AuthenticatedActivity extends AppCompatActivity {

    protected TokenManager tokenManager;

    @Override
    protected final void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tokenManager = new TokenManager(this);
        if (!AuthHelper.requireLogin(this, tokenManager)) {
            return;
        }
        onAuthenticatedCreate(savedInstanceState);
    }

    protected abstract void onAuthenticatedCreate(Bundle savedInstanceState);
}
