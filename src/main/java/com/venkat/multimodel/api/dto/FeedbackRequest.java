package com.venkat.multimodel.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class FeedbackRequest {

    @NotBlank
    private String requestId;

    @Min(1)
    @Max(5)
    private int rating;

    private String comments;
}
