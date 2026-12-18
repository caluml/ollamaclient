package com.github.caluml.ollamaclient.internal.json;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonTest {

    @Test
    void parsesEveryKindOfValue() {
        // Given
        String text = """
                {
                  "string": "text",
                  "integer": 42,
                  "negative": -7,
                  "decimal": 3.25,
                  "exponent": 1.5e3,
                  "true": true,
                  "false": false,
                  "null": null,
                  "array": [1, "two", [], {}],
                  "object": {"nested": {"deeper": "yes"}}
                }""";

        // When
        JsonObject object = (JsonObject) Json.parse(text);

        // Then
        assertThat(object.get("string")).contains(new JsonString("text"));
        assertThat(object.get("integer")).contains(new JsonNumber(new BigDecimal("42")));
        assertThat(object.get("negative")).contains(new JsonNumber(new BigDecimal("-7")));
        assertThat(object.get("decimal")).contains(new JsonNumber(new BigDecimal("3.25")));
        assertThat(object.get("exponent")).contains(new JsonNumber(new BigDecimal("1.5e3")));
        assertThat(object.get("true")).contains(JsonBoolean.TRUE);
        assertThat(object.get("false")).contains(JsonBoolean.FALSE);
        assertThat(object.get("null")).contains(JsonNull.NULL);
        assertThat(object.get("array")).contains(new JsonArray(List.of(
                new JsonNumber(new BigDecimal("1")),
                new JsonString("two"),
                new JsonArray(List.of()),
                JsonObject.builder().build())));
        assertThat(object.get("object")).contains(JsonObject.builder()
                .put("nested", JsonObject.builder().put("deeper", "yes").build())
                .build());
    }

    @Test
    void parsesEscapeSequences() {
        // Given
        String text = """
                "quote \\" backslash \\\\ slash \\/ b \\b f \\f n \\n r \\r t \\t unicode \\u00e9 emoji \\ud83d\\ude00\"""";

        // When
        JsonValue value = Json.parse(text);

        // Then
        assertThat(value).isEqualTo(new JsonString("quote \" backslash \\ slash / b \b f \f n \n r \r t \t unicode é emoji 😀"));
    }

    @Test
    void keepsNonAsciiCharactersAsTheyAre() {
        // When
        JsonValue value = Json.parse("\"日本語 😀\"");

        // Then
        assertThat(value).isEqualTo(new JsonString("日本語 😀"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "{",
            "{\"a\" 1}",
            "{\"a\": 1,}",
            "[1, 2",
            "[1,]",
            "\"unterminated",
            "\"bad escape \\x\"",
            "\"bad unicode \\u12G4\"",
            "tru",
            "nul",
            "01",
            "1.",
            "-",
            "1e",
            "{} extra",
            "{'single': 1}",
            "\"raw\ncontrol character\""
    })
    void rejectsInvalidJson(String text) {
        // When / Then
        assertThatThrownBy(() -> Json.parse(text)).isInstanceOf(JsonException.class);
    }

    @Test
    void reportsWhereTheProblemIs() {
        // When / Then
        assertThatThrownBy(() -> Json.parse("{\"a\": tru}"))
                .isInstanceOf(JsonException.class)
                .hasMessageContaining("position 6");
    }

    @Test
    void writesEveryKindOfValue() {
        // Given
        JsonObject object = JsonObject.builder()
                .put("string", "text")
                .put("integer", 42)
                .put("decimal", 0.7)
                .put("boolean", true)
                .put("null", JsonNull.NULL)
                .put("array", new JsonArray(List.of(new JsonString("a"), new JsonNumber(BigDecimal.ONE))))
                .put("object", JsonObject.builder().put("nested", false).build())
                .build();

        // When
        String text = Json.write(object);

        // Then
        assertThat(text).isEqualTo("""
                {"string":"text","integer":42,"decimal":0.7,"boolean":true,"null":null,"array":["a",1],"object":{"nested":false}}""");
    }

    @Test
    void escapesStringsWhenWriting() {
        // Given
        JsonString value = new JsonString("quote \" backslash \\ newline \n tab \t control \u0001 é");

        // When
        String text = Json.write(value);

        // Then
        assertThat(text).isEqualTo("\"quote \\\" backslash \\\\ newline \\n tab \\t control \\u0001 é\"");
    }

    @Test
    void readsBackWhatItWrites() {
        // Given
        JsonObject original = JsonObject.builder()
                .put("text", "line one\nline two \"quoted\" \u0007")
                .put("number", -12.5e-3)
                .put("list", new JsonArray(List.of(JsonNull.NULL, JsonBoolean.TRUE)))
                .build();

        // When
        JsonValue roundTripped = Json.parse(Json.write(original));

        // Then
        assertThat(roundTripped).isEqualTo(original);
    }

    @Test
    void readsTypedValuesFromObjects() {
        // Given
        JsonObject object = (JsonObject) Json.parse("""
                {"name": "x", "count": 3, "big": 5043500667, "flag": true, "list": [1], "nothing": null}""");

        // Then
        assertThat(object.optionalString("name")).contains("x");
        assertThat(object.optionalString("missing")).isEmpty();
        assertThat(object.optionalString("nothing")).isEmpty();
        assertThat(object.optionalLong("big")).contains(5043500667L);
        assertThat(object.optionalInt("count")).contains(3);
        assertThat(object.optionalBoolean("flag")).contains(true);
        assertThat(object.optionalArray("list")).isPresent();
        assertThatThrownBy(() -> object.optionalLong("name"))
                .isInstanceOf(JsonException.class)
                .hasMessageContaining("name");
        assertThatThrownBy(() -> object.requiredString("missing"))
                .isInstanceOf(JsonException.class)
                .hasMessageContaining("missing");
    }
}
