package com.chordbook.strategy;

/**
 * Strategy interface for formatting or transposing chord progressions.
 */
public interface ChordFormatStrategy {

    String format(String chords, SongContext context);
}
