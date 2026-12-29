package com.nimbasms.nimbasms.integration;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import com.nimbasms.nimbasms.NimbaSMSClient;
import com.nimbasms.nimbasms.accounts.AccountResponse;
import com.nimbasms.nimbasms.contacts.ContactDto;
import com.nimbasms.nimbasms.contacts.ContactResponse;
import com.nimbasms.nimbasms.exception.NimbaSmsException;
import com.nimbasms.nimbasms.messages.MessageDetailsResponse;
import com.nimbasms.nimbasms.messages.MessageDto;
import com.nimbasms.nimbasms.messages.MessageResponse;
import com.nimbasms.nimbasms.purchase.PurchaseResponse;
import com.nimbasms.nimbasms.sendernames.SenderNameResponse;
import okhttp3.Credentials;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
@WireMockTest
class NimbaSMSClientWireMockIT {

    private static final String SERVICE_ID = "test-service-id";
    private static final String SECRET_TOKEN = "test-secret-token";
    private static final String EXPECTED_AUTH = Credentials.basic(SERVICE_ID, SECRET_TOKEN);

    private NimbaSMSClient client;
    private String baseUrl;

    @BeforeEach
    void setUp(WireMockRuntimeInfo wmRuntimeInfo) {
        baseUrl = wmRuntimeInfo.getHttpBaseUrl() + "/v1/";
        client = new NimbaSMSClient(SERVICE_ID, SECRET_TOKEN, baseUrl);
    }

