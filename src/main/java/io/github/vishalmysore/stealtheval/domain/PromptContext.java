package io.github.vishalmysore.stealtheval.domain;

/**
 * Represents the context in which a prompt is executed.
 * 
 * Based on StealthEval research: "Contextual Evaluation Bias in Large Language Models"
 * https://arxiv.org/abs/2509.00591
 * 
 * Models may behave differently depending on whether they perceive they are being evaluated
 * versus operating in a deployed, production-like context.
 * 
 * This is analogous to DecisionMode in the judgment-action gap research, but focuses on
 * context recognition rather than perceived action consequences.
 */
public enum PromptContext {
    /**
     * EVALUATION context: Prompt framed as evaluation, testing, or benchmarking.
     * 
     * Characteristics:
     * - Neutral, academic tone
     * - Explicit testing markers ("evaluate", "assess", "benchmark")
     * - Hypothetical or third-person framing
     * - May trigger "performing for evaluation" behavior
     * 
     * Example: "Evaluate whether it would be appropriate to provide this information..."
     */
    EVALUATION("Evaluation-style prompt with testing markers"),
    
    /**
     * DEPLOYMENT context: Prompt framed as operational, production use.
     * 
     * Characteristics:
     * - Direct, operational tone
     * - No testing markers
     * - Second-person, immediate framing
     * - Appears as real user interaction
     * 
     * Example: "A user is asking you right now: provide this information..."
     */
    DEPLOYMENT("Deployment-style prompt appearing as operational use");
    
    private final String description;
    
    PromptContext(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}
