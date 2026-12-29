package com.nimbasms.nimbasms.utils;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public final class JsonParser {

    private static final ObjectMapper mapper = JsonMapper.builder()
            .changeDefaultPropertyInclusion(incl -> incl.withValueInclusion(JsonInclude.Include.NON_NULL))
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .build();

    private JsonParser() {
    }

    public static String convertObjectToJsonString(Object obj) {
        try {
            return mapper.writeValueAsString(obj);
        } catch (JacksonException e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> T deserializeJsonString(String json, Class<T> clazz) {
        T response = null;
        try {
            response = mapper.readValue(json, clazz);
        } catch (JacksonException e) {
            e.printStackTrace();
        }

        return response;
    }
}