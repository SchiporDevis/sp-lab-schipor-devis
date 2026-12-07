package com.chordbook;

import com.chordbook.model.Instrument;
import com.chordbook.strategy.ChordFormatStrategy;
import com.chordbook.strategy.ChordTransposer;
import com.chordbook.strategy.GuitarCapoStrategy;
import com.chordbook.strategy.OriginalChordStrategy;
import com.chordbook.strategy.PianoVoicingStrategy;
import com.chordbook.strategy.SongContext;
import com.chordbook.strategy.TransposeChordStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChordFormatStrategyTest {

    @Test
    void originalStrategyReturnsChordsUnchanged() {
        ChordFormatStrategy strategy = new OriginalChordStrategy();
        String progression = "G | D/F# | Em7 | Cadd9";

        assertEquals(progression, strategy.format(progression, SongContext.empty()));
    }

    @Test
    void transposeStrategyHandlesSharpsFlatsSuffixesAndSlashChords() {
        SongContext ctx = new SongContext("G", 0, Instrument.GUITAR);

        ChordFormatStrategy upTwo = new TransposeChordStrategy(2);
        assertEquals("A | E/G# | F#m7 | Dadd9", upTwo.format("G | D/F# | Em7 | Cadd9", ctx));

        ChordFormatStrategy downThree = new TransposeChordStrategy(-3);
        assertEquals("G | Cm7 | Fmaj7 | C/E", downThree.format("Bb | Ebm7 | Abmaj7 | Eb/G", ctx));
    }

    @Test
    void guitarCapoStrategyTransposesDownByCapoFret() {
        // Explicit capo fret
        ChordFormatStrategy capo2 = new GuitarCapoStrategy(2);
        assertEquals("G | D | Em | C", capo2.format("A | E | F#m | D", SongContext.empty()));

        // Capo fret taken from SongContext
        SongContext songWithCapo3 = new SongContext("Bb", 3, Instrument.GUITAR);
        ChordFormatStrategy contextCapo = new GuitarCapoStrategy();
        assertEquals("G | D/F# | Em7 | C", contextCapo.format("Bb | F/A | Gm7 | Eb", songWithCapo3));
    }

    @Test
    void pianoVoicingStrategyAddsLeftHandBassNoteInRealKey() {
        ChordFormatStrategy piano = new PianoVoicingStrategy();
        SongContext ctx = new SongContext("G", 0, Instrument.PIANO);

        assertEquals(
                "G (LH: G) | D/F# (LH: F#) | Am7 (LH: A) | Cmaj7 (LH: C)",
                piano.format("G | D/F# | Am7 | Cmaj7", ctx)
        );
    }

    @Test
    void chordTransposerExtractsChordTokensCleanly() {
        List<String> chords = ChordTransposer.extractChords("G | D/F# | Em7 | Cadd9 | G");
        assertEquals(List.of("G", "D/F#", "Em7", "Cadd9", "G"), chords);
    }
}
