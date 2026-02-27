package com.venkat.multimodel.controller;

import com.venkat.multimodel.api.dto.ModelVersionRequest;
import com.venkat.multimodel.api.dto.PromptVersionRequest;
import com.venkat.multimodel.service.ObservabilityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/versions")
public class VersionTrackingController {

    private final ObservabilityService observabilityService;

    public VersionTrackingController(ObservabilityService observabilityService) {
        this.observabilityService = observabilityService;
    }

    @PostMapping("/prompt")
    public ResponseEntity<?> trackPrompt(@Valid @RequestBody PromptVersionRequest request) {
        observabilityService.trackPromptVersion(request.getName(), request.getVersion(), request.getTemplate());
        return ResponseEntity.ok(Map.of("status", "tracked"));
    }

    @PostMapping("/model")
    public ResponseEntity<?> trackModel(@Valid @RequestBody ModelVersionRequest request) {
        observabilityService.trackModelVersion(request.getModelName(), request.getProvider(), request.getVersion(), request.isActive());
        return ResponseEntity.ok(Map.of("status", "tracked"));
    }
}
