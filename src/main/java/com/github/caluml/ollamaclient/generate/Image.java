package com.github.caluml.ollamaclient.generate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Objects;

/**
 * An image for a multimodal model (such as llava) to look at.
 */
public final class Image {

    private final String base64;

    private Image(String base64) {
        this.base64 = base64;
    }

    public static Image fromBytes(byte[] bytes) {
        Objects.requireNonNull(bytes, "image bytes must not be null");
        if (bytes.length == 0) {
            throw new IllegalArgumentException("image must not be empty");
        }
        return new Image(Base64.getEncoder().encodeToString(bytes));
    }

    /**
     * Reads the image from a file now, rather than when the request is sent.
     *
     * @throws UncheckedIOException if the file can't be read
     */
    public static Image fromPath(Path path) {
        Objects.requireNonNull(path, "image path must not be null");
        try {
            return fromBytes(Files.readAllBytes(path));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read image from " + path, e);
        }
    }

    /**
     * An image that is already base64 encoded (standard alphabet, not URL-safe).
     */
    public static Image fromBase64(String base64) {
        Objects.requireNonNull(base64, "image base64 must not be null");
        try {
            return fromBytes(Base64.getDecoder().decode(base64));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("image is not valid base64: " + e.getMessage(), e);
        }
    }

    public String base64() {
        return base64;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Image image && base64.equals(image.base64);
    }

    @Override
    public int hashCode() {
        return base64.hashCode();
    }

    @Override
    public String toString() {
        return "Image[" + base64.length() + " base64 characters]";
    }
}
