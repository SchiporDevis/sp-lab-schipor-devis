package com.chordbook.model;

import com.chordbook.visitor.MusicVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "songs")
public class Song extends BaseMusicElement {

    private String title;

    private String artist;

    private String originalKey;

    private Integer bpm;

    private String timeSignature;

    private Integer capoFret = 0;

    @Enumerated(EnumType.STRING)
    private Instrument instrument = Instrument.GUITAR;

    public Song() {
    }

    public Song(String title, String artist, String originalKey, Integer bpm,
                String timeSignature, Integer capoFret, Instrument instrument) {
        this.title = title;
        this.artist = artist;
        this.originalKey = originalKey;
        this.bpm = bpm;
        this.timeSignature = timeSignature;
        this.capoFret = capoFret != null ? capoFret : 0;
        this.instrument = instrument != null ? instrument : Instrument.GUITAR;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getOriginalKey() {
        return originalKey;
    }

    public void setOriginalKey(String originalKey) {
        this.originalKey = originalKey;
    }

    public Integer getBpm() {
        return bpm;
    }

    public void setBpm(Integer bpm) {
        this.bpm = bpm;
    }

    public String getTimeSignature() {
        return timeSignature;
    }

    public void setTimeSignature(String timeSignature) {
        this.timeSignature = timeSignature;
    }

    public Integer getCapoFret() {
        return capoFret;
    }

    public void setCapoFret(Integer capoFret) {
        this.capoFret = capoFret != null ? capoFret : 0;
    }

    public Instrument getInstrument() {
        return instrument;
    }

    public void setInstrument(Instrument instrument) {
        this.instrument = instrument != null ? instrument : Instrument.GUITAR;
    }

    @Override
    public void add(MusicElement element) {
        addChild(element);
    }

    @Override
    public void remove(MusicElement element) {
        removeChild(element);
    }

    @Override
    public MusicElement get(int index) {
        return getChild(index);
    }

    @Override
    public void accept(MusicVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public String getElementType() {
        return "SONG";
    }
}
