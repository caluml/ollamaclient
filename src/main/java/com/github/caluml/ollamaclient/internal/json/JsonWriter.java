package com.github.caluml.ollamaclient.internal.json;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Writes compact JSON. Non-ASCII characters are written as they are, as JSON is sent as UTF-8.
 */
final class JsonWriter {

    private final StringBuilder output = new StringBuilder();

    String write(JsonValue value) {
        append(value);
        return output.toString();
    }

    private void append(JsonValue value) {
        switch (value) {
            case JsonObject object -> appendObject(object.members());
            case JsonArray array -> appendArray(array.elements());
            case JsonString string -> appendString(string.value());
            case JsonNumber number -> output.append(number.value().toString());
            case JsonBoolean bool -> output.append(bool.value());
            case JsonNull ignored -> output.append("null");
        }
    }

    private void appendObject(Map<String, JsonValue> members) {
        output.append('{');
        Iterator<Map.Entry<String, JsonValue>> entries = members.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<String, JsonValue> entry = entries.next();
            appendString(entry.getKey());
            output.append(':');
            append(entry.getValue());
            if (entries.hasNext()) {
                output.append(',');
            }
        }
        output.append('}');
    }

    private void appendArray(List<JsonValue> elements) {
        output.append('[');
        for (int i = 0; i < elements.size(); i++) {
            if (i > 0) {
                output.append(',');
            }
            append(elements.get(i));
        }
        output.append(']');
    }

    private void appendString(String value) {
        output.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> output.append("\\\"");
                case '\\' -> output.append("\\\\");
                case '\n' -> output.append("\\n");
                case '\r' -> output.append("\\r");
                case '\t' -> output.append("\\t");
                case '\b' -> output.append("\\b");
                case '\f' -> output.append("\\f");
                default -> {
                    if (c < 0x20) {
                        output.append("\\u%04x".formatted((int) c));
                    } else {
                        output.append(c);
                    }
                }
            }
        }
        output.append('"');
    }
}
