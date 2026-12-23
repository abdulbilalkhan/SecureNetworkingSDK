package com.secure.network.sdk;

import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import org.junit.Test;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class ApiResponseTest {

    static final class User {
        String name;
        int age;
    }

    @Test
    public void preservesPlainStringBody() {
        ApiResponse response = new ApiResponse(200, "accepted", null);
        assertEquals("accepted", response.getBody());
        assertTrue(response.isSuccessful());
        assertTrue(response.hasBody());
    }

    @Test
    public void parsesJsonIntoModelClass() {
        ApiResponse response = new ApiResponse(
                200, "{\"name\":\"Asha\",\"age\":30}", null);
        User user = response.bodyAs(User.class);
        assertEquals("Asha", user.name);
        assertEquals(30, user.age);
    }

    @Test
    public void parsesGenericListUsingTypeToken() {
        ApiResponse response = new ApiResponse(
                200,
                "[{\"name\":\"Asha\",\"age\":30},{\"name\":\"Ravi\",\"age\":28}]",
                null);
        Type listType = new TypeToken<List<User>>() { }.getType();
        List<User> users = response.bodyAs(listType);
        assertEquals(2, users.size());
        assertEquals("Ravi", users.get(1).name);
    }

    @Test
    public void handlesBinaryResponseDefensively() {
        byte[] payload = new byte[] {1, 2, 3};
        ApiResponse response = new ApiResponse(200, null, payload, null, "req-1");
        payload[0] = 9;
        assertNull(response.getBody());
        assertArrayEquals(new byte[] {1, 2, 3}, response.getBodyBytes());
        assertEquals("req-1", response.getRequestId());
        assertTrue(response.hasBody());
    }

    @Test
    public void rejectsParsingAnEmptyBody() {
        ApiResponse response = new ApiResponse(204, "", null);
        assertFalse(response.hasBody());
        try {
            response.bodyAs(User.class);
            fail("Expected empty-body parsing to fail");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("no text body"));
        }
    }

    @Test
    public void rejectsMalformedJson() {
        ApiResponse response = new ApiResponse(200, "{invalid}", null);
        try {
            response.bodyAs(User.class);
            fail("Expected malformed JSON to fail");
        } catch (JsonSyntaxException expected) {
            // Expected.
        }
    }

    @Test
    public void safelyCopiesAndExposesHeaders() {
        Map<String, String> source = new java.util.LinkedHashMap<>();
        source.put("Content-Type", "application/json; charset=utf-8");
        ApiResponse response = new ApiResponse(200, "{}", source);
        source.put("X-Changed", "yes");
        assertEquals("application/json; charset=utf-8", response.getContentType());
        assertFalse(response.getHeaders().containsKey("X-Changed"));
        try {
            response.getHeaders().put("X-Test", "no");
            fail("Expected immutable headers");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    @Test
    public void acceptsNullHeaders() {
        ApiResponse response = new ApiResponse(200, "ok", null);
        assertNotNull(response.getHeaders());
        assertTrue(response.getHeaders().isEmpty());
        assertNull(response.getContentType());
    }
}
