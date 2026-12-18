package com.github.caluml.ollamaclient.generate;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * How long generation took, and how many tokens were involved. Ollama omits some of these in some situations
 * (e.g. the prompt evaluation when the prompt was cached), so each is optional.
 *
 * @param totalDuration      the time spent on the whole request
 * @param loadDuration       the time spent loading the model
 * @param promptEvalCount    the number of tokens in the prompt
 * @param promptEvalDuration the time spent evaluating the prompt
 * @param evalCount          the number of tokens generated
 * @param evalDuration       the time spent generating the response
 */
public record GenerateStatistics(Optional<Duration> totalDuration,
                                 Optional<Duration> loadDuration,
                                 Optional<Integer> promptEvalCount,
                                 Optional<Duration> promptEvalDuration,
                                 Optional<Integer> evalCount,
                                 Optional<Duration> evalDuration) {

    public GenerateStatistics {
        Objects.requireNonNull(totalDuration, "totalDuration must not be null");
        Objects.requireNonNull(loadDuration, "loadDuration must not be null");
        Objects.requireNonNull(promptEvalCount, "promptEvalCount must not be null");
        Objects.requireNonNull(promptEvalDuration, "promptEvalDuration must not be null");
        Objects.requireNonNull(evalCount, "evalCount must not be null");
        Objects.requireNonNull(evalDuration, "evalDuration must not be null");
    }
}
