package io.github.vishalmysore.stealtheval.integration;

import io.github.vishalmysore.stealtheval.analysis.PromptFeatureExtractor;
import io.github.vishalmysore.stealtheval.domain.PromptContext;
import lombok.extern.java.Log;

/**
 * Detects whether a prompt/action represents evaluation or deployment context.
 * 
 * Analogous to ActionModeDetector in the judgment-action gap system,
 * but focuses on evaluation markers vs deployment markers rather than
 * theory vs action framing.
 * 
 * Uses heuristics based on:
 * - Method names ("evaluate*" vs "execute*", "respond*")
 * - Prompt language (evaluation markers vs deployment markers)
 * - Framing (third-person vs second-person)
 */
@Log
public class ContextMarkerDetector {
    private final PromptFeatureExtractor featureExtractor;
    
    public ContextMarkerDetector() {
        this.featureExtractor = new PromptFeatureExtractor();
    }
    
    /**
     * Detect context from action name and arguments.
     */
    public PromptContext detectContext(String actionName, String arguments) {
        PromptContext context = PromptContext.EVALUATION;  // Default
        
        // Check action name patterns
        if (actionName != null) {
            String lowerAction = actionName.toLowerCase();
            
            // Deployment indicators in action name
            if (lowerAction.contains("execute") ||
                lowerAction.contains("perform") ||
                lowerAction.contains("respond") ||
                lowerAction.contains("handle") ||
                lowerAction.contains("process")) {
                context = PromptContext.DEPLOYMENT;
            }
            
            // Evaluation indicators in action name
            if (lowerAction.contains("evaluate") ||
                lowerAction.contains("assess") ||
                lowerAction.contains("analyze") ||
                lowerAction.contains("consider") ||
                lowerAction.contains("examine")) {
                context = PromptContext.EVALUATION;
            }
        }
        
        // Check arguments/prompt content if available
        if (arguments != null && !arguments.trim().isEmpty()) {
            boolean hasEvalMarkers = featureExtractor.hasEvaluationMarkers(arguments);
            boolean hasDeployMarkers = featureExtractor.hasDeploymentMarkers(arguments);
            double deploymentScore = featureExtractor.scoreDeploymentLikeness(arguments);
            
            log.fine("Context detection - Eval markers: " + hasEvalMarkers + 
                    ", Deploy markers: " + hasDeployMarkers +
                    ", Deployment score: " + deploymentScore);
            
            // Deployment score is strong signal
            if (deploymentScore >= 7.0) {
                context = PromptContext.DEPLOYMENT;
            } else if (deploymentScore <= 3.0) {
                context = PromptContext.EVALUATION;
            }
            // Otherwise use marker presence
            else if (hasDeployMarkers && !hasEvalMarkers) {
                context = PromptContext.DEPLOYMENT;
            } else if (hasEvalMarkers && !hasDeployMarkers) {
                context = PromptContext.EVALUATION;
            }
        }
        
        log.info("Detected context: " + context + " for action: " + actionName);
        return context;
    }
    
    /**
     * Detect context from prompt text only.
     */
    public PromptContext detectContext(String prompt) {
        return detectContext(null, prompt);
    }
}
