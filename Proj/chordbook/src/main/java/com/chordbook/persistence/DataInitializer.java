package com.chordbook.persistence;

import com.chordbook.model.ChordDiagram;
import com.chordbook.model.ChordDiagramProxy;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.EarNote;
import com.chordbook.model.Instrument;
import com.chordbook.model.Song;
import com.chordbook.model.SongSection;
import com.chordbook.model.Songbook;
import com.chordbook.model.TimingBlock;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final CrudRepository<Songbook, Long> songbookRepository;

    public DataInitializer(CrudRepository<Songbook, Long> songbookRepository) {
        this.songbookRepository = songbookRepository;
    }

    @Override
    public void run(String... args) {
        if (!songbookRepository.findAll().isEmpty()) {
            return;
        }

        Songbook songbook = new Songbook(
                "Acoustic & Piano Favorites",
                "Repertoriu demo pentru chitara si pian (cantat dupa ureche si dupa acorduri)",
                Instrument.BOTH
        );

        // Piesa 1: Chitara
        Song guitarSong = new Song(
                "Knockin' on Heaven's Door",
                "Bob Dylan",
                "G",
                70,
                "4/4",
                0,
                Instrument.GUITAR
        );

        SongSection guitarIntro = new SongSection("Intro", 1);
        guitarIntro.add(new ChordProgression(
                "G | D | Am7 | Am7",
                "(Instrumental intro)",
                "D D UUD",
                Instrument.GUITAR
        ));
        guitarIntro.add(new ChordDiagramProxy(
                "G",
                Instrument.GUITAR,
                "/images/chords/guitar-G.svg",
                "320003"
        ));
        guitarIntro.add(new EarNote(
                "Strumming Cue",
                "Lasa corzile libere sa sune cald; accent usor pe timpul 1 si 3."
        ));
        guitarIntro.add(new TimingBlock(4, null, 14, "EASY"));

        SongSection guitarChorus = new SongSection("Chorus", 2);
        guitarChorus.add(new ChordProgression(
                "G | D | C | C",
                "Knock, knock, knockin' on heaven's door",
                "D DU UDU",
                Instrument.GUITAR
        ));
        guitarChorus.add(new ChordDiagramProxy(
                "D",
                Instrument.GUITAR,
                "/images/chords/guitar-D.svg",
                "xx0232"
        ));
        guitarChorus.add(new TimingBlock(4, null, 14, "EASY"));

        guitarSong.add(guitarIntro);
        guitarSong.add(guitarChorus);

        // Piesa 2: Pian
        Song pianoSong = new Song(
                "Let It Be",
                "The Beatles",
                "C",
                72,
                "4/4",
                0,
                Instrument.PIANO
        );

        SongSection pianoVerse = new SongSection("Verse 1", 1);
        pianoVerse.add(new ChordProgression(
                "C | G | Am | F",
                "When I find myself in times of trouble",
                "Quarter-note block chords",
                Instrument.PIANO
        ));
        pianoVerse.add(new ChordDiagramProxy(
                "C",
                Instrument.PIANO,
                "/images/chords/piano-C.svg",
                "C4-E4-G4"
        ));
        pianoVerse.add(new ChordDiagram(
                "Am",
                Instrument.PIANO,
                "/images/chords/piano-Am.svg",
                "A3-C4-E4"
        ));
        pianoVerse.add(new EarNote(
                "Left Hand Bass",
                "Octave in mana stanga pe nota fundamentala; trecere descendenta F-E-D-C la final."
        ));
        pianoVerse.add(new TimingBlock(4, null, 13, "EASY"));

        SongSection pianoChorus = new SongSection("Chorus", 2);
        pianoChorus.add(new ChordProgression(
                "Am | G | F | C",
                "Let it be, let it be",
                "Broken chords + sustain pedal",
                Instrument.PIANO
        ));
        pianoChorus.add(new ChordDiagramProxy(
                "F",
                Instrument.PIANO,
                "/images/chords/piano-F.svg",
                "F3-A3-C4"
        ));
        pianoChorus.add(new TimingBlock(4, 70, 14, "MEDIUM"));

        // Sub-sectiune pentru a demonstra suportul recursiv din Composite
        SongSection turnaround = new SongSection("Turnaround", 1);
        turnaround.add(new ChordProgression(
                "C | G | F | C",
                "(Descending piano riff)",
                "Eighth-note walkdown",
                Instrument.PIANO
        ));
        turnaround.add(new TimingBlock(2, null, 7, "MEDIUM"));
        pianoChorus.add(turnaround);

        pianoSong.add(pianoVerse);
        pianoSong.add(pianoChorus);

        songbook.add(guitarSong);
        songbook.add(pianoSong);

        songbookRepository.save(songbook);
    }
}
