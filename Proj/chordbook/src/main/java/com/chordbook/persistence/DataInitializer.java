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
                "Colinde — Chitară & Pian",
                "Songbook acustic de colinde tradiționale, aranjate pentru chitară și pian (cântat după ureche)",
                Instrument.BOTH
        );

        songbook.add(buildONoaptePreasfintita());
        songbook.add(buildAmPlecatSaColindam());
        songbook.add(buildSteauaSusRasare());

        songbookRepository.save(songbook);
    }

    private Song buildONoaptePreasfintita() {
        Song song = new Song(
                "O, noapte preasfințită",
                "Franz Xaver Gruber / Tradițional",
                "C",
                58,
                "6/8",
                0,
                Instrument.PIANO
        );

        SongSection intro = new SongSection("Intro", 1);
        intro.add(new ChordProgression(
                "Cmaj7 | Fmaj7 | C/E | G7sus4 | G7",
                "(Intro instrumental — arpegiu cald de pian în 6/8)",
                "Arpegiu lent 6/8 (1-2-3, 4-5-6) cu pedală sustain",
                Instrument.PIANO
        ));
        intro.add(new ChordDiagramProxy(
                "Cmaj7",
                Instrument.PIANO,
                "/images/chords/piano-Cmaj7.svg",
                "C4-E4-G4-B4"
        ));
        intro.add(new ChordDiagram(
                "G7",
                Instrument.PIANO,
                "/images/chords/piano-G7.svg",
                "G3-B3-D4-F4"
        ));
        intro.add(new EarNote(
                "Intrare voce",
                "Melodia intră pe nota Sol (treapta a 5-a din Do major) și urcă lin: Sol-La-Sol-Mi. Lasă pedala să lege arpegiile fără grabă."
        ));
        intro.add(new TimingBlock(4, null, 12, "EASY"));

        SongSection strofa1 = new SongSection("Strofa 1", 1);
        strofa1.add(new ChordProgression(
                "C | C | G7 | C",
                "O, noapte preasfințită! / Toate-s în odihnă,",
                "Arpegiu 6/8 (bas + acord descompus)",
                Instrument.PIANO
        ));
        strofa1.add(new ChordProgression(
                "F | C | F | C",
                "Toți dorm, numai părinții sfinți / Stau veghind lângă a lor iubit,",
                "Arpegiu cald, crescendo ușor pe F",
                Instrument.PIANO
        ));
        strofa1.add(new ChordDiagramProxy(
                "Fmaj7",
                Instrument.PIANO,
                "/images/chords/piano-Fmaj7.svg",
                "F3-A3-C4-E4"
        ));
        strofa1.add(new EarNote(
                "Mișcare de bas",
                "La trecerea din C spre F, leagă mâna stângă prin bas C -> E -> F, iar pe «Toate-s în odihnă» susține cald pedala pe G7."
        ));
        strofa1.add(new TimingBlock(8, null, 24, "EASY"));

        SongSection refrenStrofa1 = new SongSection("Refren final (Strofa 1)", 2);
        refrenStrofa1.add(new ChordProgression(
                "G7 | C/E | G7 | C",
                "Dormi și tu, o, Prunc Sfânt!",
                "Arpegiu decrescendo, rubato pe final",
                Instrument.PIANO
        ));
        refrenStrofa1.add(new TimingBlock(4, 54, 12, "EASY"));
        strofa1.add(refrenStrofa1);

        SongSection strofa2 = new SongSection("Strofa 2", 1);
        strofa2.add(new ChordProgression(
                "C | C | G7 | C",
                "O, noapte preasfințită! / Glas îngeresc sună;",
                "Arpegiu 6/8 + octavă ușoară în bas",
                Instrument.PIANO
        ));
        strofa2.add(new ChordProgression(
                "F | C | F | C",
                "Auzi din cer: «Aleluia!» / Acest cuvânt, o, cum răsună,",
                "Acorduri pline dar moi, dinamică mp",
                Instrument.PIANO
        ));
        strofa2.add(new TimingBlock(8, null, 24, "MEDIUM"));

        SongSection refrenStrofa2 = new SongSection("Refren final (Strofa 2)", 2);
        refrenStrofa2.add(new ChordProgression(
                "G7 | Am7 | G7 | C",
                "Hristos ne mântuie!",
                "Arpegiu lent, armonie cu Am7 de culoare",
                Instrument.PIANO
        ));
        refrenStrofa2.add(new ChordDiagramProxy(
                "Am7",
                Instrument.PIANO,
                "/images/chords/piano-Am7.svg",
                "A3-C4-E4-G4"
        ));
        refrenStrofa2.add(new TimingBlock(4, null, 12, "MEDIUM"));
        strofa2.add(refrenStrofa2);

        SongSection strofa3 = new SongSection("Strofa 3 & Final", 1);
        strofa3.add(new ChordProgression(
                "C | C | G7 | C",
                "O, noapte preasfințită! / Saltă, o, inimă!",
                "Arpegiu aerisit în registrul mediu",
                Instrument.PIANO
        ));
        strofa3.add(new ChordProgression(
                "F | C | F | C",
                "Acum Fiul lui Dumnezeu / Te mângâie prin harul Său,",
                "Arpegiu lin, pregătire de final",
                Instrument.PIANO
        ));
        strofa3.add(new TimingBlock(8, null, 24, "EASY"));

        SongSection refrenStrofa3 = new SongSection("Refren final (Strofa 3)", 2);
        refrenStrofa3.add(new ChordProgression(
                "G7 | C/E | G7 | Cmaj7",
                "Vezi, Hristos S-a născut!",
                "Ritardando treptat, acord final Cmaj7 arpegiat",
                Instrument.PIANO
        ));
        refrenStrofa3.add(new EarNote(
                "Dinamică de final",
                "Pe a doua repetare încetinește vizibil (ritardando) și încheie pe un Cmaj7 foarte încet, lăsând sunetul să se stingă natural."
        ));
        refrenStrofa3.add(new TimingBlock(4, 50, 14, "EASY"));
        strofa3.add(refrenStrofa3);

        song.add(intro);
        song.add(strofa1);
        song.add(strofa2);
        song.add(strofa3);
        return song;
    }

    private Song buildAmPlecatSaColindam() {
        Song song = new Song(
                "Am plecat să colindăm (Domn, Domn să-nălțăm!)",
                "Tradițional românesc",
                "A",
                84,
                "2/4",
                2,
                Instrument.GUITAR
        );

        SongSection introRefren = new SongSection("Intro & Refren", 2);
        introRefren.add(new ChordProgression(
                "A | A | E7 | A",
                "Domn, Domn să-nălțăm! / Domn, Domn să-nălțăm!",
                "Fingerpicking lejer (P-i-m-a) sau bătaie moale J - JS",
                Instrument.GUITAR
        ));
        introRefren.add(new ChordDiagramProxy(
                "A",
                Instrument.GUITAR,
                "/images/chords/guitar-A.svg",
                "x02220"
        ));
        introRefren.add(new ChordDiagramProxy(
                "E7",
                Instrument.GUITAR,
                "/images/chords/guitar-E7.svg",
                "020100"
        ));
        introRefren.add(new EarNote(
                "Capo & Intrare",
                "Ton real La major (A). Cu Capo pe tasta 2 folosești formele deschise G – D – D7 (modul Guitar Capo); vocea intră direct pe tonică (La)."
        ));
        introRefren.add(new TimingBlock(4, null, 8, "EASY"));

        SongSection strofa1 = new SongSection("Strofa 1", 1);
        strofa1.add(new ChordProgression(
                "A | E | A | E7",
                "Am plecat să colindăm, / Domn, Domn să-nălțăm,",
                "Ciupitură caldă pe 2/4 (bas pe 1, acord pe 2)",
                Instrument.GUITAR
        ));
        strofa1.add(new ChordProgression(
                "D | A | E7 | A",
                "Când boierii nu-s acasă, / Domn, Domn să-nălțăm.",
                "Accent ușor pe «Domn, Domn»",
                Instrument.GUITAR
        ));
        strofa1.add(new ChordDiagramProxy(
                "D",
                Instrument.GUITAR,
                "/images/chords/guitar-D.svg",
                "xx0232"
        ));
        strofa1.add(new ChordDiagram(
                "E",
                Instrument.GUITAR,
                "/images/chords/guitar-E.svg",
                "022100"
        ));
        strofa1.add(new TimingBlock(8, null, 16, "EASY"));

        SongSection strofa2 = new SongSection("Strofa 2", 1);
        strofa2.add(new ChordProgression(
                "A | E | A | E7",
                "C-au plecat la vânătoare, / Domn, Domn să-nălțăm,",
                "Bătaie acustică relaxată (J - JS - J)",
                Instrument.GUITAR
        ));
        strofa2.add(new ChordProgression(
                "D | A | E7 | A",
                "Să vâneze căprioare, / Domn, Domn să-nălțăm.",
                "Alternanță bas (coarda 5 -> coarda 6 pe E7)",
                Instrument.GUITAR
        ));
        strofa2.add(new EarNote(
                "Bas alternativ",
                "Pentru un acompaniament cald și relaxat de colind acustic, alternează basul cu degetul mare (pe A: coarda 5 apoi 4; pe D: coarda 4 apoi 5)."
        ));
        strofa2.add(new TimingBlock(8, null, 16, "EASY"));

        SongSection strofa3 = new SongSection("Strofa 3", 1);
        strofa3.add(new ChordProgression(
                "A | E | A | E7",
                "Căprioare n-au vânat, / Domn, Domn să-nălțăm,",
                "Fingerpicking blând, dinamică p",
                Instrument.GUITAR
        ));
        strofa3.add(new ChordProgression(
                "D | A | E7 | A",
                "Ci-au vânat un iepuraș, / Domn, Domn să-nălțăm.",
                "Bătaie ușoară cu palma relaxată",
                Instrument.GUITAR
        ));
        strofa3.add(new TimingBlock(8, null, 16, "EASY"));

        SongSection strofa4 = new SongSection("Strofa 4 & Refren Final", 1);
        strofa4.add(new ChordProgression(
                "A | E | A | E7",
                "Să facă din blana lui, / Domn, Domn să-nălțăm,",
                "Ciupitură aerisită",
                Instrument.GUITAR
        ));
        strofa4.add(new ChordProgression(
                "D | A | E7 | A",
                "Veșmânt frumos Domnului, / Domn, Domn să-nălțăm.",
                "Rarire treptată spre final",
                Instrument.GUITAR
        ));
        strofa4.add(new TimingBlock(8, null, 16, "EASY"));

        SongSection refrenFinal = new SongSection("Refren Final", 2);
        refrenFinal.add(new ChordProgression(
                "A | D | E7 | A",
                "Domn, Domn să-nălțăm!",
                "Strum lung, arpegiat cu degetul mare pe ultimul A",
                Instrument.GUITAR
        ));
        refrenFinal.add(new TimingBlock(4, 76, 9, "EASY"));
        strofa4.add(refrenFinal);

        song.add(introRefren);
        song.add(strofa1);
        song.add(strofa2);
        song.add(strofa3);
        song.add(strofa4);
        return song;
    }

    private Song buildSteauaSusRasare() {
        Song song = new Song(
                "Steaua sus răsare",
                "Tradițional românesc",
                "Bm",
                74,
                "4/4",
                2,
                Instrument.BOTH
        );

        SongSection intro = new SongSection("Intro", 1);
        intro.add(new ChordProgression(
                "Bm | Em | F#7 | Bm",
                "(Intro chitară fingerpicking + pad cald de pian)",
                "Arpegiu 4/4 (P-i-m-a-m-i) / pian acorduri descompuse",
                Instrument.BOTH
        ));
        intro.add(new ChordDiagramProxy(
                "Bm",
                Instrument.GUITAR,
                "/images/chords/guitar-Bm.svg",
                "x24432"
        ));
        intro.add(new ChordDiagramProxy(
                "Bm",
                Instrument.PIANO,
                "/images/chords/piano-Bm.svg",
                "B3-D4-F#4"
        ));
        intro.add(new ChordDiagramProxy(
                "Em",
                Instrument.GUITAR,
                "/images/chords/guitar-Em.svg",
                "022000"
        ));
        intro.add(new ChordDiagramProxy(
                "F#7",
                Instrument.PIANO,
                "/images/chords/piano-Fsharp7.svg",
                "F#3-A#3-C#4-E4"
        ));
        intro.add(new EarNote(
                "Tonalitate & Capo",
                "În Si minor (Bm) sună cald la duet pian + voce. La chitară pune Capo pe tasta 2 (modul Guitar Capo) pentru formele clasice Am – Dm – E7."
        ));
        intro.add(new TimingBlock(4, null, 13, "EASY"));

        SongSection strofa1 = new SongSection("Strofa 1", 1);
        strofa1.add(new ChordProgression(
                "Bm | Bm | Em | Bm",
                "Steaua sus răsare, / Ca o taină mare, / Steaua strălucește",
                "Arpegiu constant 4/4, dinamică mp",
                Instrument.BOTH
        ));
        strofa1.add(new TimingBlock(4, null, 13, "EASY"));

        SongSection refren1 = new SongSection("Vers final (Strofa 1)", 2);
        refren1.add(new ChordProgression(
                "F#7 | Bm",
                "Și lumii vestește.",
                "Rezoluție caldă F#7 -> Bm",
                Instrument.BOTH
        ));
        refren1.add(new TimingBlock(2, null, 7, "EASY"));
        strofa1.add(refren1);

        SongSection strofa2 = new SongSection("Strofa 2", 1);
        strofa2.add(new ChordProgression(
                "Bm | Bm | Em | Bm",
                "Că astăzi Curata, / Preanevinovata, / Fecioara Maria",
                "Chitară ciupitură + pian note lungi în bas",
                Instrument.BOTH
        ));
        strofa2.add(new ChordDiagram(
                "Em",
                Instrument.PIANO,
                "/images/chords/piano-Em.svg",
                "E3-G3-B3"
        ));
        strofa2.add(new TimingBlock(4, null, 13, "EASY"));

        SongSection refren2 = new SongSection("Vers final (Strofa 2)", 2);
        refren2.add(new ChordProgression(
                "F#7 | Bm",
                "Naște pe Mesia.",
                "Sustain lung pe Bm",
                Instrument.BOTH
        ));
        refren2.add(new TimingBlock(2, null, 7, "EASY"));
        strofa2.add(refren2);

        SongSection strofa3 = new SongSection("Strofa 3", 1);
        strofa3.add(new ChordProgression(
                "Bm | D/F# | Em | Bm",
                "Magii cum zăriră / Steaua și porniră, / Mergând după rază,",
                "Trecere melodică de bas B -> F# -> E",
                Instrument.BOTH
        ));
        strofa3.add(new EarNote(
                "Culoare armonică",
                "Pe al doilea vers poți strecura un D/F# (sau C/E cu Capo 2) ca acord de trecere spre Em — deschide frumos atmosfera fără să încarce colindul."
        ));
        strofa3.add(new TimingBlock(4, null, 13, "MEDIUM"));

        SongSection refren3 = new SongSection("Vers final (Strofa 3)", 2);
        refren3.add(new ChordProgression(
                "F#7 | Bm",
                "Pe Hristos să-L vază.",
                "Arpegiu domol",
                Instrument.BOTH
        ));
        refren3.add(new TimingBlock(2, null, 7, "EASY"));
        strofa3.add(refren3);

        SongSection strofa4 = new SongSection("Strofa 4", 1);
        strofa4.add(new ChordProgression(
                "Bm | Bm | Em | Bm",
                "Și dacă porniră, / Îndată-L găsiră, / La Dânsul intrară",
                "Bătaie moale cu degetul mare",
                Instrument.BOTH
        ));
        strofa4.add(new TimingBlock(4, null, 13, "EASY"));

        SongSection refren4 = new SongSection("Vers final (Strofa 4)", 2);
        refren4.add(new ChordProgression(
                "F#7 | Bm",
                "Și I se închinară.",
                "Dinamică p, foarte calm",
                Instrument.BOTH
        ));
        refren4.add(new TimingBlock(2, null, 7, "EASY"));
        strofa4.add(refren4);

        SongSection strofa5 = new SongSection("Strofa 5", 1);
        strofa5.add(new ChordProgression(
                "Bm | D/F# | Em | Bm",
                "Cu daruri gătite, / Lui Hristos menite, / Luând fiecare",
                "Arpegiu plin pe pian + chitară",
                Instrument.BOTH
        ));
        strofa5.add(new TimingBlock(4, null, 13, "MEDIUM"));

        SongSection refren5 = new SongSection("Vers final (Strofa 5)", 2);
        refren5.add(new ChordProgression(
                "F#7 | Bm",
                "Bucurie mare.",
                "Crescendo blând pe F#7",
                Instrument.BOTH
        ));
        refren5.add(new TimingBlock(2, null, 7, "EASY"));
        strofa5.add(refren5);

        SongSection strofa6 = new SongSection("Strofa 6 & Outro", 1);
        strofa6.add(new ChordProgression(
                "Bm | Bm | Em | Bm",
                "Care bucurie / Și aici să fie, / De la tinerețe",
                "Arpegiu rar, pregătire de final",
                Instrument.BOTH
        ));
        strofa6.add(new TimingBlock(4, null, 13, "EASY"));

        SongSection refren6 = new SongSection("Refren final (Strofa 6)", 2);
        refren6.add(new ChordProgression(
                "F#7 | G | F#7 | Bm",
                "Pân-la bătrânețe.",
                "Ritardando pe a doua repetare, acord final Bm lăsat să vibreze",
                Instrument.BOTH
        ));
        refren6.add(new ChordDiagramProxy(
                "G",
                Instrument.GUITAR,
                "/images/chords/guitar-G.svg",
                "320003"
        ));
        refren6.add(new EarNote(
                "Cadență finală",
                "A doua oară întârzie rezoluția pe F#7 și atinge ultimul Bm foarte moale; la pian adaugă o nonă (C#) pentru un final visător."
        ));
        refren6.add(new TimingBlock(4, 66, 14, "MEDIUM"));
        strofa6.add(refren6);

        song.add(intro);
        song.add(strofa1);
        song.add(strofa2);
        song.add(strofa3);
        song.add(strofa4);
        song.add(strofa5);
        song.add(strofa6);
        return song;
    }
}
