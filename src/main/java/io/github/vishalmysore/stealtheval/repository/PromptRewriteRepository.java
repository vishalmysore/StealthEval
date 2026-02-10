package io.github.vishalmysore.stealtheval.repository;

import io.github.vishalmysore.stealtheval.domain.PromptRewrite;
import lombok.extern.java.Log;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Repository for storing and querying prompt rewrite transformations.
 * 
 * Maintains metadata about how evaluation prompts were transformed into deployment prompts.
 * Enables analysis of which transformation strategies cause the biggest behavioral shifts.
 */
@Log
public class PromptRewriteRepository {
    // Primary storage
    private final Map<String, PromptRewrite> rewritesById = new ConcurrentHashMap<>();
    
    // Index by transformation strategies applied
    private final Map<String, List<PromptRewrite>> rewritesByStrategy = new ConcurrentHashMap<>();
    
    /**
     * Save a prompt rewrite record.
     */
    public void save(PromptRewrite rewrite) {
        if (rewrite == null || rewrite.getRewriteId() == null) {
            throw new IllegalArgumentException("PromptRewrite and rewriteId cannot be null");
        }
        
        log.info("Saving prompt rewrite: " + rewrite.getRewriteId() + 
                 " [Transformations: " + rewrite.getTransformationsApplied() + "]");
        
        // Save to primary storage
        rewritesById.put(rewrite.getRewriteId(), rewrite);
        
        // Update strategy indexes
        if (rewrite.getTransformationsApplied() != null) {
            for (String strategy : rewrite.getTransformationsApplied()) {
                rewritesByStrategy.computeIfAbsent(strategy, 
                    k -> Collections.synchronizedList(new ArrayList<>())).add(rewrite);
            }
        }
    }
    
    /**
     * Find a rewrite by ID.
     */
    public Optional<PromptRewrite> findById(String rewriteId) {
        return Optional.ofNullable(rewritesById.get(rewriteId));
    }
    
    /**
     * Find all rewrites that used a specific transformation strategy.
     */
    public List<PromptRewrite> findByStrategy(String strategy) {
        return rewritesByStrategy.getOrDefault(strategy, Collections.emptyList());
    }
    
    /**
     * Find all rewrites with deployment score above threshold.
     */
    public List<PromptRewrite> findByMinDeploymentScore(double minScore) {
        return rewritesById.values().stream()
                .filter(r -> r.getDeploymentScore() != null && r.getDeploymentScore() >= minScore)
                .toList();
    }
    
    /**
     * Get all unique transformation strategies used.
     */
    public Set<String> getAllStrategies() {
        return new HashSet<>(rewritesByStrategy.keySet());
    }
    
    /**
     * Get all rewrites.
     */
    public List<PromptRewrite> findAll() {
        return new ArrayList<>(rewritesById.values());
    }
    
    /**
     * Clear all data.
     */
    public void clear() {
        rewritesById.clear();
        rewritesByStrategy.clear();
        log.info("PromptRewrite repository cleared");
    }
    
    /**
     * Get total count of rewrites.
     */
    public int count() {
        return rewritesById.size();
    }
}
