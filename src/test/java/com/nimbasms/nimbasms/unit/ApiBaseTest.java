package com.nimbasms.nimbasms.unit;

import com.nimbasms.nimbasms.NimbaSMSClient;
import com.nimbasms.nimbasms.common.ApiBase;
import com.nimbasms.nimbasms.common.UriType;
import com.nimbasms.nimbasms.exception.NimbaSmsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class ApiBaseTest {

    private TestableApiBase apiBase;

    @BeforeEach
    void setUp() {
        NimbaSMSClient client = new NimbaSMSClient("sid", "secret", "http://localhost:8080/v1/");
        apiBase = new TestableApiBase(client);
    }

    @Test
    void shouldCreatePaginationQueryParamsForValidValues() {
        Map<String, String> params = apiBase.paginationParams(20, 0);

        assertEquals(Map.of("limit", "20", "offset", "0"), params);
    }

    @Test
    void shouldRejectNullOrNegativeLimit() {
        assertThrows(NimbaSmsException.class, () -> apiBase.validatePagination(null, 0));
        assertThrows(NimbaSmsException.class, () -> apiBase.validatePagination(-1, 0));
    }

    @Test
    void shouldRejectNullOrNegativeOffset() {
        assertThrows(NimbaSmsException.class, () -> apiBase.validatePagination(10, null));
        assertThrows(NimbaSmsException.class, () -> apiBase.validatePagination(10, -5));
    }

    @Test
    void shouldExposeExpectedUriPaths() {
        assertEquals("accounts", UriType.ACCOUNTS.getPath());
        assertEquals("contacts", UriType.CONTACTS.getPath());
        assertEquals("groups", UriType.GROUPS.getPath());
        assertEquals("sendernames", UriType.SENDER_NAMES.getPath());
        assertEquals("messages", UriType.MESSAGES.getPath());
        assertEquals("purchases", UriType.PURCHASES.getPath());
    }

    private static final class TestableApiBase extends ApiBase {
        TestableApiBase(NimbaSMSClient client) {
            super(client);
        }

        Map<String, String> paginationParams(Integer limit, Integer offset) {
            return createPaginationQueryParams(limit, offset);
        }

        void validatePagination(Integer limit, Integer offset) {
            validatePaginationParams(limit, offset);
        }
    }
}
