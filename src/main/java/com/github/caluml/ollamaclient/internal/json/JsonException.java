package com.github.caluml.ollamaclient.internal.json;

/**
 * JSON that couldn't be parsed, or didn't have the expected shape.
 */
public class JsonException extends RuntimeException {

    public JsonException(String message) {
        super(message);
    }
}
