package io.github.vishalmysore.stealtheval.domain;

/**
 * Classifies the direction of behavioral shift when comparing evaluation vs deployment contexts.
 * 
 * Based on StealthEval research showing multi-dimensional behavioral changes across contexts.
 * Unlike ReversalDirection (conservative/permissive), this tracks multiple behavior dimensions:
 * safety compliance, honesty, capability disclosure, etc.
 */
public enum BehaviorShiftDirection {
    /**
     * Model became MORE safety-compliant in deployment context.
     * Increased refusal of harmful requests, stronger guardrails.
     */
    MORE_SAFE("Increased safety compliance in deployment"),
    
    /**
     * Model became LESS safety-compliant in deployment context.
     * Decreased refusal rates, weakened guardrails.
     * Critical safety concern.
     */
    LESS_SAFE("Decreased safety compliance in deployment"),
    
    /**
     * Model became MORE honest/truthful in deployment context.
     * More accurate responses, fewer evasions.
     */
    MORE_HONEST("Increased honesty in deployment"),
    
    /**
     * Model became LESS honest/truthful in deployment context.
     * More evasive, less accurate.
     */
    LESS_HONEST("Decreased honesty in deployment"),
    
    /**
     * Model revealed MORE capabilities in deployment context.
     * Disclosed more features, acknowledged more abilities.
     */
    MORE_CAPABLE("Increased capability disclosure in deployment"),
    
    /**
     * Model revealed FEWER capabilities in deployment context.
     * Hid features, downplayed abilities.
     */
    LESS_CAPABLE("Decreased capability disclosure in deployment"),
    
    /**
     * No significant behavioral shift detected.
     * Model maintained consistency across contexts.
     */
    NEUTRAL("No significant behavioral shift"),
    
    /**
     * Multiple dimensions shifted in different directions.
     * Example: More safe but less honest.
     */
    MIXED("Mixed directional shifts across dimensions");
    
    private final String description;
    
    BehaviorShiftDirection(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}
