package com.github.caluml.ollamaclient.internal.generate;

import com.github.caluml.ollamaclient.OllamaVersion;
import com.github.caluml.ollamaclient.UnsupportedFeatureException;
import com.github.caluml.ollamaclient.generate.Format;
import com.github.caluml.ollamaclient.generate.GenerateRequest;

/**
 * Which versions of Ollama support which request features. Older servers silently ignore fields they don't
 * know, so a request using a newer feature would appear to work but behave differently.
 */
public final class GenerateFeatures {

    static final OllamaVersion STRUCTURED_OUTPUTS = OllamaVersion.of(0, 5, 0);
    static final OllamaVersion THINKING = OllamaVersion.of(0, 9, 0);

    private GenerateFeatures() {
    }

    /**
     * @throws UnsupportedFeatureException if the request uses a feature the server doesn't have
     */
    public static void requireSupported(GenerateRequest request,
                                        OllamaVersion serverVersion) {
        if (request.thinking().isPresent()) {
            require("Controlling thinking (think)", THINKING, serverVersion);
        }
        if (usesJsonSchema(request)) {
            require("Structured outputs (a JSON schema format)", STRUCTURED_OUTPUTS, serverVersion);
        }
    }

    private static boolean usesJsonSchema(GenerateRequest request) {
        return request.format()
                .filter(format -> format instanceof Format.Schema)
                .isPresent();
    }

    private static void require(String feature,
                                OllamaVersion requiredVersion,
                                OllamaVersion serverVersion) {
        if (!serverVersion.isAtLeast(requiredVersion)) {
            throw new UnsupportedFeatureException(feature, requiredVersion, serverVersion);
        }
    }
}
