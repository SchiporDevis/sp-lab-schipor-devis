package com.chordbook.model;

import com.chordbook.visitor.MusicVisitor;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "chord_diagrams")
public class ChordDiagram extends BaseMusicElement {

    private String chordName;

    @Enumerated(EnumType.STRING)
    private Instrument instrument = Instrument.GUITAR;

    private String imageUrl;

    private String fingeringNotation;

    @Transient
    @JsonIgnore
    private String imageContent;

    @Transient
    @JsonIgnore
    private boolean contentLoaded = false;

    public ChordDiagram() {
    }

    public ChordDiagram(String chordName, Instrument instrument, String imageUrl, String fingeringNotation) {
        this.chordName = chordName;
        this.instrument = instrument != null ? instrument : Instrument.GUITAR;
        this.imageUrl = imageUrl;
        this.fingeringNotation = fingeringNotation;
    }

    public String getChordName() {
        return chordName;
    }

    public void setChordName(String chordName) {
        this.chordName = chordName;
    }

    public Instrument getInstrument() {
        return instrument;
    }

    public void setInstrument(Instrument instrument) {
        this.instrument = instrument != null ? instrument : Instrument.GUITAR;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getFingeringNotation() {
        return fingeringNotation;
    }

    public void setFingeringNotation(String fingeringNotation) {
        this.fingeringNotation = fingeringNotation;
    }

    public boolean isContentLoaded() {
        return contentLoaded;
    }

    @JsonIgnore
    public String getLoadedImageContent() {
        return imageContent;
    }

    /**
     * Loads and caches the diagram visual payload (simulated image/SVG representation).
     */
    public String loadImageContent() {
        if (!contentLoaded) {
            this.imageContent = String.format(
                    "<svg data-chord=\"%s\" data-instrument=\"%s\" data-fingering=\"%s\" data-src=\"%s\"/>",
                    chordName != null ? chordName : "",
                    instrument != null ? instrument.name() : "",
                    fingeringNotation != null ? fingeringNotation : "",
                    imageUrl != null ? imageUrl : ""
            );
            this.contentLoaded = true;
        }
        return this.imageContent;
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
        return "CHORD_DIAGRAM";
    }
}
