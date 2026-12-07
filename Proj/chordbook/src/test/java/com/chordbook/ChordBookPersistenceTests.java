package com.chordbook;

import com.chordbook.model.ChordDiagram;
import com.chordbook.model.ChordDiagramProxy;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.EarNote;
import com.chordbook.model.Instrument;
import com.chordbook.model.MusicElement;
import com.chordbook.model.Song;
import com.chordbook.model.SongSection;
import com.chordbook.model.Songbook;
import com.chordbook.model.TimingBlock;
import com.chordbook.persistence.CrudRepository;
import com.chordbook.persistence.MusicElementRepositoryAdapter;
import com.chordbook.persistence.SongbookRepositoryAdapter;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testchordbookdb;DB_CLOSE_DELAY=-1"
})
class ChordBookPersistenceTests {

    @Autowired
    private CrudRepository<Songbook, Long> songbookRepository;

    @Autowired
    private SongbookRepositoryAdapter songbookRepositoryAdapter;

    @Autowired
    private MusicElementRepositoryAdapter musicElementRepositoryAdapter;

    @Autowired
    private EntityManager entityManager;

    @Test
    @Transactional
    void dataInitializerSeedsDemoSongbook() {
        assertNotNull(songbookRepositoryAdapter);
        assertNotNull(musicElementRepositoryAdapter);

        List<Songbook> songbooks = songbookRepository.findAll();
        assertFalse(songbooks.isEmpty());

        Songbook demo = songbooks.get(0);
        assertEquals("Colinde Chill — Chitară & Pian", demo.getTitle());
        assertEquals(Instrument.BOTH, demo.getDefaultInstrument());
        assertEquals(3, demo.getChildren().size());

        Song firstSong = assertInstanceOf(Song.class, demo.get(0));
        Song secondSong = assertInstanceOf(Song.class, demo.get(1));
        Song thirdSong = assertInstanceOf(Song.class, demo.get(2));
        assertEquals("O, noapte preasfințită", firstSong.getTitle());
        assertEquals("6/8", firstSong.getTimeSignature());
        assertEquals(Instrument.PIANO, firstSong.getInstrument());

        assertEquals("Am plecat să colindăm (Domn, Domn să-nălțăm!)", secondSong.getTitle());
        assertEquals("2/4", secondSong.getTimeSignature());
        assertEquals(2, secondSong.getCapoFret());
        assertEquals(Instrument.GUITAR, secondSong.getInstrument());

        assertEquals("Steaua sus răsare", thirdSong.getTitle());
        assertEquals("4/4", thirdSong.getTimeSignature());
        assertEquals(2, thirdSong.getCapoFret());
        assertEquals(Instrument.BOTH, thirdSong.getInstrument());
    }

    @Test
    @Transactional
    void saveAndReloadFullCompositeTreeWithOrderedChildrenAndLazyProxy() throws Exception {
        Songbook book = new Songbook("Campfire Setlist", "Simple acoustic songs", Instrument.GUITAR);

        Song song = new Song("Stand By Me", "Ben E. King", "A", 118, "4/4", 2, Instrument.GUITAR);

        SongSection verse = new SongSection("Verse 1", 2);
        verse.add(new ChordProgression("G | Em | C | D", "When the night has come", "D _ D U _ U D U", Instrument.GUITAR));
        verse.add(new ChordDiagramProxy("G", Instrument.GUITAR, "/images/chords/guitar-G.svg", "320003"));
        verse.add(new ChordDiagram("Em", Instrument.GUITAR, "/images/chords/guitar-Em.svg", "022000"));
        verse.add(new EarNote("Bass Line", "Walkdown de bas G -> F# -> E la trecerea catre Em"));
        verse.add(new TimingBlock(8, null, 16, "EASY"));

        SongSection subSection = new SongSection("Pre-Chorus Tag", 1);
        subSection.add(new ChordProgression("C | D | G | G", "Oh darling, darling", "Steady downstrokes", Instrument.GUITAR));
        verse.add(subSection);

        song.add(verse);
        book.add(song);

        Songbook saved = songbookRepository.save(book);
        assertNotNull(saved.getId());
        Long savedId = saved.getId();

        // Force SQL flush and clear Hibernate first-level cache to verify real H2 reload
        entityManager.flush();
        entityManager.clear();

        Optional<Songbook> reloadedOpt = songbookRepository.findById(savedId);
        assertTrue(reloadedOpt.isPresent());
        Songbook reloaded = reloadedOpt.get();

        assertEquals("Campfire Setlist", reloaded.getTitle());
        assertEquals(1, reloaded.getChildren().size());

        Song reloadedSong = assertInstanceOf(Song.class, reloaded.get(0));
        assertEquals("Stand By Me", reloadedSong.getTitle());
        assertEquals(2, reloadedSong.getCapoFret());
        assertEquals(1, reloadedSong.getChildren().size());

        SongSection reloadedVerse = assertInstanceOf(SongSection.class, reloadedSong.get(0));
        assertEquals("Verse 1", reloadedVerse.getName());
        assertEquals(2, reloadedVerse.getRepeatCount());
        assertEquals(6, reloadedVerse.getChildren().size());

        // Verify exact child order and concrete types
        ChordProgression p = assertInstanceOf(ChordProgression.class, reloadedVerse.get(0));
        ChordDiagramProxy proxy = assertInstanceOf(ChordDiagramProxy.class, reloadedVerse.get(1));
        ChordDiagram diagram = assertInstanceOf(ChordDiagram.class, reloadedVerse.get(2));
        EarNote note = assertInstanceOf(EarNote.class, reloadedVerse.get(3));
        TimingBlock timing = assertInstanceOf(TimingBlock.class, reloadedVerse.get(4));
        SongSection nested = assertInstanceOf(SongSection.class, reloadedVerse.get(5));

        assertEquals(0, p.getOrderIndex());
        assertEquals(1, proxy.getOrderIndex());
        assertEquals(2, diagram.getOrderIndex());
        assertEquals(3, note.getOrderIndex());
        assertEquals(4, timing.getOrderIndex());
        assertEquals(5, nested.getOrderIndex());

        assertEquals("G | Em | C | D", p.getChords());
        assertEquals("Em", diagram.getChordName());
        assertEquals("Bass Line", note.getCategory());
        assertEquals(8, timing.getBars());
        assertEquals("Pre-Chorus Tag", nested.getName());
        assertEquals(1, nested.getChildren().size());

        // Reloaded proxy must remain unloaded until rendered
        assertFalse(proxy.isLoaded());

        // JSON serialization works cleanly without parent recursion or eager proxy loading
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(reloaded);
        assertTrue(json.contains("Campfire Setlist"));
        assertTrue(json.contains("Pre-Chorus Tag"));
        assertFalse(json.contains("realDiagram"));
        assertFalse(proxy.isLoaded());

        // Rendering triggers lazy loading
        String svg = proxy.renderImageContent();
        assertTrue(proxy.isLoaded());
        assertTrue(svg.contains("320003"));

        // Verify generic MusicElementRepositoryAdapter can fetch any nested node by ID
        MusicElement fetchedNested = musicElementRepositoryAdapter.findById(nested.getId()).orElseThrow();
        assertInstanceOf(SongSection.class, fetchedNested);
        assertEquals("Pre-Chorus Tag", ((SongSection) fetchedNested).getName());

        // Verify delete
        songbookRepository.deleteById(savedId);
        entityManager.flush();
        entityManager.clear();
        assertTrue(songbookRepository.findById(savedId).isEmpty());
    }
}
