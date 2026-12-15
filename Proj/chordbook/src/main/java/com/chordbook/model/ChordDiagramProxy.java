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

/**
 * Proxy Pattern for ChordDiagram: persists lightweight metadata and lazily loads
 * the real ChordDiagram image content only when explicitly rendered/viewed, not during summaries.
 */
@Entity
@Table(name = "chord_diagram_proxies")
public class ChordDiagramProxy extends BaseMusicElement {

    private String chordName;

    @Enumerated(EnumType.STRING)
    private Instrument instrument = Instrument.GUITAR;

    private String imageUrl;

    private String fingeringNotation;

    @Transient
    @JsonIgnore
    private ChordDiagram realDiagram;

    public ChordDiagramProxy() {
    }

    public ChordDiagramProxy(String chordName, Instrument instrument, String imageUrl, String fingeringNotation) {
        this.chordName = chordName;
        this.instrument = instrument != null ? instrument : Instrument.GUITAR;
        this.imageUrl = imageUrl;
        this.fingeringNotation = fingeringNotation;
        this.realDiagram = null;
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

    public boolean isLoaded() {
        return realDiagram != null && realDiagram.isContentLoaded();
    }

    @JsonIgnore
    public ChordDiagram getRealDiagram() {
        return realDiagram;
    }

    public ChordDiagram loadDiagram() {
        if (realDiagram == null) {
            realDiagram = new ChordDiagram(chordName, instrument, imageUrl, fingeringNotation);
            realDiagram.loadImageContent();
        }
        return realDiagram;
    }

    public String renderImageContent() {
        return loadDiagram().loadImageContent();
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
        return "CHORD_DIAGRAM_PROXY";
    }
}
