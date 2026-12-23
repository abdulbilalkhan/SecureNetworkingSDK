package com.secure.network.sdk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Immutable per-environment transport and security configuration. */
public final class SecureNetworkConfig {
    final Environment environment; final String baseUrl; final boolean logs, pinning;
    final long connectMs, readMs, writeMs, callMs; final List<String> pins; final byte[] privateCa;
    private SecureNetworkConfig(Builder b) {
        environment=b.environment; baseUrl=b.baseUrl; logs=b.logs; pinning=b.pinning;
        connectMs=b.connectMs; readMs=b.readMs; writeMs=b.writeMs; callMs=b.callMs;
        pins=Collections.unmodifiableList(new ArrayList<>(b.pins));
        privateCa=b.privateCa == null ? null : b.privateCa.clone();
    }
    public Environment getEnvironment(){ return environment; }
    public String getBaseUrl(){ return baseUrl; }
    public boolean isLoggingEnabled(){ return logs; }
    public static final class Builder {
        private Environment environment=Environment.UAT; private String baseUrl;
        private boolean logs=false, pinning=true; private long connectMs=15000, readMs=30000, writeMs=30000, callMs=60000;
        private final List<String> pins=new ArrayList<>(); private byte[] privateCa;
        public Builder environment(Environment v){ if(v==null) throw new IllegalArgumentException("environment required"); environment=v; return this; }
        public Builder baseUrl(String v){ baseUrl=v; return this; }
        /** Logging is opt-in. Never log authorization headers, bodies, or full URLs. */
        public Builder enableLogs(boolean v){ logs=v; return this; }
        public Builder enableSslPinning(boolean v){ pinning=v; return this; }
        public Builder connectTimeout(long seconds){ connectMs=TimeUnit.SECONDS.toMillis(seconds); return this; }
        public Builder readTimeout(long seconds){ readMs=TimeUnit.SECONDS.toMillis(seconds); return this; }
        public Builder writeTimeout(long seconds){ writeMs=TimeUnit.SECONDS.toMillis(seconds); return this; }
        public Builder callTimeout(long seconds){ callMs=TimeUnit.SECONDS.toMillis(seconds); return this; }
        public Builder primaryPin(String v){ addPin(v); return this; }
        public Builder backupPin(String v){ addPin(v); return this; }
        private void addPin(String v){ if(v!=null&&!v.trim().isEmpty()) pins.add(v.trim()); }
        /** Optional PEM/DER CA certificate bytes. System trust remains enabled; this adds a private CA. */
        public Builder additionalTrustedCa(byte[] pemOrDer){ privateCa=pemOrDer==null?null:pemOrDer.clone(); return this; }
        public SecureNetworkConfig build(){
            if(baseUrl==null || !baseUrl.startsWith("https://")) throw new IllegalArgumentException("baseUrl must use HTTPS");
            okhttp3.HttpUrl parsed=okhttp3.HttpUrl.parse(baseUrl);
            if(parsed==null || parsed.host().isEmpty() || !parsed.username().isEmpty() || !parsed.password().isEmpty()) throw new IllegalArgumentException("Invalid baseUrl");
            if(!baseUrl.endsWith("/")) throw new IllegalArgumentException("baseUrl must end with /");
            if(connectMs<=0||readMs<=0||writeMs<=0||callMs<=0) throw new IllegalArgumentException("Timeouts must be positive");
            if(pinning && pins.size()<2) throw new IllegalArgumentException("Provide primary and backup SHA-256 public-key pins");
            for(String p:pins) if(!p.matches("sha256/[A-Za-z0-9+/]{43}=?")) throw new IllegalArgumentException("Pins must be sha256/<base64 SHA-256 public-key hash>");
            return new SecureNetworkConfig(this);
        }
    }
}
