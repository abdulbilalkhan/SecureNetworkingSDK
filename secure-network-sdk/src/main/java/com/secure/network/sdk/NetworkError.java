package com.secure.network.sdk;
public final class NetworkError {
    public enum Type { NO_INTERNET, TIMEOUT, SSL, HTTP, PARSING, CANCELLED, UNKNOWN }
    private final Type type; private final String message; private final int httpCode; private final Throwable cause; private final String responseBody, requestId;
    public NetworkError(Type type,String message,int httpCode,Throwable cause){this(type,message,httpCode,cause,null,null);}
    public NetworkError(Type type,String message,int httpCode,Throwable cause,String responseBody){this(type,message,httpCode,cause,responseBody,null);}
    public NetworkError(Type type,String message,int httpCode,Throwable cause,String responseBody,String requestId){this.type=type;this.message=message;this.httpCode=httpCode;this.cause=cause;this.responseBody=responseBody;this.requestId=requestId;}
    public Type getType(){return type;} public String getMessage(){return message;} public int getHttpCode(){return httpCode;} public Throwable getCause(){return cause;} public String getResponseBody(){return responseBody;} public String getRequestId(){return requestId;}
}
