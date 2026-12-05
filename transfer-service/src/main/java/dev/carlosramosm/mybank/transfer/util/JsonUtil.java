package dev.carlosramosm.mybank.transfer.util;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

@Slf4j
public abstract class JsonUtil {

    private static final ObjectMapper mapper = JsonMapper.builder()
        .findAndAddModules()
        .changeDefaultVisibility(visibility -> visibility
            .withVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY))
        .changeDefaultPropertyInclusion(inclusion -> inclusion
            .withValueInclusion(JsonInclude.Include.NON_NULL))
        .build();

    private JsonUtil() {
    }

    public static Optional<String> asJsonString(final Object object) {
        try {
            return Optional.of(mapper.writeValueAsString(object));
        } catch (final JacksonException e) {
            log.error("Dramatic... {}", e.getMessage(), e);
        }
        return Optional.empty();
    }

    public static <T> Optional<T> fromJson(final String json, final Class<T> clazz) {
        try {
            return Optional.of(mapper.readValue(json, clazz));
        } catch (final JacksonException e) {
            log.error("Atomic Mushroom for '{}'... {}", json, e.getMessage(), e);
        }
        return Optional.empty();
    }

    public static <T> Optional<T> fromJson(final String json, final TypeReference<T> typeReference) {
        try {
            return Optional.of(mapper.readValue(json, typeReference));
        } catch (final JacksonException e) {
            log.error("Atomic Mushroom for '{}'... {}", json, e.getMessage(), e);
        }
        return Optional.empty();
    }

    public static ObjectMapper mapper() {
        return mapper;
    }
}
