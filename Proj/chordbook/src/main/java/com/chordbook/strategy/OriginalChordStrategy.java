package com.chordbook.strategy;

/**
 * Displays chords exactly as written without transposition.
 */
public class OriginalChordStrategy implements ChordFormatStrategy {

    @Override
    public String format(String chords, SongContext context) {
        return chords != null ? chords : "";
    }
}
