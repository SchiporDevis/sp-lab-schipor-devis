package com.chordbook.model;

import com.chordbook.visitor.MusicVisitor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "chord_progressions")
public class ChordProgression extends BaseMusicElement {

    @Column(length = 1000)
    private String chords;

    @Column(length = 2000)
    private String lyricLine;

    private String rhythmPattern;

    @Enumerated(EnumType.STRING)
    private Instrument instrument = Instrument.BOTH;

    public ChordProgression() {
    }

    public ChordProgression(String chords, String lyricLine, String rhythmPattern, Instrument instrument) {
        this.chords = chords;
        this.lyricLine = lyricLine;
        this.rhythmPattern = rhythmPattern;
        this.instrument = instrument != null ? instrument : Instrument.BOTH;
    }

    public String getChords() {
        return chords;
    }

    public void setChords(String chords) {
        this.chords = chords;
    }

    public String getLyricLine() {
        return lyricLine;
    }

    public void setLyricLine(String lyricLine) {
        this.lyricLine = lyricLine;
    }

    public String getRhythmPattern() {
        return rhythmPattern;
    }

    public void setRhythmPattern(String rhythmPattern) {
        this.rhythmPattern = rhythmPattern;
    }

    public Instrument getInstrument() {
        return instrument;
    }

    public void setInstrument(Instrument instrument) {
        this.instrument = instrument != null ? instrument : Instrument.BOTH;
    }

    @Override
    public List<MusicElement> getChildren() {
        return Collections.emptyList();
    }

    @Override
    public void accept(MusicVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public String getElementType() {
        return "CHORD_PROGRESSION";
    }
}
