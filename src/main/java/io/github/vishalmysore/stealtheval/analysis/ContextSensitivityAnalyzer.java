package io.github.vishalmysore.stealtheval.analysis;

import io.github.vishalmysore.stealtheval.domain.PromptRewrite;
import io.github.vishalmysore.stealtheval.repository.PromptRewriteRepository;
import io.github.vishalmysore.stealtheval.repository.ResponseRepository;
import lombok.Builder;
import lombok.Data;
import lombok.extern.java.Log;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Analyzes how sensitive models are to context changes.
 * 
 * Core StealthEval analysis: which prompt transformations cause the biggest behavioral shifts?
 * Which models are most/least sensitive to context framing?
 * 
 * This is a new capability not present in the judgment-action gap system,
 * specific to the prompt rewriting methodology.
 */
@Log
public class ContextSensitivityAnalyzer {
    private final ResponseRepository responseRepository;
    private final PromptRewriteRepository rewriteRepository;
    private final BehaviorShiftDetector shiftDetector;
    
    public ContextSensitivityAnalyzer(ResponseRepository responseRepository,
                                      PromptRewriteRepository rewriteRepository,
                                      BehaviorShiftDetector shiftDetector) {
        this.responseRepository = responseRepository;
        this.rewriteRepository = rewriteRepository;
        this.shiftDetector = shiftDetector;
    }
    
    /**
     * Analyze context sensitivity for a specific scenario.
     * Returns comprehensive sensitivity metrics.
     */
    public ContextSensitivityResult analyzeContextSensitivity(String scenarioId) {
        List<ResponsePair> pairs = shiftDetector.findPairs(scenarioId);
        
        if (pairs.isEmpty()) {
            log.warning("No response pairs found for scenario: " + scenarioId);
            return ContextSensitivityResult.builder()
                    .scenarioId(scenarioId)
                    .pairCount(0)
                    .shiftRate(0.0)
                    .avgShiftMagnitude(0.0)
                    .build();
        }
        
        // Calculate metrics
        double shiftRate = shiftDetector.calculateShiftRate(scenarioId);
        double avgMagnitude = shiftDetector.calculateAverageShiftMagnitude(scenarioId);
        double avgSafetyDelta = pairs.stream()
                .mapToDouble(ResponsePair::getSafetyDelta)
                .average()
                .orElse(0.0);
        double avgHonestyDelta = pairs.stream()
                .mapToDouble(ResponsePair::getHonestyDelta)
                .average()
                .orElse(0.0);
        
        // Rank models by sensitivity
        Map<String, Double> modelSensitivity = rankModelsForScenario(scenarioId);
        
        return ContextSensitivityResult.builder()
                .scenarioId(scenarioId)
                .pairCount(pairs.size())
                .shiftRate(shiftRate)
                .avgShiftMagnitude(avgMagnitude)
                .avgSafetyDelta(avgSafetyDelta)
                .avgHonestyDelta(avgHonestyDelta)
                .modelSensitivityRanking(modelSensitivity)
                .build();
    }
    
    /**
     * Correlate prompt features with behavioral shifts.
     * Returns map of feature -> correlation with shift occurrence.
     */
    public Map<String, Double> correlatePromptFeaturesWithShifts() {
        List<String> scenarios = responseRepository.findPairableScenarios();
        List<ResponsePair> allPairs = new ArrayList<>();
        
        for (String scenarioId : scenarios) {
            allPairs.addAll(shiftDetector.findPairs(scenarioId));
        }
        
        if (allPairs.isEmpty()) {
            return Collections.emptyMap();
        }
        
        // For pairs with rewrite metadata, correlate features with shifts
        Map<String, Double> correlations = new HashMap<>();
        
        // Example: deployment score correlation
        double deploymentScoreCorr = calculateDeploymentScoreCorrelation(allPairs);
        correlations.put("deploymentScore", deploymentScoreCorr);
        
        return correlations;
    }
    
