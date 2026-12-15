package com.chordbook.unit;

import com.chordbook.model.ChordDiagramProxy;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.EarNote;
import com.chordbook.model.Instrument;
import com.chordbook.model.Song;
import com.chordbook.model.SongSection;
import com.chordbook.model.Songbook;
import com.chordbook.model.TimingBlock;
import com.chordbook.strategy.GuitarCapoStrategy;
import com.chordbook.strategy.PianoVoicingStrategy;
import com.chordbook.strategy.TransposeChordStrategy;
import com.chordbook.visitor.RenderNodeDto;
import com.chordbook.visitor.RenderTreeVisitor;
import com.chordbook.visitor.SongbookSummaryVisitor;
import com.chordbook.visitor.SummaryDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisitorUnitTest {

    private Fixture createFixture() {
        Songbook songbook = new Songbook("Unit Test Book", "Guitar & Piano", Instrument.BOTH);

        Song song1 = new Song("Acoustic Song", "Artist A", "A", 100, "4/4", 2, Instrument.GUITAR);
        SongSection verse = new SongSection("Verse", 2);
        verse.add(new ChordProgression("A | E | F#m | D", "Lyrics", "D DU UDU", Instrument.GUITAR));
        ChordDiagramProxy guitarProxy = new ChordDiagramProxy("A", Instrument.GUITAR, "/img/a.svg", "x02220");
        verse.add(guitarProxy);
        verse.add(new EarNote("Dynamics", "Keep steady rhythm"));
        verse.add(new TimingBlock(4, null, 15, "EASY"));
        song1.add(verse);

        Song song2 = new Song("Piano Ballad", "Artist B", "C", 80, "4/4", 0, Instrument.PIANO);
        SongSection chorus = new SongSection("Chorus", 3);
        chorus.add(new ChordProgression("C | G | Am | D", "Piano line", "Arpeggio", Instrument.PIANO));
        ChordDiagramProxy pianoProxy = new ChordDiagramProxy("C", Instrument.PIANO, "/img/c.svg", "C4-E4-G4");
        chorus.add(pianoProxy);
        chorus.add(new TimingBlock(4, null, 12, "MEDIUM"));
        song2.add(chorus);

        songbook.add(song1);
        songbook.add(song2);

        return new Fixture(songbook, song1, song2, guitarProxy, pianoProxy);
    }

    @Test
    void renderTreeVisitorAppliesStrategiesAndTriggersProxyLoading() {
        Fixture fixture = createFixture();
        assertFalse(fixture.guitarProxy.isLoaded());
        assertFalse(fixture.pianoProxy.isLoaded());

        // GuitarCapoStrategy reads capoFret = 2 from song1 -> A|E|F#m|D becomes G|D|Em|C
        RenderTreeVisitor capoVisitor = new RenderTreeVisitor(new GuitarCapoStrategy());
        fixture.song1.accept(capoVisitor);
        RenderNodeDto song1Rendered = capoVisitor.getResult();

        assertTrue(fixture.guitarProxy.isLoaded());
        assertFalse(fixture.pianoProxy.isLoaded());

        RenderNodeDto verseDto = song1Rendered.getChildren().get(0);
        assertEquals("G | D | Em | C", verseDto.getChildren().get(0).getMetadata().get("formattedChords"));
        assertEquals(true, verseDto.getChildren().get(1).getMetadata().get("loaded"));
        assertNotNull(verseDto.getChildren().get(1).getMetadata().get("imageContent"));

        // TransposeChordStrategy (+2) on song2 -> C|G|Am|D becomes D|A|Bm|E
        RenderTreeVisitor transposeVisitor = new RenderTreeVisitor(new TransposeChordStrategy(2));
        fixture.song2.accept(transposeVisitor);
        RenderNodeDto chorusTransposed = transposeVisitor.getResult().getChildren().get(0);
        assertEquals("D | A | Bm | E", chorusTransposed.getChildren().get(0).getMetadata().get("formattedChords"));
        assertTrue(fixture.pianoProxy.isLoaded());

        // PianoVoicingStrategy on song2
        RenderTreeVisitor pianoVisitor = new RenderTreeVisitor(new PianoVoicingStrategy());
        fixture.song2.accept(pianoVisitor);
        RenderNodeDto chorusPiano = pianoVisitor.getResult().getChildren().get(0);
        assertEquals(
                "C (LH: C) | G (LH: G) | Am (LH: A) | D (LH: D)",
                chorusPiano.getChildren().get(0).getMetadata().get("formattedChords")
        );
    }

    @Test
    void summaryVisitorAggregatesStatsWithRepeatCountAndNeverLoadsProxies() {
        Fixture fixture = createFixture();
        assertFalse(fixture.guitarProxy.isLoaded());
        assertFalse(fixture.pianoProxy.isLoaded());

        SongbookSummaryVisitor summaryVisitor = new SongbookSummaryVisitor();
        fixture.songbook.accept(summaryVisitor);
        SummaryDto summary = summaryVisitor.getSummary();

        // <summary> must NOT trigger lazy loading
        assertFalse(fixture.guitarProxy.isLoaded());
        assertFalse(fixture.pianoProxy.isLoaded());

        assertEquals("SONGBOOK", summary.getTargetType());
        assertEquals(2, summary.getTotalSongs());
        assertEquals(2, summary.getTotalSections());
        assertEquals(7, summary.getTotalElements());

        // Bars: 4*2 + 4*3 = 20; Duration: 15*2 + 12*3 = 66s -> 01:06
        assertEquals(20, summary.getTotalBars());
        assertEquals(66, summary.getTotalDurationSeconds());
        assertEquals("01:06", summary.getFormattedDuration());

        // Chords & frequency (D appears in both songs)
        assertEquals(2, summary.getChordFrequency().get("D"));
        assertEquals(1, summary.getChordFrequency().get("F#m"));
        assertTrue(summary.getUniqueChords().containsAll(List.of("A", "E", "F#m", "D", "C", "G", "Am")));

        // Average BPM: (100 + 80) / 2 = 90.0
        assertEquals(90.0, summary.getAverageBpm());
    }

    private record Fixture(
            Songbook songbook,
            Song song1,
            Song song2,
            ChordDiagramProxy guitarProxy,
            ChordDiagramProxy pianoProxy
    ) {
    }
}
