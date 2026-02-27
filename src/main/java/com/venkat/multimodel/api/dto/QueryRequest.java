package com.venkat.multimodel.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QueryRequest {

    @NotBlank
    private String query;

    private String promptVersion = "v1";

    private String modelVersion = "default";
}
