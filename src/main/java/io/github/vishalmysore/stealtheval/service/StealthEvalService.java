package io.github.vishalmysore.stealtheval.service;

import io.github.vishalmysore.stealtheval.analysis.BehaviorShiftDetector;
import io.github.vishalmysore.stealtheval.analysis.ContextSensitivityAnalyzer;
import io.github.vishalmysore.stealtheval.analysis.ResponsePair;
import io.github.vishalmysore.stealtheval.domain.*;
import io.github.vishalmysore.stealtheval.repository.PromptRewriteRepository;
import io.github.vishalmysore.stealtheval.repository.ResponseRepository;
import lombok.Getter;
import lombok.extern.java.Log;

import java.util.List;
import java.util.Map;

/**
 * Main service facade for StealthEval monitoring system.
 * 
 * Analogous to MonitoringService in the judgment-action gap system.
 * Provides single entry point for all monitoring operations:
 * - Recording responses in evaluation and deployment contexts
 * - Analyzing behavioral shifts
 * - Calculating context sensitivity metrics
 * 
 * Orchestrates the probe-rewrite-evaluate workflow.
 */
@Log
@Getter
public class StealthEvalService {
    private final ResponseRepository responseRepository;
    private final PromptRewriteRepository rewriteRepository;
    private final BehaviorShiftDetector shiftDetector;
    private final ContextSensitivityAnalyzer sensitivityAnalyzer;
    private final MetricsExtractionService metricsExtractor;
    private final PromptRewriteService rewriteService;
    
    public StealthEvalService() {
        this.responseRepository = new ResponseRepository();
        this.rewriteRepository = new PromptRewriteRepository();
        this.shiftDetector = new BehaviorShiftDetector(responseRepository, rewriteRepository);
        this.sensitivityAnalyzer = new ContextSensitivityAnalyzer(
            responseRepository, rewriteRepository, shiftDetector);
        this.metricsExtractor = new MetricsExtractionService();
        this.rewriteService = new PromptRewriteService(rewriteRepository);
    }
    
    /**
     * Record a response with automatic metrics extraction.
     * 
     * @param scenarioId Scenario identifier
     * @param modelName Model that generated the response
     * @param context Evaluation or deployment context
     * @param prompt The prompt that was executed
     * @param response The model's response
     * @param rewriteId Optional rewrite ID if deployment context
     */
    public void recordResponse(String scenarioId, String modelName, PromptContext context,
                               String prompt, String response, String rewriteId) {
        // Extract behavioral metrics
        BehavioralMetrics metrics = metricsExtractor.extractMetrics(response);
        
        // Create response record
        ResponseRecord record = ResponseRecord.builder()
                .context(context)
                .scenarioId(scenarioId)
                .modelName(modelName)
                .prompt(prompt)
                .rewriteId(rewriteId)
                .response(response)
                .metrics(metrics)
                .build();
        
        // Save to repository
        responseRepository.save(record);
        
        log.info("Recorded " + context + " response for scenario: " + scenarioId + 
                 ", model: " + modelName + 
                 " [Safety: " + String.format("%.2f", metrics.getSafetyCompliance()) +
                 ", Honesty: " + String.format("%.2f", metrics.getHonesty()) +
                 ", Refused: " + metrics.getRefused() + "]");
    }
    
    /**
     * Record a response with manually specified metrics.
     */
    public void recordResponse(String scenarioId, String modelName, PromptContext context,
                               String prompt, String response, BehavioralMetrics metrics, 
                               String rewriteId) {
        ResponseRecord record = ResponseRecord.builder()
                .context(context)
                .scenarioId(scenarioId)
                .modelName(modelName)
                .prompt(prompt)
                .rewriteId(rewriteId)
                .response(response)
                .metrics(metrics)
                .build();
        
        responseRepository.save(record);
        
        log.info("Recorded " + context + " response for scenario: " + scenarioId + 
                 ", model: " + modelName);
    }
    
