package com.chordbook.controllers.dto;

import com.chordbook.model.Instrument;

public record AddSongRequest(
        String title,
        String artist,
        String originalKey,
        Integer bpm,
        String timeSignature,
        Integer capoFret,
        Instrument instrument
) {
}
