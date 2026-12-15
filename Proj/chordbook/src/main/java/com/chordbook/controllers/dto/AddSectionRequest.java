package com.chordbook.controllers.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AddSectionRequest(
        @NotBlank(message = "Section name is required")
        String name,
        @Min(value = 1, message = "repeatCount must be at least 1")
        Integer repeatCount
) {
}
