package com.chordbook.visitor;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Summary DTO produced by {@link SongbookSummaryVisitor} for the {@code <summary>} operation.
 */
public class SummaryDto {

    private final String targetType;
    private final String targetTitle;
    private final int totalSongs;
    private final int totalSections;
    private final int totalElements;
    private final Map<String, Integer> elementCounts;
    private final int totalBars;
    private final int totalDurationSeconds;
    private final String formattedDuration;
    private final List<String> uniqueChords;
    private final Map<String, Integer> chordFrequency;
    private final double averageBpm;
    private final List<String> keysUsed;

    public SummaryDto(
            String targetType,
            String targetTitle,
            int totalSongs,
            int totalSections,
            int totalElements,
            Map<String, Integer> elementCounts,
            int totalBars,
            int totalDurationSeconds,
            String formattedDuration,
            List<String> uniqueChords,
            Map<String, Integer> chordFrequency,
            double averageBpm,
            List<String> keysUsed
    ) {
        this.targetType = targetType;
        this.targetTitle = targetTitle;
        this.totalSongs = totalSongs;
        this.totalSections = totalSections;
        this.totalElements = totalElements;
        this.elementCounts = Collections.unmodifiableMap(elementCounts);
        this.totalBars = totalBars;
        this.totalDurationSeconds = totalDurationSeconds;
        this.formattedDuration = formattedDuration;
        this.uniqueChords = Collections.unmodifiableList(uniqueChords);
        this.chordFrequency = Collections.unmodifiableMap(chordFrequency);
        this.averageBpm = averageBpm;
        this.keysUsed = Collections.unmodifiableList(keysUsed);
    }

    public String getTargetType() {
        return targetType;
    }

    public String getTargetTitle() {
        return targetTitle;
    }

    public int getTotalSongs() {
        return totalSongs;
    }

    public int getTotalSections() {
        return totalSections;
    }

    public int getTotalElements() {
        return totalElements;
    }

    public Map<String, Integer> getElementCounts() {
        return elementCounts;
    }

    public int getTotalBars() {
        return totalBars;
    }

    public int getTotalDurationSeconds() {
        return totalDurationSeconds;
    }

    public String getFormattedDuration() {
        return formattedDuration;
    }

    public List<String> getUniqueChords() {
        return uniqueChords;
    }

    public Map<String, Integer> getChordFrequency() {
        return chordFrequency;
    }

    public double getAverageBpm() {
        return averageBpm;
    }

    public List<String> getKeysUsed() {
        return keysUsed;
    }
}
