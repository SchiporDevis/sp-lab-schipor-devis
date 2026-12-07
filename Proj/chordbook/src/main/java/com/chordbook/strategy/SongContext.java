package com.chordbook.strategy;

import com.chordbook.model.Instrument;
import com.chordbook.model.Song;

/**
 * Lightweight context passed to {@link ChordFormatStrategy} implementations.
 */
public class SongContext {

    private final String originalKey;
    private final int capoFret;
    private final Instrument instrument;

    public SongContext(String originalKey, int capoFret, Instrument instrument) {
        this.originalKey = originalKey;
        this.capoFret = Math.max(0, capoFret);
        this.instrument = instrument;
    }

    public static SongContext empty() {
        return new SongContext(null, 0, Instrument.BOTH);
    }

    public static SongContext fromSong(Song song) {
        if (song == null) {
            return empty();
        }
        int capo = song.getCapoFret() != null ? song.getCapoFret() : 0;
        return new SongContext(song.getOriginalKey(), capo, song.getInstrument());
    }

    public String getOriginalKey() {
        return originalKey;
    }

    public int getCapoFret() {
        return capoFret;
    }

    public Instrument getInstrument() {
        return instrument;
    }
}
