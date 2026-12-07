package com.chordbook;

import com.chordbook.model.ChordDiagram;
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
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisitorPatternTest {

    private TestFixture buildSampleSongbook() {
        Songbook songbook = new Songbook("Practice Setlist", "Acoustic & Piano", Instrument.BOTH);

        Song guitarSong = new Song("Wonderwall", "Oasis", "F#m", 87, "4/4", 2, Instrument.GUITAR);
        SongSection intro = new SongSection("Intro", 1);
        intro.add(new ChordProgression("F#m7 | A | E | B7sus4", "(Intro)", "D DU UDU", Instrument.GUITAR));
        ChordDiagramProxy proxy1 = new ChordDiagramProxy("F#m7", Instrument.GUITAR, "/img/fsharpm7.svg", "242222");
        intro.add(proxy1);
        intro.add(new EarNote("Capo cue", "Capo on 2nd fret for Em7-G-D-A7sus4 shapes"));
        intro.add(new TimingBlock(4, null, 11, "EASY"));

        SongSection chorus = new SongSection("Chorus", 2);
        chorus.add(new ChordProgression("D | E | F#m7 | A", "And after all...", "D D UUD", Instrument.GUITAR));
        chorus.add(new TimingBlock(4, null, 12, "MEDIUM"));

        guitarSong.add(intro);
        guitarSong.add(chorus);

        Song pianoSong = new Song("Let It Be", "The Beatles", "C", 73, "4/4", 0, Instrument.PIANO);
        SongSection verse = new SongSection("Verse", 2);
        verse.add(new ChordProgression("C | G | Am | F", "When I find myself...", "Quarter notes", Instrument.PIANO));
        ChordDiagramProxy proxy2 = new ChordDiagramProxy("C", Instrument.PIANO, "/img/piano-C.svg", "C4-E4-G4");
        verse.add(proxy2);
        verse.add(new ChordDiagram("Am", Instrument.PIANO, "/img/piano-Am.svg", "A3-C4-E4"));
        verse.add(new TimingBlock(4, null, 13, "EASY"));

        // Nested sub-section to verify cumulative repeatCount multiplication (2 * 2 = 4)
        SongSection turnaround = new SongSection("Turnaround", 2);
        turnaround.add(new ChordProgression("F | C", "(Walkdown)", "Eighth notes", Instrument.PIANO));
        turnaround.add(new TimingBlock(2, null, 6, "MEDIUM"));
        verse.add(turnaround);

        pianoSong.add(verse);

        songbook.add(guitarSong);
        songbook.add(pianoSong);

        return new TestFixture(songbook, guitarSong, chorus, pianoSong, proxy1, proxy2);
    }

    @Test
    void summaryVisitorComputesStatsWithRepeatMultiplierWithoutLoadingProxies() {
        TestFixture fixture = buildSampleSongbook();

        assertFalse(fixture.proxy1.isLoaded());
        assertFalse(fixture.proxy2.isLoaded());

        SongbookSummaryVisitor visitor = new SongbookSummaryVisitor();
        fixture.songbook.accept(visitor);
        SummaryDto summary = visitor.getSummary();

        // <summary> must NOT trigger lazy-load on ChordDiagramProxy
        assertFalse(fixture.proxy1.isLoaded());
        assertFalse(fixture.proxy2.isLoaded());

        assertEquals("SONGBOOK", summary.getTargetType());
        assertEquals("Practice Setlist", summary.getTargetTitle());
        assertEquals(2, summary.getTotalSongs());
        assertEquals(4, summary.getTotalSections()); // Intro, Chorus, Verse, Turnaround

        // Bars: Intro(4*1) + Chorus(4*2) + Verse(4*2) + Turnaround(2*2*2) = 4 + 8 + 8 + 8 = 28
        assertEquals(28, summary.getTotalBars());
        // Duration: Intro(11*1) + Chorus(12*2) + Verse(13*2) + Turnaround(6*2*2) = 11 + 24 + 26 + 24 = 85s -> 01:25
        assertEquals(85, summary.getTotalDurationSeconds());
        assertEquals("01:25", summary.getFormattedDuration());

        // Element counts
        Map<String, Integer> counts = summary.getElementCounts();
        assertEquals(4, counts.get("CHORD_PROGRESSION"));
        assertEquals(2, counts.get("CHORD_DIAGRAM_PROXY"));
        assertEquals(1, counts.get("CHORD_DIAGRAM"));
        assertEquals(1, counts.get("EAR_NOTE"));
        assertEquals(4, counts.get("TIMING_BLOCK"));
        assertEquals(12, summary.getTotalElements());

        // Chords & frequencies
        assertEquals(2, summary.getChordFrequency().get("F#m7"));
        assertEquals(2, summary.getChordFrequency().get("A"));
        assertEquals(2, summary.getChordFrequency().get("E"));
        assertEquals(2, summary.getChordFrequency().get("C"));
        assertEquals(2, summary.getChordFrequency().get("F"));
        assertTrue(summary.getUniqueChords().containsAll(List.of("F#m7", "A", "E", "B7sus4", "D", "C", "G", "Am", "F")));

        // Average BPM: (87 + 73) / 2 = 80.0; keys: F#m, C
        assertEquals(80.0, summary.getAverageBpm());
        assertEquals(List.of("F#m", "C"), summary.getKeysUsed());
    }

    @Test
    void renderTreeVisitorAppliesStrategyAndTriggersLazyProxyLoading() throws Exception {
        TestFixture fixture = buildSampleSongbook();
        assertFalse(fixture.proxy1.isLoaded());

        // Use GuitarCapoStrategy reading capoFret (2) from SongContext
        RenderTreeVisitor visitor = new RenderTreeVisitor(new GuitarCapoStrategy());
        fixture.guitarSong.accept(visitor);
        RenderNodeDto renderedSong = visitor.getResult();

        // <view> MUST trigger lazy loading on proxies inside the visited subtree
        assertTrue(fixture.proxy1.isLoaded());
        assertFalse(fixture.proxy2.isLoaded()); // pianoSong was not visited

        assertEquals("SONG", renderedSong.getType());
        assertEquals("Wonderwall", renderedSong.getTitle());
        assertEquals(2, renderedSong.getChildren().size());

        RenderNodeDto introDto = renderedSong.getChildren().get(0);
        assertEquals("Intro", introDto.getTitle());

        RenderNodeDto progressionDto = introDto.getChildren().get(0);
        assertEquals("F#m7 | A | E | B7sus4", progressionDto.getMetadata().get("originalChords"));
        assertEquals("Em7 | G | D | A7sus4", progressionDto.getMetadata().get("formattedChords"));

        RenderNodeDto diagramProxyDto = introDto.getChildren().get(1);
        assertEquals(true, diagramProxyDto.getMetadata().get("loaded"));
        assertNotNull(diagramProxyDto.getMetadata().get("imageContent"));
        assertTrue(diagramProxyDto.getMetadata().get("imageContent").toString().contains("data-chord=\"F#m7\""));

        // Verify DTO serializes cleanly to JSON
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(renderedSong);
        assertTrue(json.contains("\"formattedChords\":\"Em7 | G | D | A7sus4\""));
        assertTrue(json.contains("\"loaded\":true"));
    }

    @Test
    void visitorsWorkOnStandaloneSectionSubtree() {
        TestFixture fixture = buildSampleSongbook();

        // RenderTreeVisitor on a single section with TransposeChordStrategy (+2)
        RenderTreeVisitor renderVisitor = new RenderTreeVisitor(new TransposeChordStrategy(2));
        fixture.guitarChorus.accept(renderVisitor);
        RenderNodeDto sectionDto = renderVisitor.getResult();

        assertEquals("SONG_SECTION", sectionDto.getType());
        assertEquals("Chorus", sectionDto.getTitle());
        RenderNodeDto progressionDto = sectionDto.getChildren().get(0);
        assertEquals("E | F# | G#m7 | B", progressionDto.getMetadata().get("formattedChords"));

        // SongbookSummaryVisitor on a single section with repeatCount = 2
        SongbookSummaryVisitor summaryVisitor = new SongbookSummaryVisitor();
        fixture.guitarChorus.accept(summaryVisitor);
        SummaryDto summary = summaryVisitor.getSummary();

        assertEquals("SONG_SECTION", summary.getTargetType());
        assertEquals("Chorus", summary.getTargetTitle());
        assertEquals(1, summary.getTotalSections());
        assertEquals(8, summary.getTotalBars());
        assertEquals(24, summary.getTotalDurationSeconds());
        assertEquals("00:24", summary.getFormattedDuration());
        assertEquals(87.0, summary.getAverageBpm());
        assertEquals(List.of("F#m"), summary.getKeysUsed());
    }

    @Test
    void renderTreeVisitorSupportsPianoVoicingStrategy() {
        TestFixture fixture = buildSampleSongbook();

        RenderTreeVisitor visitor = new RenderTreeVisitor(new PianoVoicingStrategy());
        fixture.pianoSong.accept(visitor);
        RenderNodeDto pianoDto = visitor.getResult();

        RenderNodeDto verseDto = pianoDto.getChildren().get(0);
        RenderNodeDto progressionDto = verseDto.getChildren().get(0);
        assertEquals(
                "C (LH: C) | G (LH: G) | Am (LH: A) | F (LH: F)",
                progressionDto.getMetadata().get("formattedChords")
        );
        assertTrue(fixture.proxy2.isLoaded());
    }

    private record TestFixture(
            Songbook songbook,
            Song guitarSong,
            SongSection guitarChorus,
            Song pianoSong,
            ChordDiagramProxy proxy1,
            ChordDiagramProxy proxy2
    ) {
    }
}
