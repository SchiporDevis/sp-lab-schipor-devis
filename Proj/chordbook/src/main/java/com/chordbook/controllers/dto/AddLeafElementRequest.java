package com.chordbook.controllers.dto;

import com.chordbook.model.Instrument;

public record AddLeafElementRequest(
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
        Integer bars,
        Integer bpmOverride,
        Integer durationSeconds,
        String difficulty
) {
}
