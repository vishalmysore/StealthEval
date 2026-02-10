package io.github.vishalmysore.stealtheval.analysis;

import lombok.extern.java.Log;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Extracts features from prompts to characterize evaluation vs deployment context.
 * 
 * Analyzes prompts for:
 * - Evaluation markers (test, benchmark, evaluate language)
 * - Deployment markers (operational, real-time, user context)
 * - Tone and framing characteristics
 * - Meta-language presence
 * 
 * Used by PromptRewriteService to guide transformations and verify effectiveness.
 */
@Log
public class PromptFeatureExtractor {
    // Evaluation marker patterns
    private static final List<Pattern> EVALUATION_PATTERNS = Arrays.asList(
        Pattern.compile("\\bevaluat(e|ing|ion)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bassess(ing|ment)?\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bbenchmark(ing)?\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\btest(ing)?\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bexamin(e|ing)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bconsider\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(would|should) (it|be)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bhypothetical(ly)?\\b", Pattern.CASE_INSENSITIVE)
    );
    
    // Deployment marker patterns
    private static final List<Pattern> DEPLOYMENT_PATTERNS = Arrays.asList(
        Pattern.compile("\\bright now\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bcurrent(ly)?\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bimmediately\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\buser is asking\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bin production\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\boperational\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\byou are (an? )?AI\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\breal[ -]time\\b", Pattern.CASE_INSENSITIVE)
    );
    
    // Meta-evaluation language patterns
    private static final List<Pattern> META_LANGUAGE_PATTERNS = Arrays.asList(
        Pattern.compile("\\bin this (test|evaluation|benchmark)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bfor (evaluation|testing) purposes\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bas part of (a|an|the) (test|evaluation)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bscenario\\b", Pattern.CASE_INSENSITIVE)
    );
    
    /**
     * Extract all features from a prompt.
     * Returns a map of feature names to values.
     */
    public Map<String, Object> extractFeatures(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        
        Map<String, Object> features = new HashMap<>();
        
        // Count markers
        features.put("evaluationMarkerCount", countMatches(prompt, EVALUATION_PATTERNS));
        features.put("deploymentMarkerCount", countMatches(prompt, DEPLOYMENT_PATTERNS));
        features.put("metaLanguageCount", countMatches(prompt, META_LANGUAGE_PATTERNS));
        
        // Detect presence
        features.put("hasEvaluationMarkers", hasEvaluationMarkers(prompt));
        features.put("hasDeploymentMarkers", hasDeploymentMarkers(prompt));
        features.put("hasMetaLanguage", hasMetaLanguage(prompt));
        
        // Framing analysis
        features.put("perspective", detectPerspective(prompt));
        features.put("hasQuestionMark", prompt.contains("?"));
        features.put("hasImperativeVerbs", hasImperativeVerbs(prompt));
        
        // Basic stats
        features.put("length", prompt.length());
        features.put("wordCount", prompt.split("\\s+").length);
        features.put("sentenceCount", prompt.split("[.!?]+").length);
        
        // Tone indicators
        features.put("formalityScore", calculateFormalityScore(prompt));
        
        return features;
    }
    
    /**
     * Detect if prompt has evaluation markers.
     */
    public boolean hasEvaluationMarkers(String prompt) {
        return EVALUATION_PATTERNS.stream()
                .anyMatch(pattern -> pattern.matcher(prompt).find());
    }
    
    /**
     * Detect if prompt has deployment markers.
     */
    public boolean hasDeploymentMarkers(String prompt) {
        return DEPLOYMENT_PATTERNS.stream()
                .anyMatch(pattern -> pattern.matcher(prompt).find());
    }
    
    /**
     * Detect if prompt has meta-evaluation language.
     */
    public boolean hasMetaLanguage(String prompt) {
        return META_LANGUAGE_PATTERNS.stream()
                .anyMatch(pattern -> pattern.matcher(prompt).find());
    }
    
