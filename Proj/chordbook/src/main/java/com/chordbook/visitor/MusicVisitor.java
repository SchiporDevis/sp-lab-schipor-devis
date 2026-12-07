package com.chordbook.visitor;

import com.chordbook.model.ChordDiagram;
import com.chordbook.model.ChordDiagramProxy;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.EarNote;
import com.chordbook.model.Song;
import com.chordbook.model.SongSection;
import com.chordbook.model.Songbook;
import com.chordbook.model.TimingBlock;

/**
 * Visitor interface for traversing the ChordBook Composite tree (e.g. view and summary operations).
 * Composite nodes delegate child traversal to the concrete visitor so visitors can control
 * hierarchy depth, section repeat multipliers, and nested output.
 */
public interface MusicVisitor {

    void visit(Songbook songbook);

    void visit(Song song);

    void visit(SongSection section);

    void visit(ChordProgression progression);

    void visit(ChordDiagram diagram);

    void visit(ChordDiagramProxy diagramProxy);

    void visit(EarNote earNote);

    void visit(TimingBlock timingBlock);
}
