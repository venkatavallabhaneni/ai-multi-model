package com.venkat.multimodel.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RagService {

    private final LiteLlmGatewayService liteLlmGatewayService;
    private final MilvusService milvusService;

    public RagService(LiteLlmGatewayService liteLlmGatewayService, MilvusService milvusService) {
        this.liteLlmGatewayService = liteLlmGatewayService;
        this.milvusService = milvusService;
    }

    public IngestResult ingestFile(MultipartFile file, String documentId) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }
        String effectiveDocId = (documentId == null || documentId.isBlank()) ? UUID.randomUUID().toString() : documentId;
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        List<String> chunks = chunk(content, 900);

        int inserted = 0;
        for (int i = 0; i < chunks.size(); i++) {
            String chunk = chunks.get(i);
            String chunkId = effectiveDocId + "-" + i;
            List<Double> embedding = liteLlmGatewayService.embed(chunk);
            milvusService.insertChunk(effectiveDocId, chunkId, chunk, embedding);
            inserted++;
        }

        return new IngestResult(effectiveDocId, inserted);
    }

    public List<MilvusService.DocumentChunk> retrieveContext(String query, int topK) {
        List<Double> queryEmbedding = liteLlmGatewayService.embed(query);
        return milvusService.search(queryEmbedding, topK);
    }

    private List<String> chunk(String content, int chunkSize) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        int start = 0;
        while (start < content.length()) {
            int end = Math.min(content.length(), start + chunkSize);
            result.add(content.substring(start, end));
            start = end;
        }
        return result;
    }

    public record IngestResult(String documentId, int chunksInserted) {
    }
}
