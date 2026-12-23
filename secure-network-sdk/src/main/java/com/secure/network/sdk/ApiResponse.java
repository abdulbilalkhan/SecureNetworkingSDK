package com.secure.network.sdk;

import com.google.gson.Gson;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ApiResponse {
    private static final Gson DEFAULT_GSON = new Gson();

    private final int code;
    private final String body;
    private final byte[] bodyBytes;
    private final Map<String, String> headers;
    private final String requestId;

    public ApiResponse(int code, String body, Map<String, String> headers) {
        this(code, body, body == null ? new byte[0] :
                body.getBytes(StandardCharsets.UTF_8), headers, null);
    }

    public ApiResponse(int code, String body, Map<String, String> headers,
                       String requestId) {
        this(code, body, body == null ? new byte[0] :
                body.getBytes(StandardCharsets.UTF_8), headers, requestId);
    }

    public ApiResponse(int code, String body, byte[] bytes,
                       Map<String, String> headers, String requestId) {
        this.code = code;
        this.body = body;
        this.bodyBytes = bytes == null ? new byte[0] :
                Arrays.copyOf(bytes, bytes.length);
        this.headers = Collections.unmodifiableMap(
                headers == null ? new LinkedHashMap<>() :
                        new LinkedHashMap<>(headers));
        this.requestId = requestId;
    }

    public int getCode() { return code; }
    public String getBody() { return body; }
    public byte[] getBodyBytes() { return Arrays.copyOf(bodyBytes, bodyBytes.length); }
    public Map<String, String> getHeaders() { return headers; }
    public String getRequestId() { return requestId; }
    public boolean isSuccessful() { return code >= 200 && code < 300; }
    public boolean hasBody() { return bodyBytes.length > 0; }

    public String getContentType() {
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if ("content-type".equalsIgnoreCase(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    public <T> T bodyAs(Class<T> type) {
        if (type == null) throw new IllegalArgumentException("Type is required");
        return bodyAs((Type) type);
    }

    public <T> T bodyAs(Type type) {
        if (type == null) throw new IllegalArgumentException("Type is required");
        if (body == null || body.trim().isEmpty()) {
            throw new IllegalStateException("Response has no text body to parse");
        }
        return DEFAULT_GSON.fromJson(body, type);
    }

    public <T> T bodyAs(Class<T> type, Gson gson) {
        if (type == null || gson == null) {
            throw new IllegalArgumentException("Type and Gson are required");
        }
        if (body == null || body.trim().isEmpty()) {
            throw new IllegalStateException("Response has no text body to parse");
        }
        return gson.fromJson(body, type);
    }
}
