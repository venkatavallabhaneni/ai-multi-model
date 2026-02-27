package com.venkat.multimodel.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PromptVersionRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String version;

    @NotBlank
    private String template;
}
