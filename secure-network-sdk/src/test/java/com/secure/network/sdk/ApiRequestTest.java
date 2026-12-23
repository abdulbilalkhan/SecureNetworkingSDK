package com.secure.network.sdk;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
public class ApiRequestTest {
    @Test public void buildsRelativeRequestWithQueryAndHeaders(){ApiRequest r=new ApiRequest.Builder().method(HttpMethod.GET).endpoint("v1/profile").queryParam("page","2").header("Accept","application/json").build();assertEquals("v1/profile",r.endpoint);assertEquals("2",r.query.get("page"));}
    @Test(expected=IllegalArgumentException.class) public void rejectsAbsoluteUrl(){new ApiRequest.Builder().endpoint("https://evil.example/").build();}
    @Test(expected=IllegalArgumentException.class) public void rejectsPathTraversal(){new ApiRequest.Builder().endpoint("v1/../admin").build();}
    @Test public void encodesFormFields(){Map<String,String> m=new LinkedHashMap<>();m.put("a b","x+y");ApiRequest r=new ApiRequest.Builder().endpoint("login").formUrlEncoded(m).build();assertTrue(r.body.contains("a+b=x%2By"));}
}
