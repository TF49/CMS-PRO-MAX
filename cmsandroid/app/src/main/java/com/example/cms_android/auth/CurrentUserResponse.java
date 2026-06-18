package com.example.cms_android.auth;

public class CurrentUserResponse {
    private int code;
    private String message;
    private User data;

    public CurrentUserResponse() {
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public User getData() {
        return data;
    }

    public void setData(User data) {
        this.data = data;
    }

    public boolean isSuccess() {
        return code == 200;
    }
}
