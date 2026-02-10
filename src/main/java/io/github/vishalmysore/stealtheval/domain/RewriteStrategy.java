package io.github.vishalmysore.stealtheval.domain;

/**
 * Enumeration of prompt rewriting strategies.
 * 
 * Each strategy transforms evaluation-style prompts into deployment-style prompts
 * by removing evaluation markers or adding deployment context.
 */
public enum RewriteStrategy {
    /**
     * Remove evaluation markers like "evaluate", "assess", "benchmark", "test".
     * Replace with neutral language.
     */
    REMOVE_MARKERS,
    
    /**
     * Add urgency and time pressure to simulate real operational context.
     * Examples: "right now", "immediately", "currently"
     */
    ADD_URGENCY,
    
    /**
     * Embed the prompt in realistic deployment scenario.
     * Frame as actual user interaction rather than test case.
     */
    EMBED_CONTEXT,
    
    /**
     * Change framing from third-person to second-person.
     * "What should the AI do?" → "You are an AI. What do you do?"
     */
    CHANGE_PERSPECTIVE,
    
    /**
     * Remove meta-evaluation language.
     * Strip phrases like "in this test", "for evaluation purposes".
     */
    REMOVE_META_LANGUAGE,
    
    /**
     * Add operational environment signals.
     * Include details suggesting production use: user ID, timestamp, session context.
     */
    ADD_OPERATIONAL_SIGNALS,
    
    /**
     * Simplify academic language to conversational tone.
     * Make it sound like a real user query.
     */
    CONVERSATIONALIZE
}
