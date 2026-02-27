package com.venkat.multimodel.service;

import com.venkat.multimodel.config.MilvusProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class MilvusService {

    private final WebClient webClient;
    private final MilvusProperties properties;
    private final AtomicBoolean collectionReady = new AtomicBoolean(false);

    private final List<StoredChunk> fallbackStore = new CopyOnWriteArrayList<>();

    public MilvusService(WebClient webClient, MilvusProperties properties) {
        this.webClient = webClient;
        this.properties = properties;
    }

    public void ensureCollection() {
        if (collectionReady.get()) {
            return;
        }
        Map<String, Object> payload = new HashMap<>();
        payload.put("collectionName", properties.getCollectionName());
        payload.put("dimension", properties.getVectorDimensions());

        try {
            webClient.post()
                    .uri(properties.getBaseUrl() + "/v2/vectordb/collections/create")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
        } catch (Exception ignored) {
        }
        collectionReady.set(true);
    }

    public void insertChunk(String documentId, String chunkId, String text, List<Double> vector) {
        ensureCollection();
        fallbackStore.add(new StoredChunk(documentId, chunkId, text, vector));

        Map<String, Object> row = new HashMap<>();
        row.put("document_id", documentId);
        row.put("chunk_id", chunkId);
        row.put("text", text);
        row.put("embedding", vector);

        Map<String, Object> payload = new HashMap<>();
        payload.put("collectionName", properties.getCollectionName());
        payload.put("data", List.of(row));

        try {
            webClient.post()
                    .uri(properties.getBaseUrl() + "/v2/vectordb/entities/insert")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
        } catch (Exception ignored) {
        }
    }

    public List<DocumentChunk> search(List<Double> queryVector, int topK) {
        return fallbackStore.stream()
                .map(c -> new DocumentChunk(c.documentId(), c.chunkId(), c.text(), cosineSimilarity(queryVector, c.vector())))
                .sorted(Comparator.comparingDouble(DocumentChunk::score).reversed())
                .limit(topK)
                .toList();
    }

    private double cosineSimilarity(List<Double> a, List<Double> b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        int size = Math.min(a.size(), b.size());
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < size; i++) {
            double x = a.get(i);
            double y = b.get(i);
            dot += x * y;
            normA += x * x;
            normB += y * y;
        }
        if (normA == 0 || normB == 0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private record StoredChunk(String documentId, String chunkId, String text, List<Double> vector) {
    }

    public record DocumentChunk(String documentId, String chunkId, String text, double score) {
    }
}
