package com.secure.network.sdk;
import org.junit.Test;
import static org.junit.Assert.*;
public class SecureNetworkConfigTest {
    private static final String PIN1="sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    private static final String PIN2="sha256/BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=";
    @Test public void acceptsHttpsAndTwoPins(){SecureNetworkConfig c=new SecureNetworkConfig.Builder().environment(Environment.UAT).baseUrl("https://uat.example.test/").primaryPin(PIN1).backupPin(PIN2).build();assertEquals(Environment.UAT,c.getEnvironment());}
    @Test(expected=IllegalArgumentException.class) public void rejectsHttp(){new SecureNetworkConfig.Builder().baseUrl("http://example.test/").primaryPin(PIN1).backupPin(PIN2).build();}
    @Test(expected=IllegalArgumentException.class) public void rejectsPinningWithoutBackup(){new SecureNetworkConfig.Builder().baseUrl("https://example.test/").primaryPin(PIN1).build();}
    @Test(expected=IllegalArgumentException.class) public void rejectsBaseUrlWithoutTrailingSlash(){new SecureNetworkConfig.Builder().baseUrl("https://example.test").primaryPin(PIN1).backupPin(PIN2).build();}
    @Test public void allowsPinningDisabledForControlledLocalTesting(){SecureNetworkConfig c=new SecureNetworkConfig.Builder().baseUrl("https://example.test/").enableSslPinning(false).build();assertFalse(c.isLoggingEnabled());}
}
