package com.github.caluml.ollamaclient.internal.json;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A JSON object, keeping its members in order. The typed accessors treat a JSON {@code null} as absent, and
 * throw a {@link JsonException} naming the member if it has the wrong type.
 */
public record JsonObject(Map<String, JsonValue> members) implements JsonValue {

    public JsonObject {
        members = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(members, "members must not be null")));
    }

    public static Builder builder() {
        return new Builder();
    }

    public Optional<JsonValue> get(String name) {
        return Optional.ofNullable(members.get(name));
    }

    public Optional<String> optionalString(String name) {
        return present(name).map(value -> {
            if (value instanceof JsonString string) {
                return string.value();
            }
            throw wrongType(name, "a string", value);
        });
    }

    public String requiredString(String name) {
        return optionalString(name).orElseThrow(() -> missing(name));
    }

    public Optional<Boolean> optionalBoolean(String name) {
        return present(name).map(value -> {
            if (value instanceof JsonBoolean bool) {
                return bool.value();
            }
            throw wrongType(name, "a boolean", value);
        });
    }

    public Optional<Long> optionalLong(String name) {
        return optionalNumber(name).map(number -> {
            try {
                return number.longValueExact();
            } catch (ArithmeticException e) {
                throw new JsonException("\"" + name + "\" should be a whole number that fits in a long, but was " + number);
            }
        });
    }

    public Optional<Integer> optionalInt(String name) {
        return optionalNumber(name).map(number -> {
            try {
                return number.intValueExact();
            } catch (ArithmeticException e) {
                throw new JsonException("\"" + name + "\" should be a whole number that fits in an int, but was " + number);
            }
        });
    }

    public Optional<JsonArray> optionalArray(String name) {
        return present(name).map(value -> {
            if (value instanceof JsonArray array) {
                return array;
            }
            throw wrongType(name, "an array", value);
        });
    }

    private Optional<BigDecimal> optionalNumber(String name) {
        return present(name).map(value -> {
            if (value instanceof JsonNumber number) {
                return number.value();
            }
            throw wrongType(name, "a number", value);
        });
    }

    private Optional<JsonValue> present(String name) {
        return get(name).filter(value -> value != JsonNull.NULL);
    }

    private static JsonException wrongType(String name,
                                           String expected,
                                           JsonValue actual) {
        return new JsonException("\"" + name + "\" should be " + expected + ", but was " + Json.write(actual));
    }

    private static JsonException missing(String name) {
        return new JsonException("\"" + name + "\" is missing");
    }

    public static final class Builder {

        private final Map<String, JsonValue> members = new LinkedHashMap<>();

        private Builder() {
        }

        public Builder put(String name,
                           JsonValue value) {
            members.put(
                    Objects.requireNonNull(name, "name must not be null"),
                    Objects.requireNonNull(value, "value must not be null"));
            return this;
        }

        public Builder put(String name,
                           String value) {
            return put(name, new JsonString(value));
        }

        public Builder put(String name,
                           boolean value) {
            return put(name, value ? JsonBoolean.TRUE : JsonBoolean.FALSE);
        }

        public Builder put(String name,
                           long value) {
            return put(name, new JsonNumber(BigDecimal.valueOf(value)));
        }

        public Builder put(String name,
                           double value) {
            return put(name, new JsonNumber(BigDecimal.valueOf(value)));
        }

        public JsonObject build() {
            return new JsonObject(members);
        }
    }
}
