package com.venkat.multimodel.controller;

import com.venkat.multimodel.api.dto.QueryRequest;
import com.venkat.multimodel.api.dto.QueryResponse;
import com.venkat.multimodel.service.QueryOrchestratorService;
import com.venkat.multimodel.service.RagService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/rag")
public class RagController {

    private final RagService ragService;
    private final QueryOrchestratorService queryOrchestratorService;

    public RagController(RagService ragService, QueryOrchestratorService queryOrchestratorService) {
        this.ragService = ragService;
        this.queryOrchestratorService = queryOrchestratorService;
    }

    @PostMapping(value = "/ingest", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> ingest(@RequestParam("file") MultipartFile file,
                                    @RequestParam(value = "documentId", required = false) String documentId) throws IOException {
        RagService.IngestResult result = ragService.ingestFile(file, documentId);
        return ResponseEntity.ok(Map.of(
                "documentId", result.documentId(),
                "chunksInserted", result.chunksInserted()
        ));
    }

    @PostMapping("/query")
    public ResponseEntity<QueryResponse> query(@Valid @RequestBody QueryRequest request) {
        return ResponseEntity.ok(queryOrchestratorService.runQuery(request));
    }
}
