package com.chordbook.controllers.dto;

import com.chordbook.model.Instrument;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AddLeafElementRequest(
        @NotBlank(message = "Leaf element type is required")
        String type,
        String chords,
        String lyricLine,
        String rhythmPattern,
        String chordName,
        String imageUrl,
        String fingeringNotation,
        Instrument instrument,
        String category,
        String content,
        @Min(value = 1, message = "bars must be at least 1")
        Integer bars,
        @Min(value = 20, message = "bpmOverride must be between 20 and 300")
        @Max(value = 300, message = "bpmOverride must be between 20 and 300")
        Integer bpmOverride,
        @Min(value = 0, message = "durationSeconds must be at least 0")
        Integer durationSeconds,
        @Pattern(
                regexp = "(?i)^(EASY|MEDIUM|HARD|[1-5])$",
                message = "difficulty must be EASY, MEDIUM, HARD, or between 1 and 5"
        )
        String difficulty
) {
}
