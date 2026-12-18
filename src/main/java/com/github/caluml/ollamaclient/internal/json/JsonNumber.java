package com.github.caluml.ollamaclient.internal.json;

import java.math.BigDecimal;
import java.util.Objects;

public record JsonNumber(BigDecimal value) implements JsonValue {

    public JsonNumber {
        Objects.requireNonNull(value, "value must not be null");
    }
}
