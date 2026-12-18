package com.github.caluml.ollamaclient;

/**
 * The request uses a feature that the server's version of Ollama doesn't have. The request was not sent.
 */
public class UnsupportedFeatureException extends OllamaException {

    private final String feature;
    private final OllamaVersion requiredVersion;
    private final OllamaVersion serverVersion;

    public UnsupportedFeatureException(String feature,
                                       OllamaVersion requiredVersion,
                                       OllamaVersion serverVersion) {
        super(feature + " requires Ollama " + requiredVersion + " or newer, but the server is " + serverVersion);
        this.feature = feature;
        this.requiredVersion = requiredVersion;
        this.serverVersion = serverVersion;
    }

    public String feature() {
        return feature;
    }

    public OllamaVersion requiredVersion() {
        return requiredVersion;
    }

    public OllamaVersion serverVersion() {
        return serverVersion;
    }
}
