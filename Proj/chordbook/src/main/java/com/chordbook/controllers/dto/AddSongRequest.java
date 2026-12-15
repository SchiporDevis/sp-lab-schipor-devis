package com.chordbook.controllers.dto;

import com.chordbook.model.Instrument;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AddSongRequest(
        @NotBlank(message = "Song title is required")
        String title,
        String artist,
        String originalKey,
        @Min(value = 20, message = "BPM must be between 20 and 300")
        @Max(value = 300, message = "BPM must be between 20 and 300")
        Integer bpm,
        String timeSignature,
        @Min(value = 0, message = "capoFret must be between 0 and 12")
        @Max(value = 12, message = "capoFret must be between 0 and 12")
        Integer capoFret,
        Instrument instrument
) {
}
