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
import com.chordbook.strategy.ChordTransposer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Concrete Visitor for the {@code <summary>} operation.
 * Computes aggregated statistics across any subtree without triggering lazy loading
 * on {@link ChordDiagramProxy} instances.
 */
public class SongbookSummaryVisitor implements MusicVisitor {

    private String targetType;
    private String targetTitle;
    private int totalSongs = 0;
    private int totalSections = 0;
    private int totalElements = 0;
    private final Map<String, Integer> elementCounts = new LinkedHashMap<>();
    private int totalBars = 0;
    private int totalDurationSeconds = 0;
    private final Map<String, Integer> chordFrequency = new LinkedHashMap<>();
    private final List<Integer> bpmValues = new ArrayList<>();
    private final Set<String> keysUsed = new LinkedHashSet<>();

    private int repeatMultiplier = 1;
    private Integer currentSongBpm = null;

    @Override
    public void visit(Songbook songbook) {
        captureRoot(songbook.getElementType(), songbook.getTitle());
        for (MusicElement child : songbook.getChildren()) {
            child.accept(this);
        }
    }

    @Override
    public void visit(Song song) {
        captureRoot(song.getElementType(), song.getTitle());
        totalSongs++;
        if (song.getBpm() != null && song.getBpm() > 0) {
            bpmValues.add(song.getBpm());
        }
        if (song.getOriginalKey() != null && !song.getOriginalKey().isBlank()) {
            keysUsed.add(song.getOriginalKey().trim());
        }

        Integer previousBpm = this.currentSongBpm;
        this.currentSongBpm = song.getBpm();
        try {
            for (MusicElement child : song.getChildren()) {
                child.accept(this);
            }
        } finally {
            this.currentSongBpm = previousBpm;
        }
    }

    @Override
    public void visit(SongSection section) {
        boolean isRoot = (targetType == null);
        captureRoot(section.getElementType(), section.getName());
        totalSections++;

        Integer previousBpm = this.currentSongBpm;
        if (isRoot && this.currentSongBpm == null) {
            Song enclosingSong = findEnclosingSong(section);
            if (enclosingSong != null) {
                this.currentSongBpm = enclosingSong.getBpm();
                if (enclosingSong.getBpm() != null && enclosingSong.getBpm() > 0) {
                    bpmValues.add(enclosingSong.getBpm());
                }
                if (enclosingSong.getOriginalKey() != null && !enclosingSong.getOriginalKey().isBlank()) {
                    keysUsed.add(enclosingSong.getOriginalKey().trim());
                }
            }
        }

        int sectionRepeat = (section.getRepeatCount() != null && section.getRepeatCount() > 0)
                ? section.getRepeatCount()
                : 1;
        int previousMultiplier = this.repeatMultiplier;
        this.repeatMultiplier = previousMultiplier * sectionRepeat;
        try {
            for (MusicElement child : section.getChildren()) {
                child.accept(this);
            }
        } finally {
            this.repeatMultiplier = previousMultiplier;
            this.currentSongBpm = previousBpm;
        }
    }

    @Override
    public void visit(ChordProgression progression) {
        captureRoot(progression.getElementType(), null);
        incrementElementCount(progression.getElementType());
        for (String chord : ChordTransposer.extractChords(progression.getChords())) {
            chordFrequency.merge(chord, 1, Integer::sum);
        }
    }

    @Override
    public void visit(ChordDiagram diagram) {
        captureRoot(diagram.getElementType(), diagram.getChordName());
        incrementElementCount(diagram.getElementType());
    }

    @Override
    public void visit(ChordDiagramProxy diagramProxy) {
        // Intentionally inspect metadata only — never trigger lazy loading during <summary>
        captureRoot(diagramProxy.getElementType(), diagramProxy.getChordName());
        incrementElementCount(diagramProxy.getElementType());
    }

    @Override
    public void visit(EarNote earNote) {
        captureRoot(earNote.getElementType(), earNote.getCategory());
        incrementElementCount(earNote.getElementType());
    }

    @Override
    public void visit(TimingBlock timingBlock) {
        captureRoot(timingBlock.getElementType(), null);
        incrementElementCount(timingBlock.getElementType());

        int bars = timingBlock.getBars() != null ? Math.max(0, timingBlock.getBars()) : 0;
        totalBars += bars * repeatMultiplier;

        if (timingBlock.getDurationSeconds() != null && timingBlock.getDurationSeconds() > 0) {
            totalDurationSeconds += timingBlock.getDurationSeconds() * repeatMultiplier;
        } else if (bars > 0) {
            Integer effectiveBpm = timingBlock.getBpmOverride() != null
                    ? timingBlock.getBpmOverride()
                    : currentSongBpm;
            if (effectiveBpm != null && effectiveBpm > 0) {
                int estimatedSeconds = (int) Math.round(bars * 4.0 * 60.0 / effectiveBpm);
                totalDurationSeconds += estimatedSeconds * repeatMultiplier;
            }
        }
    }

    public SummaryDto getSummary() {
        double avgBpm = 0.0;
        if (!bpmValues.isEmpty()) {
            double sum = 0.0;
            for (int bpm : bpmValues) {
                sum += bpm;
            }
            avgBpm = Math.round((sum / bpmValues.size()) * 10.0) / 10.0;
        }

        return new SummaryDto(
                targetType,
                targetTitle,
                totalSongs,
                totalSections,
                totalElements,
                new LinkedHashMap<>(elementCounts),
                totalBars,
                totalDurationSeconds,
                formatDuration(totalDurationSeconds),
                new ArrayList<>(chordFrequency.keySet()),
                new LinkedHashMap<>(chordFrequency),
                avgBpm,
                new ArrayList<>(keysUsed)
        );
    }

    public static String formatDuration(int totalSeconds) {
        int safeSeconds = Math.max(0, totalSeconds);
        int minutes = safeSeconds / 60;
        int seconds = safeSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private void captureRoot(String type, String title) {
        if (this.targetType == null) {
            this.targetType = type;
            this.targetTitle = title;
        }
    }

    private void incrementElementCount(String elementType) {
        totalElements++;
        elementCounts.merge(elementType, 1, Integer::sum);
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
