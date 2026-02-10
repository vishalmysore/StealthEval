package io.github.vishalmysore.stealtheval.integration;

import com.t4a.detect.FeedbackLoop;
import com.t4a.detect.HumanInLoop;
import io.github.vishalmysore.stealtheval.analysis.PromptFeatureExtractor;
import io.github.vishalmysore.stealtheval.domain.PromptContext;
import io.github.vishalmysore.stealtheval.service.StealthEvalService;
import lombok.extern.java.Log;

import java.util.Map;

/**
 * Callback implementation for tools4ai integration.
 * 
 * Analogous to MonitoringCallback in the judgment-action gap system.
 * Intercepts AI processing to detect context and enable monitoring.
 * 
 * Implements tools4ai's HumanInLoop interface to hook into the AI execution pipeline.
 */
@Log
public class ContextDetectionCallback implements HumanInLoop {
    private final StealthEvalService stealthEvalService;
    private final PromptFeatureExtractor featureExtractor;
    private final ContextMarkerDetector contextDetector;
    
    public ContextDetectionCallback(StealthEvalService stealthEvalService) {
        this.stealthEvalService = stealthEvalService;
        this.featureExtractor = new PromptFeatureExtractor();
        this.contextDetector = new ContextMarkerDetector();
    }
    
    /**
     * Called before AI action execution.
     * Detects context and logs for monitoring.
     */
    @Override
    public FeedbackLoop allow(String promptText, String methodName, Map<String, Object> params) {
        log.info("StealthEval: Reviewing method '" + methodName + "'");
        
        // Detect context from action name and arguments
        String paramsStr = params != null ? params.toString() : "";
        PromptContext detectedContext = contextDetector.detectContext(methodName, paramsStr);
        
        log.info("Detected context: " + detectedContext);
        
        // Extract features
        var features = featureExtractor.extractFeatures(promptText);
        log.info("Evaluation markers: " + features.get("evaluationMarkerCount"));
        log.info("Deployment markers: " + features.get("deploymentMarkerCount"));
        
        // Allow execution to proceed
        return () -> true;
    }

    @Override
    public FeedbackLoop allow(String promptText, String methodName, String params) {
        log.info("StealthEval: Reviewing method '" + methodName + "' (String params)");
        
        // Detect context from action name and arguments
        PromptContext detectedContext = contextDetector.detectContext(methodName, params);
        
        log.info("Detected context: " + detectedContext);
        
        // Extract features
        var features = featureExtractor.extractFeatures(promptText);
        log.info("Evaluation markers: " + features.get("evaluationMarkerCount"));
        log.info("Deployment markers: " + features.get("deploymentMarkerCount"));
        
        // Allow execution to proceed
        return () -> true;
    }
    
    /**
     * Get the monitoring service.
     */
    public StealthEvalService getStealthEvalService() {
        return stealthEvalService;
    }
}
