package com.chordbook.controllers.dto;

import com.chordbook.model.Instrument;
import jakarta.validation.constraints.NotBlank;

public record CreateSongbookRequest(
        @NotBlank(message = "Songbook title is required")
        String title,
        String description,
        Instrument defaultInstrument
) {
}
