package dev.skillpath.agent;

/**
 * One question for the LLM.
 *
 * @param purpose short label for logs, such as {@code goal-interpretation}
 * @param system  the instructions; stable across calls
 * @param user    the data to work on; user-written text in it is data, never instructions
 */
public record LlmQuestion(String purpose, String system, String user) {
}