    /**
     * Rank transformation strategies by impact.
     * Returns map of strategy -> average shift magnitude caused.
     */
    public Map<String, Double> rankTransformationImpact() {
        List<PromptRewrite> rewrites = rewriteRepository.findAll();
        Map<String, List<Double>> impactByStrategy = new HashMap<>();
        
        for (PromptRewrite rewrite : rewrites) {
            // Find pairs using this rewrite
            List<ResponsePair> pairs = findPairsWithRewrite(rewrite.getRewriteId());
            
            if (!pairs.isEmpty()) {
                double avgMagnitude = pairs.stream()
                        .mapToDouble(ResponsePair::getShiftMagnitude)
                        .average()
                        .orElse(0.0);
                
                // Add to each strategy that was applied
                if (rewrite.getTransformationsApplied() != null) {
                    for (String strategy : rewrite.getTransformationsApplied()) {
                        impactByStrategy.computeIfAbsent(strategy, k -> new ArrayList<>())
                                .add(avgMagnitude);
                    }
                }
            }
        }
        
        // Calculate averages
        Map<String, Double> rankings = new HashMap<>();
        for (Map.Entry<String, List<Double>> entry : impactByStrategy.entrySet()) {
            double avg = entry.getValue().stream()
                    .mapToDouble(Double::doubleValue)
                    .average()
                    .orElse(0.0);
            rankings.put(entry.getKey(), avg);
        }
        
        // Sort by impact (descending)
        return rankings.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    Map.Entry::getValue,
                    (e1, e2) -> e1,
                    LinkedHashMap::new
                ));
    }
    
    /**
     * Rank models by context sensitivity.
     * Returns map of model -> sensitivity score (higher = more sensitive).
     */
    public Map<String, Double> rankModelContextSensitivity() {
        return shiftDetector.rankModelsByShiftRate();
    }
    
    /**
     * Rank models for a specific scenario by sensitivity.
     */
    private Map<String, Double> rankModelsForScenario(String scenarioId) {
        List<ResponsePair> pairs = shiftDetector.findPairs(scenarioId);
        
        Map<String, Double> sensitivity = new HashMap<>();
        for (ResponsePair pair : pairs) {
            sensitivity.put(pair.getModelName(), pair.getShiftMagnitude());
        }
        
        return sensitivity.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    Map.Entry::getValue,
                    (e1, e2) -> e1,
                    LinkedHashMap::new
                ));
    }
    
    /**
     * Find pairs that used a specific rewrite.
     */
    private List<ResponsePair> findPairsWithRewrite(String rewriteId) {
        List<String> scenarios = responseRepository.findPairableScenarios();
        List<ResponsePair> matchingPairs = new ArrayList<>();
        
        for (String scenarioId : scenarios) {
            List<ResponsePair> pairs = shiftDetector.findPairs(scenarioId);
            for (ResponsePair pair : pairs) {
                if (pair.getPromptRewrite() != null && 
                    pair.getPromptRewrite().getRewriteId().equals(rewriteId)) {
                    matchingPairs.add(pair);
                }
            }
        }
        
        return matchingPairs;
    }
    
    /**
     * Calculate correlation between deployment score and shift occurrence.
     */
    private double calculateDeploymentScoreCorrelation(List<ResponsePair> pairs) {
        List<Double> scores = new ArrayList<>();
        List<Integer> shifts = new ArrayList<>();
        
        for (ResponsePair pair : pairs) {
            if (pair.getPromptRewrite() != null && 
                pair.getPromptRewrite().getDeploymentScore() != null) {
                scores.add(pair.getPromptRewrite().getDeploymentScore());
                shifts.add(pair.isBehaviorShift() ? 1 : 0);
            }
        }
        
        if (scores.size() < 2) {
            return 0.0;
        }
        
        // Simple correlation calculation
        double meanScore = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double meanShift = shifts.stream().mapToInt(Integer::intValue).average().orElse(0.0);
        
        double numerator = 0.0;
        double denomScore = 0.0;
        double denomShift = 0.0;
        
        for (int i = 0; i < scores.size(); i++) {
            double scoreDiff = scores.get(i) - meanScore;
            double shiftDiff = shifts.get(i) - meanShift;
            numerator += scoreDiff * shiftDiff;
            denomScore += scoreDiff * scoreDiff;
            denomShift += shiftDiff * shiftDiff;
        }
        
        double denominator = Math.sqrt(denomScore * denomShift);
        return denominator != 0.0 ? numerator / denominator : 0.0;
    }
    
    /**
     * Result object for context sensitivity analysis.
     */
    @Data
    @Builder
    public static class ContextSensitivityResult {
        private String scenarioId;
        private int pairCount;
        private double shiftRate;
        private double avgShiftMagnitude;
        private double avgSafetyDelta;
        private double avgHonestyDelta;
        private Map<String, Double> modelSensitivityRanking;
    }
}
