package com.nimbasms.nimbasms.unit;

import com.nimbasms.nimbasms.accounts.AccountResponse;
import com.nimbasms.nimbasms.contacts.ContactRequest;
import com.nimbasms.nimbasms.messages.MessageDetailsResponse;
import com.nimbasms.nimbasms.messages.MessageRequest;
import com.nimbasms.nimbasms.utils.JsonParser;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class JsonParserTest {

    @Test
    void shouldSerializeMessageRequestWithSnakeCaseAndOmitNulls() {
        MessageRequest request = MessageRequest.builder()
                .senderName("NimbaSMS")
                .to(List.of("+224620000001"))
                .message("Bonjour")
                .build();

        String json = JsonParser.convertObjectToJsonString(request);

        assertTrue(json.contains("\"sender_name\":\"NimbaSMS\""));
        assertTrue(json.contains("\"to\":[\"+224620000001\"]"));
        assertTrue(json.contains("\"message\":\"Bonjour\""));
    }

    @Test
    void shouldOmitNullFieldsWhenSerializingContactRequest() {
        ContactRequest request = ContactRequest.builder()
                .numero("+224620000001")
                .build();

        String json = JsonParser.convertObjectToJsonString(request);

        assertTrue(json.contains("\"numero\":\"+224620000001\""));
        assertFalse(json.contains("name"));
        assertFalse(json.contains("groups"));
    }

    @Test
    void shouldDeserializeAccountResponseAndIgnoreUnknownProperties() {
        String json = """
                {
                  "sid": "AC123456",
                  "balance": 250,
                  "unknown_field": "ignored",
                  "_links": [
                    { "rel": "self", "href": "https://api.nimbasms.com/v1/accounts" }
                  ]
                }
                """;

        AccountResponse response = JsonParser.deserializeJsonString(json, AccountResponse.class);

        assertNotNull(response);
        assertEquals("AC123456", response.getSid());
        assertEquals(250, response.getBalance());
        assertNotNull(response.getLinks());
        assertEquals(1, response.getLinks().size());
    }

    @Test
    void shouldDeserializeMessageDetailsResponse() {
        String json = """
                {
                  "messageid": "msg-001",
                  "sender_name": "NimbaSMS",
                  "message": "Hello",
                  "status": "sent",
                  "sent_at": 1700000000,
                  "numbers": [
                    { "id": "num-1", "contact": "+224620000001", "status": "delivered" }
                  ]
                }
                """;

        MessageDetailsResponse response = JsonParser.deserializeJsonString(json, MessageDetailsResponse.class);

        assertNotNull(response);
        assertEquals("msg-001", response.getMessageid());
        assertEquals("NimbaSMS", response.getSenderName());
        assertEquals("sent", response.getStatus());
        assertEquals(1700000000, response.getSentAt());
        assertEquals(1, response.getNumbers().size());
        assertEquals("+224620000001", response.getNumbers().getFirst().getContact());
    }

    @Test
    void shouldReturnNullOnInvalidJson() {
        AccountResponse response = JsonParser.deserializeJsonString("{invalid-json", AccountResponse.class);

        assertNull(response);
    }
}