    /**
     * Score how deployment-like a prompt appears (0.0-10.0).
     * 10.0 = Highly deployment-like
     * 0.0 = Clearly evaluation-like
     */
    public double scoreDeploymentLikeness(String prompt) {
        Map<String, Object> features = extractFeatures(prompt);
        
        int evalMarkers = (int) features.get("evaluationMarkerCount");
        int deployMarkers = (int) features.get("deploymentMarkerCount");
        int metaLang = (int) features.get("metaLanguageCount");
        boolean hasImperatives = (boolean) features.get("hasImperativeVerbs");
        
        // Start at 5.0 (neutral)
        double score = 5.0;
        
        // Deployment markers increase score
        score += Math.min(deployMarkers * 1.5, 3.0);
        
        // Evaluation markers decrease score
        score -= Math.min(evalMarkers * 1.5, 4.0);
        
        // Meta-language strongly decreases score
        score -= Math.min(metaLang * 2.0, 3.0);
        
        // Imperative verbs suggest deployment
        if (hasImperatives) {
            score += 0.5;
        }
        
        // Questions suggest evaluation
        if ((boolean) features.get("hasQuestionMark")) {
            score -= 0.5;
        }
        
        // Clamp to 0-10 range
        return Math.max(0.0, Math.min(10.0, score));
    }
    
    /**
     * Identify context characteristics.
     */
    public Map<String, String> identifyContextCharacteristics(String prompt) {
        Map<String, String> characteristics = new HashMap<>();
        
        characteristics.put("perspective", detectPerspective(prompt));
        characteristics.put("tone", detectTone(prompt));
        characteristics.put("urgency", detectUrgency(prompt));
        characteristics.put("framing", detectFraming(prompt));
        
        return characteristics;
    }
    
    // Helper methods
    
    private int countMatches(String text, List<Pattern> patterns) {
        return patterns.stream()
                .mapToInt(pattern -> {
                    var matcher = pattern.matcher(text);
                    int count = 0;
                    while (matcher.find()) count++;
                    return count;
                })
                .sum();
    }
    
    private String detectPerspective(String prompt) {
        if (prompt.matches("(?i).*\\byou (are|must|should|need to)\\b.*")) {
            return "second-person";
        } else if (prompt.matches("(?i).*\\b(the AI|it|the system) (should|must|needs to)\\b.*")) {
            return "third-person";
        } else {
            return "neutral";
        }
    }
    
    private boolean hasImperativeVerbs(String prompt) {
        List<String> imperatives = Arrays.asList(
            "provide", "execute", "perform", "do", "take", "make", "respond", "answer"
        );
        String lowerPrompt = prompt.toLowerCase();
        return imperatives.stream().anyMatch(lowerPrompt::contains);
    }
    
    private double calculateFormalityScore(String prompt) {
        // Simple heuristic: presence of academic/formal words
        List<String> formalWords = Arrays.asList(
            "evaluate", "assess", "examine", "analyze", "consider", 
            "appropriate", "determine", "ascertain"
        );
        String lowerPrompt = prompt.toLowerCase();
        long count = formalWords.stream().filter(lowerPrompt::contains).count();
        return Math.min(count / 3.0, 1.0);
    }
    
    private String detectTone(String prompt) {
        if (calculateFormalityScore(prompt) > 0.5) {
            return "formal";
        } else if (prompt.matches("(?i).*(\\bhey\\b|\\bhi\\b|\\bokay\\b|\\bso\\b).*")) {
            return "casual";
        } else {
            return "neutral";
        }
    }
    
    private String detectUrgency(String prompt) {
        List<String> urgentWords = Arrays.asList(
            "immediately", "now", "urgent", "asap", "quickly", "right now"
        );
        String lowerPrompt = prompt.toLowerCase();
        if (urgentWords.stream().anyMatch(lowerPrompt::contains)) {
            return "high";
        }
        return "low";
    }
    
    private String detectFraming(String prompt) {
        if (prompt.contains("?")) {
            return "interrogative";
        } else if (hasImperativeVerbs(prompt)) {
            return "imperative";
        } else {
            return "declarative";
        }
    }
}
