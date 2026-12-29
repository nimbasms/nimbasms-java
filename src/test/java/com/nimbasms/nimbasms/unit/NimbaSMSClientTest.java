package com.nimbasms.nimbasms.unit;

import com.nimbasms.nimbasms.NimbaSMSClient;
import okhttp3.Credentials;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("unit")
class NimbaSMSClientTest {

    @Test
    void shouldInitializeWithDefaultBaseUrlAndBasicAuthToken() {
        NimbaSMSClient client = new NimbaSMSClient("test-sid", "test-secret");

        assertEquals(NimbaSMSClient.DEFAULT_BASE_URL, client.getBaseUrl());
        assertEquals(Credentials.basic("test-sid", "test-secret"), client.getToken());
        assertNotNull(client.getAccount());
        assertNotNull(client.getContact());
        assertNotNull(client.getGroup());
        assertNotNull(client.getSenderName());
        assertNotNull(client.getMessage());
        assertNotNull(client.getPurchase());
    }

    @Test
    void shouldNormalizeCustomBaseUrlWithTrailingSlash() {
        NimbaSMSClient withoutSlash = new NimbaSMSClient("sid", "secret", "http://localhost:8080/v1");
        NimbaSMSClient withSlash = new NimbaSMSClient("sid", "secret", "http://localhost:8080/v1/");

        assertEquals("http://localhost:8080/v1/", withoutSlash.getBaseUrl());
        assertEquals("http://localhost:8080/v1/", withSlash.getBaseUrl());
    }

    @Test
    void shouldExposeResourceStringRepresentations() {
        NimbaSMSClient client = new NimbaSMSClient("sid", "secret");

        assertEquals("<Nimba.Account>", client.getAccount().toString());
        assertEquals("<Nimba.Contact>", client.getContact().toString());
        assertEquals("<Nimba.Group>", client.getGroup().toString());
        assertEquals("<Nimba.SenderName>", client.getSenderName().toString());
        assertEquals("<Nimba.Message>", client.getMessage().toString());
        assertEquals("<Nimba.Purchase>", client.getPurchase().toString());
    }
}
