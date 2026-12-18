package com.github.caluml.ollamaclient;

import java.util.Objects;

/**
 * The name of an Ollama model, optionally with a namespace and tag, e.g. {@code llama3.2},
 * {@code llama3.2:1b} or {@code hf.co/bartowski/Llama-3.2-1B-Instruct-GGUF:Q4_K_M}.
 */
public record ModelName(String value) {

    public ModelName {
        Objects.requireNonNull(value, "model name must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("model name must not be blank");
        }
        if (value.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("model name must not contain whitespace, but was \"" + value + "\"");
        }
    }

    public static ModelName of(String value) {
        return new ModelName(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
