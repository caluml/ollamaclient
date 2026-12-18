package com.github.caluml.ollamaclient.generate;

import com.github.caluml.ollamaclient.ModelName;
import com.github.caluml.ollamaclient.OllamaClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GenerateRequestValidationTest {

    @Test
    void rejectsABlankModelName() {
        // When / Then
        assertThatThrownBy(() -> ModelName.of("  "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("blank");
    }

    @Test
    void rejectsAModelNameContainingWhitespace() {
        // When / Then
        assertThatThrownBy(() -> ModelName.of("llama 3"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("llama 3");
    }

    @Test
    void acceptsNamespacedAndTaggedModelNames() {
        // When
        ModelName name = ModelName.of("hf.co/bartowski/Llama-3.2-1B-Instruct-GGUF:Q4_K_M");

        // Then
        assertThat(name.value()).isEqualTo("hf.co/bartowski/Llama-3.2-1B-Instruct-GGUF:Q4_K_M");
    }

    @Test
    void rejectsABlankPrompt() {
        // When / Then
        assertThatThrownBy(() -> Prompt.of(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("blank");
    }

    @Test
    void rejectsMissingRequiredValuesWithAHelpfulMessage() {
        // When / Then
        assertThatThrownBy(() -> GenerateRequest.builder(null, Prompt.of("Hi")))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("model");
        assertThatThrownBy(() -> GenerateRequest.builder(ModelName.of("llama3.2"), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("prompt");
    }

    @Test
    void rejectsImagesThatAreNotBase64() {
        // When / Then
        assertThatThrownBy(() -> Image.fromBase64("not base64!"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("base64");
    }

    @Test
    void rejectsEmptyImages() {
        // When / Then
        assertThatThrownBy(() -> Image.fromBytes(new byte[0]))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void reportsWhichImageFileCouldNotBeRead(@TempDir Path directory) {
        // Given
        Path missing = directory.resolve("missing.png");

        // When / Then
        assertThatThrownBy(() -> Image.fromPath(missing))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("missing.png");
    }

    @Test
    void rejectsASchemaThatIsNotValidJson() {
        // When / Then
        assertThatThrownBy(() -> Format.schema("{\"type\": "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("JSON");
    }

    @Test
    void rejectsASchemaThatIsNotAJsonObject() {
        // When / Then
        assertThatThrownBy(() -> Format.schema("[1, 2]"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("object");
    }

    @Test
    void rejectsModelOptionsOutsideTheirValidRanges() {
        // Given
        ModelOptions.Builder options = ModelOptions.builder();

        // When / Then
        assertThatThrownBy(() -> options.withTemperature(-0.1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> options.withTopP(1.5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> options.withMinP(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> options.withTopK(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> options.withContextLength(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> options.withMaxTokens(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> options.withStopSequence("")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsANegativeKeepAlive() {
        // When / Then
        assertThatThrownBy(() -> KeepAlive.of(Duration.ofSeconds(-5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("FOREVER");
    }

    @Test
    void rejectsANullChunkConsumer() {
        // Given
        GenerateRequest request = GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Hi")).build();

        // When / Then
        assertThatThrownBy(() -> OllamaClient.create().generateStreaming(request, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("chunkConsumer");
    }
}
