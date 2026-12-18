package com.github.caluml.ollamaclient.generate;

import java.util.Objects;

/**
 * The text the model is asked to respond to.
 */
public record Prompt(String text) {

    public Prompt {
        Objects.requireNonNull(text, "prompt must not be null");
        if (text.isBlank()) {
            throw new IllegalArgumentException("prompt must not be blank");
        }
    }

    public static Prompt of(String text) {
        return new Prompt(text);
    }
}
