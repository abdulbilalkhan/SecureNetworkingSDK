package com.secure.network.sdk;
import java.nio.charset.StandardCharsets; import java.util.Arrays; import java.util.Collections; import java.util.Map;
public final class ApiResponse {
    private final int code; private final String body; private final byte[] bodyBytes; private final Map<String,String> headers; private final String requestId;
    public ApiResponse(int code,String body,Map<String,String> headers){this(code,body,body==null?new byte[0]:body.getBytes(StandardCharsets.UTF_8),headers,null);}
    public ApiResponse(int code,String body,Map<String,String> headers,String requestId){this(code,body,body==null?new byte[0]:body.getBytes(StandardCharsets.UTF_8),headers,requestId);}
    public ApiResponse(int code,String body,byte[] bytes,Map<String,String> headers,String requestId){this.code=code;this.body=body;this.bodyBytes=bytes==null?new byte[0]:Arrays.copyOf(bytes,bytes.length);this.headers=Collections.unmodifiableMap(headers);this.requestId=requestId;}
    public int getCode(){return code;} public String getBody(){return body;} public byte[] getBodyBytes(){return Arrays.copyOf(bodyBytes,bodyBytes.length);} public Map<String,String> getHeaders(){return headers;} public String getRequestId(){return requestId;} public boolean isSuccessful(){return code>=200&&code<300;}
    public <T>T bodyAs(Class<T> type,com.google.gson.Gson gson){return gson.fromJson(body,type);}
}
