package com.chordbook.visitor;

import com.chordbook.model.BaseMusicElement;
import com.chordbook.model.ChordDiagram;
import com.chordbook.model.ChordDiagramProxy;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.EarNote;
import com.chordbook.model.MusicElement;
import com.chordbook.model.Song;
import com.chordbook.model.SongSection;
import com.chordbook.model.Songbook;
import com.chordbook.model.TimingBlock;
import com.chordbook.strategy.ChordFormatStrategy;
import com.chordbook.strategy.OriginalChordStrategy;
import com.chordbook.strategy.SongContext;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Concrete Visitor for the {@code <view>} operation.
 * Traverses any Composite node (Songbook, Song, or SongSection), applies a {@link ChordFormatStrategy}
 * to chord progressions, triggers lazy loading on {@link ChordDiagramProxy}, and builds a {@link RenderNodeDto} tree.
 */
public class RenderTreeVisitor implements MusicVisitor {

    private final ChordFormatStrategy chordFormatStrategy;
    private final Deque<RenderNodeDto> stack = new ArrayDeque<>();
    private RenderNodeDto root;
    private SongContext currentSongContext = SongContext.empty();

    public RenderTreeVisitor() {
        this(new OriginalChordStrategy());
    }

    public RenderTreeVisitor(ChordFormatStrategy chordFormatStrategy) {
        this.chordFormatStrategy = chordFormatStrategy != null
                ? chordFormatStrategy
                : new OriginalChordStrategy();
    }

    public RenderNodeDto getResult() {
        return root;
    }

    @Override
    public void visit(Songbook songbook) {
        RenderNodeDto node = new RenderNodeDto(songbook.getId(), songbook.getElementType(), songbook.getTitle());
        node.putMetadata("description", songbook.getDescription());
        node.putMetadata("defaultInstrument", songbook.getDefaultInstrument());

        attachAndTraverseChildren(node, songbook);
    }

    @Override
    public void visit(Song song) {
        RenderNodeDto node = new RenderNodeDto(song.getId(), song.getElementType(), song.getTitle());
        node.putMetadata("artist", song.getArtist());
        node.putMetadata("originalKey", song.getOriginalKey());
        node.putMetadata("bpm", song.getBpm());
        node.putMetadata("timeSignature", song.getTimeSignature());
        node.putMetadata("capoFret", song.getCapoFret());
        node.putMetadata("instrument", song.getInstrument());

        SongContext previousContext = this.currentSongContext;
        this.currentSongContext = SongContext.fromSong(song);
        try {
            attachAndTraverseChildren(node, song);
        } finally {
            this.currentSongContext = previousContext;
        }
    }

    @Override
    public void visit(SongSection section) {
        RenderNodeDto node = new RenderNodeDto(section.getId(), section.getElementType(), section.getName());
        node.putMetadata("repeatCount", section.getRepeatCount());

        SongContext previousContext = this.currentSongContext;
        if (stack.isEmpty()) {
            Song enclosingSong = findEnclosingSong(section);
            if (enclosingSong != null) {
                this.currentSongContext = SongContext.fromSong(enclosingSong);
            }
        }
        try {
            attachAndTraverseChildren(node, section);
        } finally {
            this.currentSongContext = previousContext;
        }
    }

    @Override
    public void visit(ChordProgression progression) {
        RenderNodeDto node = new RenderNodeDto(progression.getId(), progression.getElementType(), null);
        node.putMetadata("originalChords", progression.getChords());
        node.putMetadata("formattedChords", chordFormatStrategy.format(progression.getChords(), currentSongContext));
        node.putMetadata("lyricLine", progression.getLyricLine());
        node.putMetadata("rhythmPattern", progression.getRhythmPattern());
        node.putMetadata("instrument", progression.getInstrument());
        attachNode(node);
    }

    @Override
    public void visit(ChordDiagram diagram) {
        String renderedContent = diagram.loadImageContent();
        RenderNodeDto node = new RenderNodeDto(diagram.getId(), diagram.getElementType(), diagram.getChordName());
        node.putMetadata("chordName", diagram.getChordName());
        node.putMetadata("instrument", diagram.getInstrument());
        node.putMetadata("imageUrl", diagram.getImageUrl());
        node.putMetadata("fingeringNotation", diagram.getFingeringNotation());
        node.putMetadata("imageContent", renderedContent);
        node.putMetadata("loaded", diagram.isContentLoaded());
        attachNode(node);
    }

    @Override
    public void visit(ChordDiagramProxy diagramProxy) {
        String renderedContent = diagramProxy.renderImageContent();
        RenderNodeDto node = new RenderNodeDto(diagramProxy.getId(), diagramProxy.getElementType(), diagramProxy.getChordName());
        node.putMetadata("chordName", diagramProxy.getChordName());
        node.putMetadata("instrument", diagramProxy.getInstrument());
        node.putMetadata("imageUrl", diagramProxy.getImageUrl());
        node.putMetadata("fingeringNotation", diagramProxy.getFingeringNotation());
        node.putMetadata("imageContent", renderedContent);
        node.putMetadata("loaded", diagramProxy.isLoaded());
        attachNode(node);
    }

    @Override
    public void visit(EarNote earNote) {
        RenderNodeDto node = new RenderNodeDto(earNote.getId(), earNote.getElementType(), earNote.getCategory());
        node.putMetadata("category", earNote.getCategory());
        node.putMetadata("content", earNote.getContent());
        attachNode(node);
    }

    @Override
    public void visit(TimingBlock timingBlock) {
        RenderNodeDto node = new RenderNodeDto(timingBlock.getId(), timingBlock.getElementType(), null);
        node.putMetadata("bars", timingBlock.getBars());
        node.putMetadata("bpmOverride", timingBlock.getBpmOverride());
        node.putMetadata("durationSeconds", timingBlock.getDurationSeconds());
        node.putMetadata("difficulty", timingBlock.getDifficulty());
        attachNode(node);
    }

    private void attachAndTraverseChildren(RenderNodeDto node, MusicElement composite) {
        attachNode(node);
        stack.push(node);
        try {
            for (MusicElement child : composite.getChildren()) {
                child.accept(this);
            }
        } finally {
            stack.pop();
        }
    }

    private void attachNode(RenderNodeDto node) {
        if (stack.isEmpty()) {
            this.root = node;
        } else {
            stack.peek().addChild(node);
        }
    }

    private Song findEnclosingSong(BaseMusicElement element) {
        BaseMusicElement current = element.getParent();
        while (current != null) {
            if (current instanceof Song song) {
                return song;
            }
            current = current.getParent();
        }
        return null;
    }
}
