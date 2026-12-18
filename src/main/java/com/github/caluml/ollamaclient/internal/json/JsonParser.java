package com.github.caluml.ollamaclient.internal.json;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A strict recursive-descent parser for RFC 8259 JSON. One instance parses one document.
 */
final class JsonParser {

    private final String text;
    private int position;

    JsonParser(String text) {
        this.text = text;
        this.position = 0;
    }

    JsonValue parseDocument() {
        skipWhitespace();
        JsonValue value = parseValue();
        skipWhitespace();
        if (position < text.length()) {
            throw error("unexpected content after the JSON value");
        }
        return value;
    }

    private JsonValue parseValue() {
        if (position >= text.length()) {
            throw error("unexpected end of input, expected a value");
        }
        char next = text.charAt(position);
        return switch (next) {
            case '{' -> parseObject();
            case '[' -> parseArray();
            case '"' -> new JsonString(parseString());
            case 't' -> parseLiteral("true", JsonBoolean.TRUE);
            case 'f' -> parseLiteral("false", JsonBoolean.FALSE);
            case 'n' -> parseLiteral("null", JsonNull.NULL);
            default -> {
                if (next == '-' || isDigit(next)) {
                    yield parseNumber();
                }
                throw error("unexpected character '" + next + "'");
            }
        };
    }

    private JsonObject parseObject() {
        expect('{');
        Map<String, JsonValue> members = new LinkedHashMap<>();
        skipWhitespace();
        if (peek(('}'))) {
            position++;
            return new JsonObject(members);
        }
        while (true) {
            skipWhitespace();
            if (!peek('"')) {
                throw error("expected a member name in double quotes");
            }
            String name = parseString();
            skipWhitespace();
            expect(':');
            skipWhitespace();
            members.put(name, parseValue());
            skipWhitespace();
            if (peek(',')) {
                position++;
            } else if (peek('}')) {
                position++;
                return new JsonObject(members);
            } else {
                throw error("expected ',' or '}' in object");
            }
        }
    }

    private JsonArray parseArray() {
        expect('[');
        List<JsonValue> elements = new ArrayList<>();
        skipWhitespace();
        if (peek(']')) {
            position++;
            return new JsonArray(elements);
        }
        while (true) {
            skipWhitespace();
            elements.add(parseValue());
            skipWhitespace();
            if (peek(',')) {
                position++;
            } else if (peek(']')) {
                position++;
                return new JsonArray(elements);
            } else {
                throw error("expected ',' or ']' in array");
            }
        }
    }

    private String parseString() {
        expect('"');
        StringBuilder result = new StringBuilder();
        while (true) {
            if (position >= text.length()) {
                throw error("unterminated string");
            }
            char next = text.charAt(position++);
            if (next == '"') {
                return result.toString();
            }
            if (next == '\\') {
                result.append(parseEscape());
            } else if (next < 0x20) {
                position--;
                throw error("control characters must be escaped in strings");
            } else {
                result.append(next);
            }
        }
    }

    /**
     * A {@code \}u escape is one UTF-16 code unit, so an escaped surrogate pair is two escapes appended in turn.
     */
    private char parseEscape() {
        if (position >= text.length()) {
            throw error("unterminated escape sequence");
        }
        char escaped = text.charAt(position++);
        return switch (escaped) {
            case '"' -> '"';
            case '\\' -> '\\';
            case '/' -> '/';
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> parseUnicodeEscape();
            default -> {
                position--;
                throw error("invalid escape sequence '\\" + escaped + "'");
            }
        };
    }

    private char parseUnicodeEscape() {
        if (position + 4 > text.length()) {
            throw error("incomplete unicode escape");
        }
        String hex = text.substring(position, position + 4);
        if (!hex.chars().allMatch(JsonParser::isHexDigit)) {
            throw error("invalid unicode escape '\\u" + hex + "'");
        }
        position += 4;
        return (char) Integer.parseInt(hex, 16);
    }

    private JsonNumber parseNumber() {
        int start = position;
        if (peek('-')) {
            position++;
        }
        if (peek('0')) {
            position++;
        } else {
            requireDigits("expected a digit");
        }
        if (peek('.')) {
            position++;
            requireDigits("expected a digit after the decimal point");
        }
        if (peek('e') || peek('E')) {
            position++;
            if (peek('+') || peek('-')) {
                position++;
            }
            requireDigits("expected a digit in the exponent");
        }
        if (position < text.length() && isDigit(text.charAt(position))) {
            throw error("numbers must not have leading zeros");
        }
        return new JsonNumber(new BigDecimal(text.substring(start, position)));
    }

    private void requireDigits(String problem) {
        if (position >= text.length() || !isDigit(text.charAt(position))) {
            throw error(problem);
        }
        while (position < text.length() && isDigit(text.charAt(position))) {
            position++;
        }
    }

    private JsonValue parseLiteral(String literal,
                                   JsonValue value) {
        if (!text.startsWith(literal, position)) {
            throw error("expected '" + literal + "'");
        }
        position += literal.length();
        return value;
    }

    private void expect(char expected) {
        if (!peek(expected)) {
            throw error("expected '" + expected + "'");
        }
        position++;
    }

    private boolean peek(char expected) {
        return position < text.length() && text.charAt(position) == expected;
    }

    private void skipWhitespace() {
        while (position < text.length() && isWhitespace(text.charAt(position))) {
            position++;
        }
    }

    private JsonException error(String problem) {
        return new JsonException("Invalid JSON at position " + position + ": " + problem);
    }

    private static boolean isWhitespace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r';
    }

    private static boolean isDigit(int c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isHexDigit(int c) {
        return isDigit(c) || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }
}
