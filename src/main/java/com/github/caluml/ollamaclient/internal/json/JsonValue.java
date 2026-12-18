package com.github.caluml.ollamaclient.internal.json;

/**
 * A parsed JSON value. Internal: not part of the library's API.
 */
public sealed interface JsonValue permits JsonObject, JsonArray, JsonString, JsonNumber, JsonBoolean, JsonNull {
}
