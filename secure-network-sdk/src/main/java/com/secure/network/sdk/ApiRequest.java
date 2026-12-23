package com.secure.network.sdk;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Request data. Endpoints are relative to the configured trusted base URL. */
public final class ApiRequest {
    final HttpMethod method; final String endpoint, body, contentType; final Map<String,String> headers, query;
    final File uploadFile; final String uploadField; final boolean binaryResponse;
    private ApiRequest(Builder b){ method=b.method; endpoint=b.endpoint; body=b.body; contentType=b.contentType; headers=Collections.unmodifiableMap(new LinkedHashMap<>(b.headers)); query=Collections.unmodifiableMap(new LinkedHashMap<>(b.query)); uploadFile=b.uploadFile; uploadField=b.uploadField; binaryResponse=b.binaryResponse; }
    public static final class Builder {
        private HttpMethod method=HttpMethod.GET; private String endpoint, body, contentType="application/json; charset=utf-8";
        private final Map<String,String> headers=new LinkedHashMap<>(), query=new LinkedHashMap<>(); private File uploadFile; private String uploadField="file"; private boolean binaryResponse=false;
        public Builder method(HttpMethod v){ if(v==null) throw new IllegalArgumentException("method required"); method=v; return this; }
        public Builder endpoint(String v){ endpoint=v; return this; }
        public Builder header(String k,String v){ if(k==null||v==null) throw new IllegalArgumentException("header key/value required"); headers.put(k,v); return this; }
        public Builder queryParam(String k,String v){ if(k==null||v==null) throw new IllegalArgumentException("query key/value required"); query.put(k,v); return this; }
        public Builder jsonBody(String json){ body=json; contentType="application/json; charset=utf-8"; return this; }
        public Builder rawBody(String value,String mime){ body=value; contentType=mime; return this; }
        public Builder multipartFile(String field,File file){ uploadField=field; uploadFile=file; return this; }
        /** Preserve response bytes for images, PDFs and other binary payloads. */
        public Builder expectBinaryResponse(){ binaryResponse=true; return this; }
        public Builder formUrlEncoded(Map<String,String> fields){ StringBuilder s=new StringBuilder(); try { for(Map.Entry<String,String> e:fields.entrySet()){ if(s.length()>0)s.append('&'); s.append(java.net.URLEncoder.encode(e.getKey(),"UTF-8")).append('=').append(java.net.URLEncoder.encode(e.getValue(),"UTF-8")); } } catch(java.io.UnsupportedEncodingException impossible){ throw new AssertionError(impossible); } body=s.toString(); contentType="application/x-www-form-urlencoded; charset=utf-8"; return this; }
        public ApiRequest build(){ if(endpoint==null||endpoint.trim().isEmpty()) throw new IllegalArgumentException("endpoint is required"); if(endpoint.contains("://")||endpoint.startsWith("//")||endpoint.contains("..")||endpoint.startsWith("/")) throw new IllegalArgumentException("Use a safe relative endpoint without traversal or leading slash"); if(uploadFile!=null&&(!uploadFile.isFile()||!uploadFile.canRead())) throw new IllegalArgumentException("Upload file must exist and be readable"); return new ApiRequest(this); }
    }
}
