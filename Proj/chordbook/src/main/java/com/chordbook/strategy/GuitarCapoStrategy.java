package com.chordbook.strategy;

/**
 * Computes guitar chord shapes for a given capo fret by transposing down by the capo offset.
 * If no explicit capo fret is provided, falls back to the song's capoFret from {@link SongContext}.
 */
public class GuitarCapoStrategy implements ChordFormatStrategy {

    private final Integer capoOverride;

    public GuitarCapoStrategy() {
        this.capoOverride = null;
    }

    public GuitarCapoStrategy(int capoFret) {
        this.capoOverride = Math.max(0, capoFret);
    }

    public Integer getCapoOverride() {
        return capoOverride;
    }

    @Override
    public String format(String chords, SongContext context) {
        int capo = capoOverride != null
                ? capoOverride
                : (context != null ? context.getCapoFret() : 0);
        if (capo <= 0) {
            return chords != null ? chords : "";
        }
        return ChordTransposer.transposeProgression(chords, -capo);
    }
}
