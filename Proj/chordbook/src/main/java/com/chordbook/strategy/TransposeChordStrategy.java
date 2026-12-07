package com.chordbook.strategy;

/**
 * Transposes chord progressions by a given number of semitones (positive or negative).
 */
public class TransposeChordStrategy implements ChordFormatStrategy {

    private final int semitones;

    public TransposeChordStrategy(int semitones) {
        this.semitones = semitones;
    }

    public int getSemitones() {
        return semitones;
    }

    @Override
    public String format(String chords, SongContext context) {
        return ChordTransposer.transposeProgression(chords, semitones);
    }
}
