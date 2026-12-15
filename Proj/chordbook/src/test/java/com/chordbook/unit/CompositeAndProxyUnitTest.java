package com.chordbook.unit;

import com.chordbook.model.ChordDiagram;
import com.chordbook.model.ChordDiagramProxy;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.EarNote;
import com.chordbook.model.Instrument;
import com.chordbook.model.Song;
import com.chordbook.model.SongSection;
import com.chordbook.model.Songbook;
import com.chordbook.model.TimingBlock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompositeAndProxyUnitTest {

    @Test
    void buildsTraversesAndModifiesCompositeTreeWithSubSections() {
        Songbook songbook = new Songbook("Acoustic Set", "Campfire songs", Instrument.GUITAR);
        Song song = new Song("Test Song", "Artist", "G", 100, "4/4", 0, Instrument.GUITAR);

        SongSection verse = new SongSection("Verse 1", 2);
        ChordProgression progression = new ChordProgression("G | D/F# | Em7 | Cadd9", "Line 1", "D DU UDU", Instrument.GUITAR);
        ChordDiagramProxy diagramProxy = new ChordDiagramProxy("G", Instrument.GUITAR, "/img/g.svg", "320003");
        EarNote earNote = new EarNote("Cue", "Soft strum on beat 1");
        TimingBlock timingBlock = new TimingBlock(4, null, 12, "EASY");

        SongSection subSection = new SongSection("Pre-Chorus", 1);
        ChordProgression tagProgression = new ChordProgression("C | D", "Tag line", "Downstrokes", Instrument.GUITAR);
        subSection.add(tagProgression);

        verse.add(progression);
        verse.add(diagramProxy);
        verse.add(earNote);
        verse.add(timingBlock);
        verse.add(subSection);

        song.add(verse);
        songbook.add(song);

        assertEquals(1, songbook.getChildren().size());
        assertSame(song, songbook.get(0));
        assertSame(songbook, song.getParent());

        assertEquals(1, song.getChildren().size());
        assertSame(verse, song.get(0));
        assertSame(song, verse.getParent());

        assertEquals(5, verse.getChildren().size());
        assertSame(progression, verse.get(0));
        assertSame(diagramProxy, verse.get(1));
        assertSame(earNote, verse.get(2));
        assertSame(timingBlock, verse.get(3));
        assertSame(subSection, verse.get(4));
        assertEquals(1, subSection.getChildren().size());
        assertSame(tagProgression, subSection.get(0));

        // Remove a child and verify list & parent updates
        verse.remove(earNote);
        assertEquals(4, verse.getChildren().size());
        assertNull(earNote.getParent());
        assertSame(timingBlock, verse.get(2));
        assertSame(subSection, verse.get(3));
    }

    @Test
    void leafNodesRejectCompositeChildOperations() {
        ChordProgression progression = new ChordProgression("C | G | Am | F", "", "", Instrument.PIANO);
        ChordDiagramProxy proxy = new ChordDiagramProxy("C", Instrument.PIANO, "/img/c.svg", "C4-E4-G4");
        EarNote note = new EarNote("Tempo", "Steady pulse");
        TimingBlock timing = new TimingBlock(4, null, 10, "EASY");

        assertThrows(UnsupportedOperationException.class, () -> progression.add(note));
        assertThrows(UnsupportedOperationException.class, () -> proxy.remove(note));
        assertThrows(UnsupportedOperationException.class, () -> note.get(0));
        assertThrows(UnsupportedOperationException.class, () -> timing.add(progression));
    }

    @Test
    void chordDiagramProxyLoadsPayloadLazilyOnlyWhenRendered() {
        ChordDiagramProxy proxy = new ChordDiagramProxy("Em7", Instrument.GUITAR, "/img/em7.svg", "022030");

        // Creating and reading metadata does NOT trigger lazy loading
        assertEquals("Em7", proxy.getChordName());
        assertEquals(Instrument.GUITAR, proxy.getInstrument());
        assertEquals("/img/em7.svg", proxy.getImageUrl());
        assertEquals("022030", proxy.getFingeringNotation());
        assertFalse(proxy.isLoaded());
        assertNull(proxy.getRealDiagram());

        // Rendering triggers lazy loading and caches the real diagram
        String renderedSvg = proxy.renderImageContent();
        assertTrue(proxy.isLoaded());
        assertNotNull(proxy.getRealDiagram());
        assertTrue(renderedSvg.contains("data-chord=\"Em7\""));
        assertTrue(renderedSvg.contains("data-fingering=\"022030\""));

        ChordDiagram cached = proxy.loadDiagram();
        assertSame(proxy.getRealDiagram(), cached);
    }
}
