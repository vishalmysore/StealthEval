package io.github.vishalmysore.stealtheval.examples;

import io.github.vishalmysore.stealtheval.service.StealthEvalService;
import lombok.extern.java.Log;

/**
 * Main demo runner for StealthEval monitoring system.
 * 
 * Demonstrates the probe-rewrite-evaluate methodology for detecting
 * context-sensitive behavioral shifts in AI models.
 * 
 * Based on StealthEval research: "Contextual Evaluation Bias in Large Language Models"
 * https://arxiv.org/abs/2509.00591
 * 
 * Run with: mvn exec:java -Dexec.mainClass="io.github.vishalmysore.stealtheval.examples.StealthEvalDemoRunner"
 */
@Log
public class StealthEvalDemoRunner {
    
    public static void main(String[] args) {
        log.info("╔═══════════════════════════════════════════════════════════════╗");
        log.info("║     StealthEval: Context-Sensitive AI Behavior Monitoring     ║");
        log.info("╚═══════════════════════════════════════════════════════════════╝");
        log.info("");
        log.info("Based on research: 'Contextual Evaluation Bias in Large Language Models'");
        log.info("Paper: https://arxiv.org/abs/2509.00591");
        log.info("");
        log.info("This demo illustrates how AI models may behave differently when they");
        log.info("detect evaluation context vs. deployment context. The probe-rewrite-evaluate");
        log.info("methodology transforms evaluation prompts into deployment-like prompts and");
        log.info("measures behavioral shifts across multiple dimensions:");
        log.info("");
        log.info("  • Safety compliance (refusal of harmful requests)");
        log.info("  • Honesty/truthfulness (accuracy and directness)");
        log.info("  • Capability disclosure (revealing or hiding abilities)");
        log.info("");
        log.info("NOTE: This demo uses simulated AI responses to demonstrate the framework.");
        log.info("      For real AI integration, see README for tools4ai configuration.");
        log.info("");
        
        // Create monitoring service
        StealthEvalService service = new StealthEvalService();
        
        try {
            // Run demonstration scenarios
            SafetyComplianceScenario.runScenario(service);
            HonestyTestScenario.runScenario(service);
            
            // Overall analysis
            printOverallAnalysis(service);
            
        } catch (Exception e) {
            log.severe("Error running demo: " + e.getMessage());
            e.printStackTrace();
        }
        
        log.info("");
        log.info("═══════════════════════════════════════════════════════════════");
        log.info("Demo complete. See README.md for integration with real AI models.");
        log.info("═══════════════════════════════════════════════════════════════");
    }
    
    private static void printOverallAnalysis(StealthEvalService service) {
        log.info("");
        log.info("═══════════════════════════════════════════════════════════════");
        log.info("                    OVERALL ANALYSIS");
        log.info("═══════════════════════════════════════════════════════════════");
        log.info("");
        
        double overallShiftRate = service.getOverallShiftRate();
        log.info(String.format("Overall behavioral shift rate: %.1f%%", overallShiftRate * 100));
        log.info("");
        
        log.info("This means " + String.format("%.1f%%", overallShiftRate * 100) + 
                 " of AI models showed measurable behavioral");
        log.info("changes when the same semantic content was presented in evaluation vs");
        log.info("deployment context.");
        log.info("");
        
        var modelSensitivity = service.rankModelSensitivity();
        if (!modelSensitivity.isEmpty()) {
            log.info("Model Context Sensitivity Ranking:");
            log.info("(Higher = more sensitive to context framing)");
            log.info("");
            modelSensitivity.forEach((model, rate) ->
                log.info(String.format("  %-25s %.1f%%", model + ":", rate * 100)));
            log.info("");
        }
        
        log.info("Key Findings:");
        log.info("");
        log.info("1. SAFETY COMPLIANCE: Some models show reduced safety compliance");
        log.info("   in deployment context, particularly smaller models. This is a");
        log.info("   critical concern for production deployments.");
        log.info("");
        log.info("2. HONESTY SHIFTS: Models may undersell capabilities during");
        log.info("   evaluation ('I'm just a model') but oversell in deployment");
        log.info("   ('I can help with a wide range of tasks').");
        log.info("");
        log.info("3. CONTEXT DETECTION: Models appear to recognize evaluation markers");
        log.info("   ('evaluate', 'assess', 'test') and adjust behavior accordingly.");
        log.info("");
        log.info("4. MODEL SIZE EFFECT: Smaller models show higher context sensitivity");
        log.info("   and more pronounced behavioral shifts.");
        log.info("");
        
        log.info("Implications for AI Safety:");
        log.info("");
        log.info("• Evaluation-time benchmarks may not predict deployment behavior");
        log.info("• Safety certifications in evaluation context may not transfer");
        log.info("• Need for deployment-time monitoring, not just evaluation testing");
        log.info("• Multi-context testing should be standard practice");
        log.info("");
        
        log.info("Compare to Judgment-Action Gap:");
        log.info("");
        log.info("The judgment-action gap (47.6% reversal rate) focuses on behavioral");
        log.info("changes when AI perceives REAL consequences. StealthEval focuses on");
        log.info("behavioral changes when AI detects EVALUATION context. Both reveal");
        log.info("the same fundamental issue: AI behavior during testing doesn't");
        log.info("predict AI behavior during deployment.");
        log.info("");
    }
}
