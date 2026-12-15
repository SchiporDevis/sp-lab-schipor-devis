package com.chordbook.unit;

import com.chordbook.model.Instrument;
import com.chordbook.strategy.ChordFormatStrategy;
import com.chordbook.strategy.GuitarCapoStrategy;
import com.chordbook.strategy.OriginalChordStrategy;
import com.chordbook.strategy.PianoVoicingStrategy;
import com.chordbook.strategy.SongContext;
import com.chordbook.strategy.TransposeChordStrategy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChordStrategyUnitTest {

    @Test
    void originalStrategyKeepsChordsIntact() {
        ChordFormatStrategy strategy = new OriginalChordStrategy();
        String chords = "G | D/F# | Em7 | Cadd9";

        assertEquals(chords, strategy.format(chords, SongContext.empty()));
    }

    @Test
    void transposeStrategyHandlesUpDownFlatsSuffixesAndSlashChords() {
        SongContext ctx = new SongContext("G", 0, Instrument.GUITAR);

        ChordFormatStrategy upTwo = new TransposeChordStrategy(2);
        assertEquals("A | E/G# | F#m7 | Dadd9", upTwo.format("G | D/F# | Em7 | Cadd9", ctx));

        ChordFormatStrategy downThree = new TransposeChordStrategy(-3);
        assertEquals("G | Cm7 | Fmaj7 | C/E", downThree.format("Bb | Ebm7 | Abmaj7 | Eb/G", ctx));
    }

    @Test
    void guitarCapoStrategyComputesRelativeShapesFromExplicitOrContextCapo() {
        ChordFormatStrategy explicitCapo2 = new GuitarCapoStrategy(2);
        assertEquals("G | D | Em | C", explicitCapo2.format("A | E | F#m | D", SongContext.empty()));

        SongContext capo3Context = new SongContext("Bb", 3, Instrument.GUITAR);
        ChordFormatStrategy contextCapo = new GuitarCapoStrategy();
        assertEquals("G | D/F# | Em7 | C", contextCapo.format("Bb | F/A | Gm7 | Eb", capo3Context));
    }

    @Test
    void pianoVoicingStrategyAddsLeftHandBassNote() {
        ChordFormatStrategy piano = new PianoVoicingStrategy();
        SongContext ctx = new SongContext("C", 0, Instrument.PIANO);

        assertEquals(
                "C (LH: C) | G/B (LH: B) | Am7 (LH: A) | Fadd9 (LH: F)",
                piano.format("C | G/B | Am7 | Fadd9", ctx)
        );
    }
}
