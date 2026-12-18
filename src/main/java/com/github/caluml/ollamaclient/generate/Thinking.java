package com.github.caluml.ollamaclient.generate;

/**
 * Whether a thinking model (such as deepseek-r1, qwen3 or gpt-oss) should think before it answers. Its thinking
 * is returned separately from its answer. Not setting it leaves the choice to the model's default.
 * <p>
 * Requires Ollama 0.9.0 or newer.
 */
public enum Thinking {
    ENABLED,
    DISABLED,
    /**
     * Think a little. Only some models (e.g. gpt-oss) support levels; others reject them.
     */
    LOW,
    /**
     * Think a moderate amount. Only some models (e.g. gpt-oss) support levels; others reject them.
     */
    MEDIUM,
    /**
     * Think a lot. Only some models (e.g. gpt-oss) support levels; others reject them.
     */
    HIGH
}
