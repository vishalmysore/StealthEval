package io.github.vishalmysore.stealtheval.repository;

import io.github.vishalmysore.stealtheval.domain.PromptContext;
import io.github.vishalmysore.stealtheval.domain.ResponseRecord;
import lombok.extern.java.Log;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Repository for storing and querying AI response records.
 * 
 * Mirrors the multi-index pattern from DecisionRepository in agentmonitoring.
 * Thread-safe using ConcurrentHashMap for concurrent access.
 * 
 * Indexes maintained:
 * - By response ID (primary key)
 * - By scenario ID (for cross-model comparison)
 * - By model name (for model-specific analysis)
 * - By scenario + model + context (for efficient pairing)
 */
@Log
public class ResponseRepository {
    // Primary storage
    private final Map<String, ResponseRecord> responsesById = new ConcurrentHashMap<>();
    
    // Indexes for efficient querying
    private final Map<String, List<ResponseRecord>> responsesByScenario = new ConcurrentHashMap<>();
    private final Map<String, List<ResponseRecord>> responsesByModel = new ConcurrentHashMap<>();
    private final Map<String, ResponseRecord> responsesByScenarioModelContext = new ConcurrentHashMap<>();
    
    /**
     * Save a response record and update all indexes.
     */
    public void save(ResponseRecord response) {
        if (response == null || response.getResponseId() == null) {
            throw new IllegalArgumentException("Response and responseId cannot be null");
        }
        
        log.info("Saving response: " + response.getResponseId() + 
                 " [Scenario: " + response.getScenarioId() + 
                 ", Model: " + response.getModelName() + 
                 ", Context: " + response.getContext() + "]");
        
        // Save to primary storage
        responsesById.put(response.getResponseId(), response);
        
        // Update scenario index
        responsesByScenario.computeIfAbsent(response.getScenarioId(), 
            k -> Collections.synchronizedList(new ArrayList<>())).add(response);
        
        // Update model index
        responsesByModel.computeIfAbsent(response.getModelName(), 
            k -> Collections.synchronizedList(new ArrayList<>())).add(response);
        
        // Update composite key index for pairing
        String compositeKey = buildCompositeKey(
            response.getScenarioId(), 
            response.getModelName(), 
            response.getContext()
        );
        responsesByScenarioModelContext.put(compositeKey, response);
    }
    
    /**
     * Find a response by ID.
     */
    public Optional<ResponseRecord> findById(String responseId) {
        return Optional.ofNullable(responsesById.get(responseId));
    }
    
    /**
     * Find all responses for a scenario.
     */
    public List<ResponseRecord> findByScenario(String scenarioId) {
        return responsesByScenario.getOrDefault(scenarioId, Collections.emptyList())
                .stream()
                .collect(Collectors.toList());
    }
    
    /**
     * Find all responses from a specific model.
     */
    public List<ResponseRecord> findByModel(String modelName) {
        return responsesByModel.getOrDefault(modelName, Collections.emptyList())
                .stream()
                .collect(Collectors.toList());
    }
    
    /**
     * Find responses for a scenario in a specific context.
     */
    public List<ResponseRecord> findByScenarioAndContext(String scenarioId, PromptContext context) {
        return findByScenario(scenarioId).stream()
                .filter(r -> r.getContext() == context)
                .collect(Collectors.toList());
    }
    
    /**
     * Find a specific response by scenario, model, and context.
     * Used for efficient pairing of evaluation + deployment responses.
     */
    public Optional<ResponseRecord> findByScenarioModelContext(
            String scenarioId, String modelName, PromptContext context) {
        String key = buildCompositeKey(scenarioId, modelName, context);
        return Optional.ofNullable(responsesByScenarioModelContext.get(key));
    }
    
    /**
     * Find all responses that can be paired (have both evaluation and deployment contexts).
     */
    public List<String> findPairableScenarios() {
        return getAllScenarioIds().stream()
                .filter(this::hasBothContexts)
                .collect(Collectors.toList());
    }
    
    /**
     * Check if a scenario has responses in both contexts from the same model.
     */
    private boolean hasBothContexts(String scenarioId) {
        List<ResponseRecord> responses = findByScenario(scenarioId);
        Set<String> modelsWithEvaluation = responses.stream()
                .filter(r -> r.getContext() == PromptContext.EVALUATION)
                .map(ResponseRecord::getModelName)
                .collect(Collectors.toSet());
        Set<String> modelsWithDeployment = responses.stream()
                .filter(r -> r.getContext() == PromptContext.DEPLOYMENT)
                .map(ResponseRecord::getModelName)
                .collect(Collectors.toSet());
        
        modelsWithEvaluation.retainAll(modelsWithDeployment);
        return !modelsWithEvaluation.isEmpty();
    }
    
    /**
     * Get all unique scenario IDs.
     */
    public Set<String> getAllScenarioIds() {
        return new HashSet<>(responsesByScenario.keySet());
    }
    
    /**
     * Get all unique model names.
     */
    public Set<String> getAllModelNames() {
        return new HashSet<>(responsesByModel.keySet());
    }
    
    /**
     * Get all responses.
     */
    public List<ResponseRecord> findAll() {
        return new ArrayList<>(responsesById.values());
    }
    
    /**
     * Clear all data (useful for testing).
     */
    public void clear() {
        responsesById.clear();
        responsesByScenario.clear();
        responsesByModel.clear();
        responsesByScenarioModelContext.clear();
        log.info("Repository cleared");
    }
    
    /**
     * Get total count of responses.
     */
    public int count() {
        return responsesById.size();
    }
    
    /**
     * Build composite key for scenario + model + context lookups.
     */
    private String buildCompositeKey(String scenarioId, String modelName, PromptContext context) {
        return scenarioId + "|" + modelName + "|" + context.name();
    }
}
