package com.github.caluml.ollamaclient;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OllamaVersionTest {

    @Test
    void parsesAReleaseVersion() {
        // When
        OllamaVersion version = OllamaVersion.parse("0.12.6");

        // Then
        assertThat(version.major()).isZero();
        assertThat(version.minor()).isEqualTo(12);
        assertThat(version.patch()).isEqualTo(6);
        assertThat(version.toString()).isEqualTo("0.12.6");
    }

    @Test
    void parsesAVersionWithALeadingV() {
        // When
        OllamaVersion version = OllamaVersion.parse("v0.5.7");

        // Then
        assertThat(version).isEqualTo(OllamaVersion.of(0, 5, 7));
    }

    @Test
    void comparesNumericallyNotAlphabetically() {
        // Given
        OllamaVersion older = OllamaVersion.parse("0.9.0");
        OllamaVersion newer = OllamaVersion.parse("0.10.0");

        // Then
        assertThat(newer.isAtLeast(older)).isTrue();
        assertThat(older.isAtLeast(newer)).isFalse();
        assertThat(older).isLessThan(newer);
    }

    @Test
    void ignoresPreReleaseSuffixesWhenCheckingFeatures() {
        // Given
        OllamaVersion releaseCandidate = OllamaVersion.parse("0.9.0-rc2");

        // Then
        assertThat(releaseCandidate.isAtLeast(OllamaVersion.of(0, 9, 0))).isTrue();
        assertThat(releaseCandidate.toString()).isEqualTo("0.9.0-rc2");
    }

    @Test
    void recognisesDevelopmentBuilds() {
        // Then
        assertThat(OllamaVersion.parse("0.0.0").isDevelopmentBuild()).isTrue();
        assertThat(OllamaVersion.parse("0.0.1").isDevelopmentBuild()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1", "1.2", "a.b.c", "1.2.3.4", "-1.2.3", "1..3"})
    void rejectsVersionsItCannotUnderstand(String text) {
        // When / Then
        assertThatThrownBy(() -> OllamaVersion.parse(text))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("\"" + text + "\"");
    }
}
