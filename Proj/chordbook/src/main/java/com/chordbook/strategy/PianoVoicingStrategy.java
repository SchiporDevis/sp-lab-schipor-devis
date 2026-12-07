package com.chordbook.strategy;

/**
 * Formats chords in sounding pitch with an explicit left-hand (LH) bass note for piano.
 */
public class PianoVoicingStrategy implements ChordFormatStrategy {

    @Override
    public String format(String chords, SongContext context) {
        return ChordTransposer.formatWithLeftHandBass(chords);
    }
}
