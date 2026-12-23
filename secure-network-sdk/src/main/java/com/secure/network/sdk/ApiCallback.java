package com.secure.network.sdk;

public interface ApiCallback {
    void onSuccess(ApiResponse response);
    void onError(NetworkError error);
}
