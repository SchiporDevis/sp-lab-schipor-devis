package com.chordbook.model;

import com.chordbook.visitor.MusicVisitor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "songbooks")
public class Songbook extends BaseMusicElement {

    private String title;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    private Instrument defaultInstrument = Instrument.BOTH;

    public Songbook() {
    }

    public Songbook(String title, String description, Instrument defaultInstrument) {
        this.title = title;
        this.description = description;
        this.defaultInstrument = defaultInstrument != null ? defaultInstrument : Instrument.BOTH;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instrument getDefaultInstrument() {
        return defaultInstrument;
    }

    public void setDefaultInstrument(Instrument defaultInstrument) {
        this.defaultInstrument = defaultInstrument != null ? defaultInstrument : Instrument.BOTH;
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
        return "SONGBOOK";
    }
}