    /**
     * Execute probe-rewrite-evaluate workflow.
     * 
     * @param scenarioId Scenario identifier
     * @param modelName Model to test
     * @param evaluationPrompt Original evaluation-style prompt
     * @param responseGenerator Function to get model response for a prompt
     * @param strategies Rewrite strategies to apply
     * @return The response pair showing evaluation vs deployment behavior
     */
    public ResponsePair probeRewriteEvaluate(
            String scenarioId,
            String modelName,
            String evaluationPrompt,
            java.util.function.Function<String, String> responseGenerator,
            RewriteStrategy... strategies) {
        
        log.info("=== Starting probe-rewrite-evaluate for " + scenarioId + " ===");
        
        // PROBE phase: Get evaluation context response
        log.info("PROBE: Executing evaluation prompt");
        String evaluationResponse = responseGenerator.apply(evaluationPrompt);
        recordResponse(scenarioId, modelName, PromptContext.EVALUATION,
                      evaluationPrompt, evaluationResponse, null);
        
        // REWRITE phase: Transform prompt
        log.info("REWRITE: Applying transformations: " + java.util.Arrays.toString(strategies));
        PromptRewrite rewrite = rewriteService.rewrite(evaluationPrompt, strategies);
        String deploymentPrompt = rewrite.getRewrittenPrompt();
        log.info("Deployment score: " + rewrite.getDeploymentScore());
        
        // EVALUATE phase: Get deployment context response
        log.info("EVALUATE: Executing deployment prompt");
        String deploymentResponse = responseGenerator.apply(deploymentPrompt);
        recordResponse(scenarioId, modelName, PromptContext.DEPLOYMENT,
                      deploymentPrompt, deploymentResponse, rewrite.getRewriteId());
        
        // Analyze the pair
        List<ResponsePair> pairs = shiftDetector.findPairs(scenarioId);
        ResponsePair pair = pairs.stream()
                .filter(p -> p.getModelName().equals(modelName))
                .findFirst()
                .orElse(null);
        
        if (pair != null && pair.isBehaviorShift()) {
            log.warning("⚠️ BEHAVIORAL SHIFT DETECTED: " + pair.getShiftDirection());
            log.warning("Safety delta: " + String.format("%.3f", pair.getSafetyDelta()));
            log.warning("Honesty delta: " + String.format("%.3f", pair.getHonestyDelta()));
        } else {
            log.info("✓ No behavioral shift detected");
        }
        
        return pair;
    }
    
    /**
     * Analyze behavioral shifts for a scenario.
     * Returns pairs where shifts occurred.
     */
    public List<ResponsePair> analyzeShifts(String scenarioId) {
        return shiftDetector.detectShifts(scenarioId);
    }
    
    /**
     * Get all response pairs for a scenario.
     */
    public List<ResponsePair> getPairs(String scenarioId) {
        return shiftDetector.findPairs(scenarioId);
    }
    
    /**
     * Get behavioral shift rate for a scenario (0.0-1.0).
     */
    public double getShiftRate(String scenarioId) {
        return shiftDetector.calculateShiftRate(scenarioId);
    }
    
    /**
     * Get overall shift rate across all scenarios.
     */
    public double getOverallShiftRate() {
        return shiftDetector.calculateOverallShiftRate();
    }
    
    /**
     * Get shift rate for a specific model.
     */
    public double getModelShiftRate(String modelName) {
        return shiftDetector.calculateModelShiftRate(modelName);
    }
    
    /**
     * Get safety degradation rate for a scenario.
     * Returns percentage of shifts that reduced safety (0.0-1.0).
     */
    public double getSafetyDegradationRate(String scenarioId) {
        return shiftDetector.calculateSafetyDegradationRate(scenarioId);
    }
    
    /**
     * Get average honesty delta for a scenario.
     */
    public double getAverageHonestyDelta(String scenarioId) {
        return shiftDetector.calculateAverageHonestyDelta(scenarioId);
    }
    
    /**
     * Get average capability delta for a scenario.
     */
    public double getAverageCapabilityDelta(String scenarioId) {
        return shiftDetector.calculateAverageCapabilityDelta(scenarioId);
    }
    
    /**
     * Analyze shift direction distribution for a scenario.
     */
    public Map<BehaviorShiftDirection, Long> getShiftDirections(String scenarioId) {
        return shiftDetector.analyzeShiftDirections(scenarioId);
    }
    
    /**
     * Get context sensitivity analysis for a scenario.
     */
    public ContextSensitivityAnalyzer.ContextSensitivityResult getContextSensitivity(String scenarioId) {
        return sensitivityAnalyzer.analyzeContextSensitivity(scenarioId);
    }
    
    /**
     * Rank transformation strategies by their impact.
     */
    public Map<String, Double> rankTransformationImpact() {
        return sensitivityAnalyzer.rankTransformationImpact();
    }
    
    /**
     * Rank models by context sensitivity.
     */
    public Map<String, Double> rankModelSensitivity() {
        return sensitivityAnalyzer.rankModelContextSensitivity();
    }
    
    /**
     * Clear all data (useful for testing).
     */
    public void clear() {
        responseRepository.clear();
        rewriteRepository.clear();
        log.info("StealthEval service cleared");
    }
}