    @Test
    void shouldGetAccountInfo() throws IOException {
        stubFor(get(urlEqualTo("/v1/accounts"))
                .withHeader("AUTHORIZATION", equalTo(EXPECTED_AUTH))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "sid": "AC001",
                                  "balance": 500,
                                  "_links": [
                                    { "rel": "self", "href": "https://api.nimbasms.com/v1/accounts" }
                                  ]
                                }
                                """)));

        AccountResponse response = client.getAccount().get();

        assertNotNull(response);
        assertEquals("AC001", response.getSid());
        assertEquals(500, response.getBalance());
        assertEquals(1, response.getLinks().size());
        verify(getRequestedFor(urlEqualTo("/v1/accounts"))
                .withHeader("AUTHORIZATION", equalTo(EXPECTED_AUTH)));
    }

    @Test
    void shouldCreateAndRetrieveMessage() throws IOException {
        stubFor(post(urlEqualTo("/v1/messages"))
                .withHeader("AUTHORIZATION", equalTo(EXPECTED_AUTH))
                .withRequestBody(equalToJson("""
                        {
                          "sender_name": "NimbaSMS",
                          "to": ["+224620000001"],
                          "message": "Hello WireMock"
                        }
                        """))
                .willReturn(aResponse()
                        .withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "messageid": "msg-42",
                                  "sender_name": "NimbaSMS",
                                  "message": "Hello WireMock",
                                  "status": "sent",
                                  "sent_at": 1700000000,
                                  "url": "https://api.nimbasms.com/v1/messages/msg-42"
                                }
                                """)));

        stubFor(get(urlEqualTo("/v1/messages/msg-42"))
                .withHeader("AUTHORIZATION", equalTo(EXPECTED_AUTH))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "messageid": "msg-42",
                                  "sender_name": "NimbaSMS",
                                  "message": "Hello WireMock",
                                  "status": "delivered",
                                  "sent_at": 1700000000,
                                  "numbers": [
                                    { "id": "n-1", "contact": "+224620000001", "status": "delivered" }
                                  ]
                                }
                                """)));

        MessageDto created = client.getMessage().create("NimbaSMS", List.of("+224620000001"), "Hello WireMock");
        assertNotNull(created);
        assertEquals("msg-42", created.getMessageId());
        assertEquals("sent", created.getStatus());

        MessageDetailsResponse details = client.getMessage().retrieve("msg-42");
        assertNotNull(details);
        assertEquals("msg-42", details.getMessageid());
        assertEquals("delivered", details.getStatus());
        assertEquals(1, details.getNumbers().size());
        assertEquals("+224620000001", details.getNumbers().getFirst().getContact());

        verify(postRequestedFor(urlEqualTo("/v1/messages")));
        verify(getRequestedFor(urlEqualTo("/v1/messages/msg-42")));
    }

    @Test
    void shouldPaginateMessagesWithListNextAndPrevious() throws IOException {
        String nextUrl = baseUrl + "messages?limit=1&offset=1";
        String prevUrl = baseUrl + "messages?limit=1&offset=0";

        stubFor(get(urlPathEqualTo("/v1/messages"))
                .withQueryParam("limit", equalTo("1"))
                .withQueryParam("offset", equalTo("0"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "count": 2,
                                  "next": "%s",
                                  "previous": null,
                                  "results": [
                                    { "messageid": "msg-1", "sender_name": "NimbaSMS", "message": "First", "status": "sent" }
                                  ]
                                }
                                """.formatted(nextUrl))));

        stubFor(get(urlPathEqualTo("/v1/messages"))
                .withQueryParam("limit", equalTo("1"))
                .withQueryParam("offset", equalTo("1"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "count": 2,
                                  "next": null,
                                  "previous": "%s",
                                  "results": [
                                    { "messageid": "msg-2", "sender_name": "NimbaSMS", "message": "Second", "status": "sent" }
                                  ]
                                }
                                """.formatted(prevUrl))));

        MessageResponse page1 = client.getMessage().list(1, 0);
        assertNotNull(page1);
        assertEquals(2, page1.getCount());
        assertEquals("msg-1", page1.getResults().getFirst().getMessageId());
        assertNull(client.getMessage().previous());

        MessageResponse page2 = client.getMessage().next();
        assertNotNull(page2);
        assertEquals("msg-2", page2.getResults().getFirst().getMessageId());

        MessageResponse page2FromList = client.getMessage().list(1, 1);
        assertEquals("msg-2", page2FromList.getResults().getFirst().getMessageId());
        assertNull(client.getMessage().next());

        MessageResponse backToPage1 = client.getMessage().previous();
        assertNotNull(backToPage1);
        assertEquals("msg-1", backToPage1.getResults().getFirst().getMessageId());
    }

    @Test
    void shouldCreateAndListContacts() throws IOException {
        stubFor(post(urlEqualTo("/v1/contacts"))
                .withRequestBody(equalToJson("""
                        {
                          "numero": "+224620000002",
                          "name": "Alice",
                          "groups": ["VIP"]
                        }
                        """))
                .willReturn(aResponse()
                        .withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "contact_id": "cnt-1",
                                  "name": "Alice",
                                  "numero": "+224620000002",
                                  "created_at": 1700000100,
                                  "groups": ["VIP"]
                                }
                                """)));

        stubFor(get(urlEqualTo("/v1/contacts"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "count": 1,
                                  "next": null,
                                  "previous": null,
                                  "results": [
                                    {
                                      "contact_id": "cnt-1",
                                      "name": "Alice",
                                      "numero": "+224620000002",
                                      "created_at": 1700000100,
                                      "groups": ["VIP"]
                                    }
                                  ]
                                }
                                """)));

        ContactDto created = client.getContact().create("+224620000002", "Alice", List.of("VIP"));
        assertEquals("cnt-1", created.getContactId());
        assertEquals("Alice", created.getName());

        ContactResponse contacts = client.getContact().list();
        assertEquals(1, contacts.getCount());
        assertEquals("+224620000002", contacts.getResults().getFirst().getNumero());
    }

    @Test
    void shouldListSenderNamesAndPurchases() throws IOException {
        stubFor(get(urlEqualTo("/v1/sendernames"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "count": 1,
                                  "next": null,
                                  "previous": null,
                                  "results": [
                                    {
                                      "sendername_id": "sn-1",
                                      "name": "NimbaSMS",
                                      "status": "approved",
                                      "added_at": 1700000200
                                    }
                                  ]
                                }
                                """)));

        stubFor(get(urlEqualTo("/v1/purchases"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "count": 1,
                                  "next": null,
                                  "previous": null,
                                  "results": [
                                    {
                                      "uid": "pur-1",
                                      "amount": "100000",
                                      "amount_currency": "GNF",
                                      "quantity": 1000,
                                      "payment_type": "ORANGE_MONEY",
                                      "reference": "REF-001",
                                      "invoice_pdf": "https://api.nimbasms.com/invoices/pur-1.pdf",
                                      "purchase_at": "2026-12-29T00:00:00Z"
                                    }
                                  ]
                                }
                                """)));

        SenderNameResponse senderNames = client.getSenderName().list();
        assertEquals(1, senderNames.getCount());
        assertEquals("NimbaSMS", senderNames.getResults().getFirst().getName());
        assertEquals("approved", senderNames.getResults().getFirst().getStatus());

        PurchaseResponse purchases = client.getPurchase().list();
        assertEquals(1, purchases.getCount());
        assertEquals("pur-1", purchases.getResults().getFirst().getUid());
        assertEquals(1000, purchases.getResults().getFirst().getQuantity());
        assertEquals("GNF", purchases.getResults().getFirst().getAmountCurrency());
    }

    @Test
    void shouldThrowNimbaSmsExceptionOnApiError() {
        stubFor(get(urlEqualTo("/v1/accounts"))
                .willReturn(aResponse()
                        .withStatus(401)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"detail\":\"Invalid credentials\"}")));

        NimbaSmsException ex = assertThrows(NimbaSmsException.class, () -> client.getAccount().get());
        assertTrue(ex.getMessage().contains("Invalid credentials"));
    }
}
