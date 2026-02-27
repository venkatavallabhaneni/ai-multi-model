package com.venkat.multimodel.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ModelVersionRequest {

    @NotBlank
    private String modelName;

    @NotBlank
    private String provider;

    @NotBlank
    private String version;

    private boolean active = true;
}
