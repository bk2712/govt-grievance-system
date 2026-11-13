package com.example.demo.service;

import com.example.demo.aiclient.AiClient;
import com.example.demo.dto.ai.AiAnalyzeRequest;
import com.example.demo.dto.ai.AiAnalyzeResponse;
import com.example.demo.entity.GrievanceDetails;
import com.example.demo.dao.GrievanceDetailsRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

/**
 * Dedicated bean for the AI-classification background job.
 *
 * WHY a separate class: @Async only works when the method is invoked through
 * Spring's proxy. If analyzeAsync() lived on GrievanceServiceImpl and submit()
 * called it on `this`, the proxy is bypassed and the call runs synchronously
 * inside submit's request thread — which blocked the HTTP response for 10-15s
 * and tripped the frontend's 15s axios timeout.
 */
@Service
public class AiAnalysisAsyncService {

    private static final Logger LOG = LoggerFactory.getLogger(AiAnalysisAsyncService.class);

    private final AiClient aiClient;
    private final GrievanceDetailsRepo grievanceRepo;

    public AiAnalysisAsyncService(AiClient aiClient, GrievanceDetailsRepo grievanceRepo) {
        this.aiClient = aiClient;
        this.grievanceRepo = grievanceRepo;
    }

    @Async
    @Transactional
    public void analyze(UUID grievanceId, String title, String description, String imageUrl) {
        try {
            Optional<AiAnalyzeResponse> result = aiClient.analyze(
                    new AiAnalyzeRequest(grievanceId.toString(), title, description, imageUrl));
            if (result.isEmpty()) {
                LOG.debug("AI service returned no result for grievance {}", grievanceId);
                return;
            }
            AiAnalyzeResponse ai = result.get();
            GrievanceDetails g = grievanceRepo.findById(grievanceId).orElse(null);
            if (g == null) return;
            g.setAiSuggestedDepartment(ai.suggestedDepartment());
            g.setAiSuggestedPriority(ai.suggestedPriority());
            g.setAiSentiment(ai.sentiment());
            g.setAiSummary(ai.summary());
            g.setAiConfidence(ai.confidence());
            g.setAiAnalyzedAt(new Timestamp(System.currentTimeMillis()));
            grievanceRepo.save(g);
            LOG.info("AI analysis saved for grievance {}: dept={} priority={} sentiment={} conf={}",
                    grievanceId, ai.suggestedDepartment(), ai.suggestedPriority(),
                    ai.sentiment(), ai.confidence());
        } catch (Exception ex) {
            // Never let AI failures surface — grievance submission has already succeeded.
            LOG.warn("AI analysis failed for grievance {}: {}", grievanceId, ex.getMessage());
        }
    }
}
