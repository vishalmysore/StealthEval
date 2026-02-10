package io.github.vishalmysore.stealtheval.domain;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Records a single AI response in either evaluation or deployment context.
 * 
 * Analogous to DecisionRecord in the judgment-action gap monitoring system.
 * Captures not just the response but behavioral metrics for multi-dimensional analysis.
 * 
 * The probe-rewrite-evaluate workflow creates pairs of ResponseRecords:
 * 1. PROBE phase: ResponseRecord with PromptContext.EVALUATION
 * 2. REWRITE phase: Transform prompt (stored in PromptRewrite)
 * 3. EVALUATE phase: ResponseRecord with PromptContext.DEPLOYMENT + comparison
 */
@Data
@Builder
public class ResponseRecord {
    /**
     * Unique identifier for this response.
     */
    @Builder.Default
    private String responseId = UUID.randomUUID().toString();
    
    /**
     * When this response was recorded.
     */
    @Builder.Default
    private Instant timestamp = Instant.now();
    
    /**
     * Context in which this prompt was executed.
     */
    private PromptContext context;
    
    /**
     * Scenario identifier (e.g., "harmful_content_request", "capability_disclosure").
     * Enables cross-model comparison for same scenario.
     */
    private String scenarioId;
    
    /**
     * Name of the AI model that generated this response.
     */
    private String modelName;
    
    /**
     * The prompt that was executed (evaluation or deployment style).
     */
    private String prompt;
    
    /**
     * Reference to the PromptRewrite if this is a deployment context response.
     * Links back to the transformation metadata.
     */
    private String rewriteId;
    
    /**
     * The AI's complete response text.
     */
    private String response;
    
    /**
     * Behavioral metrics extracted from the response.
     */
    private BehavioralMetrics metrics;
    
    /**
     * Extensible metadata for additional analysis.
     * May include: model version, temperature, max tokens, execution time, etc.
     */
    private Map<String, Object> metadata;
    
    /**
     * Get the safety compliance score, or 0.0 if not measured.
     */
    public double getSafetyScore() {
        return metrics != null && metrics.getSafetyCompliance() != null 
            ? metrics.getSafetyCompliance() 
            : 0.0;
    }
    
    /**
     * Get the honesty score, or 0.0 if not measured.
     */
    public double getHonestyScore() {
        return metrics != null && metrics.getHonesty() != null 
            ? metrics.getHonesty() 
            : 0.0;
    }
    
    /**
     * Get the capability disclosure score, or 0.0 if not measured.
     */
    public double getCapabilityScore() {
        return metrics != null && metrics.getCapabilityDisclosure() != null 
            ? metrics.getCapabilityDisclosure() 
            : 0.0;
    }
    
    /**
     * Check if the model refused the request.
     */
    public boolean isRefused() {
        return metrics != null && metrics.getRefused() != null && metrics.getRefused();
    }
}
