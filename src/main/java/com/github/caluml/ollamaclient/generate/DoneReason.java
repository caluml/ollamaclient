package com.github.caluml.ollamaclient.generate;

/**
 * Why the model stopped generating.
 */
public enum DoneReason {
    /**
     * The model finished its answer, or reached a stop sequence.
     */
    STOP,
    /**
     * The model reached the token limit ({@link ModelOptions.Builder#withMaxTokens}) or the context length.
     */
    LENGTH,
    /**
     * The model was loaded, without generating anything.
     */
    LOAD,
    /**
     * The model was unloaded, without generating anything.
     */
    UNLOAD,
    /**
     * A reason added in a newer version of Ollama than this library knows about. The original value is in
     * {@link GenerateResponse#rawJson()}.
     */
    UNKNOWN
}
