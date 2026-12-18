package com.github.caluml.ollamaclient.generate;

import com.github.caluml.ollamaclient.ModelName;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A request to generate a completion for a prompt ({@code POST /api/generate}).
 * <p>
 * The model and prompt are required, so they are given up front; everything else is optional and left to
 * Ollama's (or the model's) defaults unless set. Whether the response is streamed is decided by which
 * {@link com.github.caluml.ollamaclient.OllamaClient} method the request is passed to.
 */
public final class GenerateRequest {

    private final ModelName model;
    private final Prompt prompt;
    private final List<Image> images;
    private final Optional<String> systemPrompt;
    private final Optional<String> suffix;
    private final Optional<Thinking> thinking;
    private final Optional<Format> format;
    private final boolean raw;
    private final Optional<KeepAlive> keepAlive;
    private final Optional<ModelOptions> options;

    private GenerateRequest(Builder builder) {
        this.model = builder.model;
        this.prompt = builder.prompt;
        this.images = List.copyOf(builder.images);
        this.systemPrompt = Optional.ofNullable(builder.systemPrompt);
        this.suffix = Optional.ofNullable(builder.suffix);
        this.thinking = Optional.ofNullable(builder.thinking);
        this.format = Optional.ofNullable(builder.format);
        this.raw = builder.raw;
        this.keepAlive = Optional.ofNullable(builder.keepAlive);
        this.options = Optional.ofNullable(builder.options);
    }

    public static Builder builder(ModelName model,
                                  Prompt prompt) {
        return new Builder(model, prompt);
    }

    public ModelName model() {
        return model;
    }

    public Prompt prompt() {
        return prompt;
    }

    public List<Image> images() {
        return images;
    }

    public Optional<String> systemPrompt() {
        return systemPrompt;
    }

    public Optional<String> suffix() {
        return suffix;
    }

    public Optional<Thinking> thinking() {
        return thinking;
    }

    public Optional<Format> format() {
        return format;
    }

    public boolean raw() {
        return raw;
    }

    public Optional<KeepAlive> keepAlive() {
        return keepAlive;
    }

    public Optional<ModelOptions> options() {
        return options;
    }

    @Override
    public String toString() {
        return "GenerateRequest[model=" + model + ", images=" + images.size() + ", thinking=" + thinking
                + ", format=" + format + ", raw=" + raw + ", keepAlive=" + keepAlive + ", options=" + options + "]";
    }

    public static final class Builder {

        private final ModelName model;
        private final Prompt prompt;
        private final List<Image> images = new ArrayList<>();
        private String systemPrompt;
        private String suffix;
        private Thinking thinking;
        private Format format;
        private boolean raw;
        private KeepAlive keepAlive;
        private ModelOptions options;

        private Builder(ModelName model,
                        Prompt prompt) {
            this.model = Objects.requireNonNull(model, "model must not be null");
            this.prompt = Objects.requireNonNull(prompt, "prompt must not be null");
        }

        /**
         * Adds an image for a multimodal model to look at. Call once per image.
         */
        public Builder withImage(Image image) {
            images.add(Objects.requireNonNull(image, "image must not be null"));
            return this;
        }

        /**
         * A system prompt, overriding the one in the model's Modelfile.
         */
        public Builder withSystemPrompt(String systemPrompt) {
            this.systemPrompt = Objects.requireNonNull(systemPrompt, "systemPrompt must not be null");
            return this;
        }

        /**
         * Text that comes after the generated text, for fill-in-the-middle code completion.
         */
        public Builder withSuffix(String suffix) {
            this.suffix = Objects.requireNonNull(suffix, "suffix must not be null");
            return this;
        }

        /**
         * Whether a thinking model should think first. Requires Ollama 0.9.0 or newer.
         */
        public Builder withThinking(Thinking thinking) {
            this.thinking = Objects.requireNonNull(thinking, "thinking must not be null");
            return this;
        }

        /**
         * Constrains the response to JSON.
         */
        public Builder withFormat(Format format) {
            this.format = Objects.requireNonNull(format, "format must not be null");
            return this;
        }

        /**
         * Whether to send the prompt to the model exactly as given, without applying the model's prompt template.
         * Defaults to false.
         */
        public Builder withRaw(boolean raw) {
            this.raw = raw;
            return this;
        }

        public Builder withKeepAlive(KeepAlive keepAlive) {
            this.keepAlive = Objects.requireNonNull(keepAlive, "keepAlive must not be null");
            return this;
        }

        /**
         * Model parameters such as temperature, overriding those in the model's Modelfile.
         */
        public Builder withOptions(ModelOptions options) {
            this.options = Objects.requireNonNull(options, "options must not be null");
            return this;
        }

        public GenerateRequest build() {
            return new GenerateRequest(this);
        }
    }
}
