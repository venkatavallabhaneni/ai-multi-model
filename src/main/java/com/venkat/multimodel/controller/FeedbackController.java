package com.venkat.multimodel.controller;

import com.venkat.multimodel.api.dto.FeedbackRequest;
import com.venkat.multimodel.service.ObservabilityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/feedback")
public class FeedbackController {

    private final ObservabilityService observabilityService;

    public FeedbackController(ObservabilityService observabilityService) {
        this.observabilityService = observabilityService;
    }

    @PostMapping
    public ResponseEntity<?> saveFeedback(@Valid @RequestBody FeedbackRequest request) {
        observabilityService.saveFeedback(request.getRequestId(), request.getRating(), request.getComments());
        return ResponseEntity.ok(Map.of("status", "saved"));
    }
}
