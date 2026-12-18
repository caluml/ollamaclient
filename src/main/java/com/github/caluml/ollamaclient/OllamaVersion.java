package com.github.caluml.ollamaclient;

import java.util.Comparator;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A version of the Ollama server, e.g. {@code 0.5.7} or {@code 0.12.0-rc1}.
 * <p>
 * Versions are compared by major, minor and patch only: a pre-release such as {@code 0.9.0-rc1} counts as
 * {@code 0.9.0}, because release candidates already contain that release's features.
 */
public final class OllamaVersion implements Comparable<OllamaVersion> {

    private static final Pattern FORMAT = Pattern.compile("v?(\\d+)\\.(\\d+)\\.(\\d+)(-[0-9A-Za-z.-]+)?");
    private static final Comparator<OllamaVersion> ORDER = Comparator
            .comparingInt(OllamaVersion::major)
            .thenComparingInt(OllamaVersion::minor)
            .thenComparingInt(OllamaVersion::patch);

    private final int major;
    private final int minor;
    private final int patch;
    private final String text;

    private OllamaVersion(int major,
                          int minor,
                          int patch,
                          String text) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
        this.text = text;
    }

    public static OllamaVersion of(int major,
                                   int minor,
                                   int patch) {
        if (major < 0 || minor < 0 || patch < 0) {
            throw new IllegalArgumentException(
                    "version numbers must not be negative, but were " + major + "." + minor + "." + patch);
        }
        return new OllamaVersion(major, minor, patch, major + "." + minor + "." + patch);
    }

    /**
     * Parses a version as reported by {@code ollama --version} or {@code GET /api/version}.
     *
     * @throws IllegalArgumentException if it isn't a {@code major.minor.patch} version
     */
    public static OllamaVersion parse(String text) {
        Objects.requireNonNull(text, "version must not be null");
        Matcher matcher = FORMAT.matcher(text.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "Not an Ollama version: \"" + text + "\" (expected major.minor.patch, e.g. 0.5.7)");
        }
        String withoutPrefix = text.trim().startsWith("v") ? text.trim().substring(1) : text.trim();
        return new OllamaVersion(
                Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2)),
                Integer.parseInt(matcher.group(3)),
                withoutPrefix);
    }

    public int major() {
        return major;
    }

    public int minor() {
        return minor;
    }

    public int patch() {
        return patch;
    }

    public boolean isAtLeast(OllamaVersion other) {
        return compareTo(other) >= 0;
    }

    /**
     * Ollama built from source, without a release version, reports itself as {@code 0.0.0}.
     */
    public boolean isDevelopmentBuild() {
        return major == 0 && minor == 0 && patch == 0;
    }

    @Override
    public int compareTo(OllamaVersion other) {
        return ORDER.compare(this, other);
    }

    /**
     * Versions are equal when their major, minor and patch numbers are, consistent with {@link #compareTo}.
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof OllamaVersion version && compareTo(version) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(major, minor, patch);
    }

    @Override
    public String toString() {
        return text;
    }
}
