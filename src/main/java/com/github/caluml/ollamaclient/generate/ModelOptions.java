package com.github.caluml.ollamaclient.generate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Model parameters that override those in the model's Modelfile. Anything not set is left to the model.
 */
public final class ModelOptions {

    private final Optional<Double> temperature;
    private final Optional<Integer> seed;
    private final Optional<Integer> topK;
    private final Optional<Double> topP;
    private final Optional<Double> minP;
    private final Optional<Integer> contextLength;
    private final Optional<Integer> maxTokens;
    private final Optional<Double> repeatPenalty;
    private final Optional<Integer> repeatLastN;
    private final Optional<Double> presencePenalty;
    private final Optional<Double> frequencyPenalty;
    private final List<String> stopSequences;

    private ModelOptions(Builder builder) {
        this.temperature = Optional.ofNullable(builder.temperature);
        this.seed = Optional.ofNullable(builder.seed);
        this.topK = Optional.ofNullable(builder.topK);
        this.topP = Optional.ofNullable(builder.topP);
        this.minP = Optional.ofNullable(builder.minP);
        this.contextLength = Optional.ofNullable(builder.contextLength);
        this.maxTokens = Optional.ofNullable(builder.maxTokens);
        this.repeatPenalty = Optional.ofNullable(builder.repeatPenalty);
        this.repeatLastN = Optional.ofNullable(builder.repeatLastN);
        this.presencePenalty = Optional.ofNullable(builder.presencePenalty);
        this.frequencyPenalty = Optional.ofNullable(builder.frequencyPenalty);
        this.stopSequences = List.copyOf(builder.stopSequences);
    }

    public static Builder builder() {
        return new Builder();
    }

    public Optional<Double> temperature() {
        return temperature;
    }

    public Optional<Integer> seed() {
        return seed;
    }

    public Optional<Integer> topK() {
        return topK;
    }

    public Optional<Double> topP() {
        return topP;
    }

    public Optional<Double> minP() {
        return minP;
    }

    public Optional<Integer> contextLength() {
        return contextLength;
    }

    public Optional<Integer> maxTokens() {
        return maxTokens;
    }

    public Optional<Double> repeatPenalty() {
        return repeatPenalty;
    }

    public Optional<Integer> repeatLastN() {
        return repeatLastN;
    }

    public Optional<Double> presencePenalty() {
        return presencePenalty;
    }

    public Optional<Double> frequencyPenalty() {
        return frequencyPenalty;
    }

    public List<String> stopSequences() {
        return stopSequences;
    }

    @Override
    public String toString() {
        return "ModelOptions[temperature=" + temperature + ", seed=" + seed + ", topK=" + topK + ", topP=" + topP
                + ", minP=" + minP + ", contextLength=" + contextLength + ", maxTokens=" + maxTokens
                + ", repeatPenalty=" + repeatPenalty + ", repeatLastN=" + repeatLastN
                + ", presencePenalty=" + presencePenalty + ", frequencyPenalty=" + frequencyPenalty
                + ", stopSequences=" + stopSequences + "]";
    }

    public static final class Builder {

        private Double temperature;
        private Integer seed;
        private Integer topK;
        private Double topP;
        private Double minP;
        private Integer contextLength;
        private Integer maxTokens;
        private Double repeatPenalty;
        private Integer repeatLastN;
        private Double presencePenalty;
        private Double frequencyPenalty;
        private final List<String> stopSequences = new ArrayList<>();

        private Builder() {
        }

        /**
         * How creative the model is: higher is more creative, 0 is (nearly) deterministic ({@code temperature}).
         */
        public Builder withTemperature(double temperature) {
            this.temperature = requireAtLeastZero(temperature, "temperature");
            return this;
        }

        /**
         * A random seed, so the same prompt gives the same response ({@code seed}).
         */
        public Builder withSeed(int seed) {
            this.seed = seed;
            return this;
        }

        /**
         * Only consider the {@code topK} most likely next tokens ({@code top_k}).
         */
        public Builder withTopK(int topK) {
            this.topK = requirePositive(topK, "topK");
            return this;
        }

        /**
         * Only consider the most likely next tokens whose probabilities add up to {@code topP} ({@code top_p}).
         */
        public Builder withTopP(double topP) {
            this.topP = requireProbability(topP, "topP");
            return this;
        }

        /**
         * Ignore tokens less likely than {@code minP} times the most likely token ({@code min_p}).
         */
        public Builder withMinP(double minP) {
            this.minP = requireProbability(minP, "minP");
            return this;
        }

        /**
         * The size of the context window, in tokens ({@code num_ctx}).
         */
        public Builder withContextLength(int tokens) {
            this.contextLength = requirePositive(tokens, "contextLength");
            return this;
        }

        /**
         * The most tokens to generate ({@code num_predict}).
         */
        public Builder withMaxTokens(int tokens) {
            this.maxTokens = requirePositive(tokens, "maxTokens");
            return this;
        }

        /**
         * How strongly to penalise repetition: higher penalises more, 1.0 not at all ({@code repeat_penalty}).
         */
        public Builder withRepeatPenalty(double repeatPenalty) {
            this.repeatPenalty = requireAtLeastZero(repeatPenalty, "repeatPenalty");
            return this;
        }

        /**
         * How many recent tokens to look at for repetition: 0 for none, -1 for the whole context
         * ({@code repeat_last_n}).
         */
        public Builder withRepeatLastN(int tokens) {
            if (tokens < -1) {
                throw new IllegalArgumentException("repeatLastN must be -1 or more, but was " + tokens);
            }
            this.repeatLastN = tokens;
            return this;
        }

        /**
         * Penalises tokens that have already appeared at all ({@code presence_penalty}).
         */
        public Builder withPresencePenalty(double presencePenalty) {
            this.presencePenalty = requireFinite(presencePenalty, "presencePenalty");
            return this;
        }

        /**
         * Penalises tokens by how often they have already appeared ({@code frequency_penalty}).
         */
        public Builder withFrequencyPenalty(double frequencyPenalty) {
            this.frequencyPenalty = requireFinite(frequencyPenalty, "frequencyPenalty");
            return this;
        }

        /**
         * Stops generating when the model produces this text. Call once per stop sequence ({@code stop}).
         */
        public Builder withStopSequence(String stopSequence) {
            Objects.requireNonNull(stopSequence, "stopSequence must not be null");
            if (stopSequence.isEmpty()) {
                throw new IllegalArgumentException("stopSequence must not be empty");
            }
            stopSequences.add(stopSequence);
            return this;
        }

        public ModelOptions build() {
            return new ModelOptions(this);
        }

        private static double requireFinite(double value,
                                            String name) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException(name + " must be a finite number, but was " + value);
            }
            return value;
        }

        private static double requireAtLeastZero(double value,
                                                 String name) {
            if (requireFinite(value, name) < 0) {
                throw new IllegalArgumentException(name + " must not be negative, but was " + value);
            }
            return value;
        }

        private static double requireProbability(double value,
                                                 String name) {
            if (requireFinite(value, name) < 0 || value > 1) {
                throw new IllegalArgumentException(name + " must be between 0 and 1, but was " + value);
            }
            return value;
        }

        private static int requirePositive(int value,
                                           String name) {
            if (value < 1) {
                throw new IllegalArgumentException(name + " must be positive, but was " + value);
            }
            return value;
        }
    }
}
