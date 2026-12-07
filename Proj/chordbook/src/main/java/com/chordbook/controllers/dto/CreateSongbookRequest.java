package com.chordbook.controllers.dto;

import com.chordbook.model.Instrument;

public record CreateSongbookRequest(
        String title,
        String description,
        Instrument defaultInstrument
) {
}
