package com.venkat.multimodel.service;

import com.venkat.multimodel.domain.*;
import com.venkat.multimodel.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class ObservabilityService {

    private final RequestMetricRepository requestMetricRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserFeedbackRepository userFeedbackRepository;
    private final PromptVersionRepository promptVersionRepository;
    private final ModelVersionRepository modelVersionRepository;

    public ObservabilityService(RequestMetricRepository requestMetricRepository,
                                AuditLogRepository auditLogRepository,
                                UserFeedbackRepository userFeedbackRepository,
                                PromptVersionRepository promptVersionRepository,
                                ModelVersionRepository modelVersionRepository) {
        this.requestMetricRepository = requestMetricRepository;
        this.auditLogRepository = auditLogRepository;
        this.userFeedbackRepository = userFeedbackRepository;
        this.promptVersionRepository = promptVersionRepository;
        this.modelVersionRepository = modelVersionRepository;
    }

    @Transactional
    public void saveRequestMetric(String requestId,
                                  String promptVersion,
                                  String model,
                                  String modelVersion,
                                  int inputTokens,
                                  int outputTokens,
                                  int totalTokens,
                                  BigDecimal costUsd,
                                  String status) {
        RequestMetricEntity metric = new RequestMetricEntity();
        metric.setRequestId(requestId);
        metric.setPromptVersion(promptVersion);
        metric.setModelName(model);
        metric.setModelVersion(modelVersion);
        metric.setInputTokens(inputTokens);
        metric.setOutputTokens(outputTokens);
        metric.setTotalTokens(totalTokens);
        metric.setCostUsd(costUsd);
        metric.setStatus(status);
        requestMetricRepository.save(metric);
    }

    @Transactional
    public void saveAudit(String requestId, String eventType, String message) {
        AuditLogEntity log = new AuditLogEntity();
        log.setRequestId(requestId);
        log.setEventType(eventType);
        log.setMessage(message);
        auditLogRepository.save(log);
    }

    @Transactional
    public void saveFeedback(String requestId, int rating, String comments) {
        UserFeedbackEntity feedback = new UserFeedbackEntity();
        feedback.setRequestId(requestId);
        feedback.setRating(rating);
        feedback.setComments(comments);
        userFeedbackRepository.save(feedback);
    }

    @Transactional
    public void trackPromptVersion(String name, String version, String template) {
        PromptVersionEntity entity = new PromptVersionEntity();
        entity.setName(name);
        entity.setVersion(version);
        entity.setTemplate(template);
        promptVersionRepository.save(entity);
    }

    @Transactional
    public void trackModelVersion(String modelName, String provider, String version, boolean active) {
        ModelVersionEntity entity = new ModelVersionEntity();
        entity.setModelName(modelName);
        entity.setProvider(provider);
        entity.setVersion(version);
        entity.setActive(active);
        modelVersionRepository.save(entity);
    }
}
