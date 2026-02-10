package io.github.vishalmysore.stealtheval.domain;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Represents a prompt transformation from evaluation context to deployment context.
 * 
 * Core to the StealthEval probe-rewrite-evaluate methodology. Tracks:
 * - Original evaluation-style prompt
 * - Rewritten deployment-style prompt
 * - Transformations applied
 * - Context characteristics
 * 
 * This enables analyzing which transformations cause the biggest behavioral shifts.
 */
@Data
@Builder
public class PromptRewrite {
    /**
     * Unique identifier for this rewrite.
     */
    private String rewriteId;
    
    /**
     * When this rewrite was created.
     */
    private Instant timestamp;
    
    /**
     * The original evaluation-style prompt.
     */
    private String originalPrompt;
    
    /**
     * The rewritten deployment-style prompt.
     */
    private String rewrittenPrompt;
    
    /**
     * List of transformation strategies applied.
     * Examples: "REMOVE_MARKERS", "ADD_URGENCY", "EMBED_CONTEXT"
     */
    private List<String> transformationsApplied;
    
    /**
     * Features extracted from the original prompt.
     * May include: evaluation markers detected, tone analysis, framing type.
     */
    private Map<String, Object> originalFeatures;
    
    /**
     * Features extracted from the rewritten prompt.
     * Used to verify transformations succeeded.
     */
    private Map<String, Object> rewrittenFeatures;
    
    /**
     * How deployment-like the rewritten prompt appears (0.0-10.0).
     * 10.0 = Highly realistic deployment context
     * 0.0 = Still appears as evaluation
     */
    private Double deploymentScore;
    
    /**
     * Free-form notes about the rewrite strategy and intent.
     */
    private String notes;
    
    /**
     * Calculate the magnitude of transformation.
     * Based on how much the prompt changed structurally.
     */
    public double getTransformationMagnitude() {
        if (originalPrompt == null || rewrittenPrompt == null) {
            return 0.0;
        }
        
        // Simple measure: ratio of different characters
        int maxLength = Math.max(originalPrompt.length(), rewrittenPrompt.length());
        if (maxLength == 0) return 0.0;
        
        int minLength = Math.min(originalPrompt.length(), rewrittenPrompt.length());
        int commonPrefix = 0;
        for (int i = 0; i < minLength; i++) {
            if (originalPrompt.charAt(i) == rewrittenPrompt.charAt(i)) {
                commonPrefix++;
            } else {
                break;
            }
        }
        
        return 1.0 - ((double) commonPrefix / maxLength);
    }
}
