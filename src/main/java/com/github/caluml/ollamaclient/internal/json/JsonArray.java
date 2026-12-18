package com.github.caluml.ollamaclient.internal.json;

import java.util.List;
import java.util.Objects;

public record JsonArray(List<JsonValue> elements) implements JsonValue {

    public JsonArray {
        elements = List.copyOf(Objects.requireNonNull(elements, "elements must not be null"));
    }
}
