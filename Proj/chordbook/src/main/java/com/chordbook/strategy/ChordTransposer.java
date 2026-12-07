package com.chordbook.strategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helper for parsing and transposing chord symbols by semitones.
 * Supports sharps, flats, common chord suffixes (m, 7, maj7, add9, sus4, etc.) and slash chords (D/F#).
 */
public final class ChordTransposer {

    private static final String[] CHROMATIC_SCALE = {
            "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    };

    private static final Map<String, Integer> NOTE_TO_INDEX = Map.ofEntries(
            Map.entry("C", 0), Map.entry("B#", 0),
            Map.entry("C#", 1), Map.entry("Db", 1),
            Map.entry("D", 2),
            Map.entry("D#", 3), Map.entry("Eb", 3),
            Map.entry("E", 4), Map.entry("Fb", 4),
            Map.entry("F", 5), Map.entry("E#", 5),
            Map.entry("F#", 6), Map.entry("Gb", 6),
            Map.entry("G", 7),
            Map.entry("G#", 8), Map.entry("Ab", 8),
            Map.entry("A", 9),
            Map.entry("A#", 10), Map.entry("Bb", 10),
            Map.entry("B", 11), Map.entry("Cb", 11)
    );

    private static final Pattern CHORD_PATTERN = Pattern.compile(
            "(?<![A-Za-z0-9#b/.])"
                    + "([A-G][#b]?)"
                    + "((?:maj|min|dim|aug|sus|add|m|M|\\+|°)?[0-9]*(?:(?:sus|add|maj|min|dim|aug|#|b)[0-9]*)*)"
                    + "(?:/([A-G][#b]?))?"
                    + "(?![A-Za-z0-9#b/])"
    );

    private ChordTransposer() {
    }

    public static String transposeNote(String note, int semitones) {
        Integer index = NOTE_TO_INDEX.get(note);
        if (index == null) {
            return note;
        }
        int normalized = Math.floorMod(index + semitones, CHROMATIC_SCALE.length);
        return CHROMATIC_SCALE[normalized];
    }

    public static String transposeChord(String chord, int semitones) {
        if (chord == null || chord.isBlank() || semitones == 0) {
            return chord;
        }
        Matcher matcher = CHORD_PATTERN.matcher(chord.trim());
        if (!matcher.matches()) {
            return chord;
        }
        String root = transposeNote(matcher.group(1), semitones);
        String suffix = matcher.group(2) != null ? matcher.group(2) : "";
        String bass = matcher.group(3);
        if (bass != null) {
            return root + suffix + "/" + transposeNote(bass, semitones);
        }
        return root + suffix;
    }

    public static String transposeProgression(String chords, int semitones) {
        if (chords == null || chords.isBlank() || semitones == 0) {
            return chords != null ? chords : "";
        }
        Matcher matcher = CHORD_PATTERN.matcher(chords);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String root = transposeNote(matcher.group(1), semitones);
            String suffix = matcher.group(2) != null ? matcher.group(2) : "";
            String bass = matcher.group(3);
            String replacement = bass != null
                    ? root + suffix + "/" + transposeNote(bass, semitones)
                    : root + suffix;
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    public static List<String> extractChords(String chords) {
        List<String> extracted = new ArrayList<>();
        if (chords == null || chords.isBlank()) {
            return extracted;
        }
        Matcher matcher = CHORD_PATTERN.matcher(chords);
        while (matcher.find()) {
            extracted.add(matcher.group(0));
        }
        return extracted;
    }

    public static String formatWithLeftHandBass(String chords) {
        if (chords == null || chords.isBlank()) {
            return "";
        }
        Matcher matcher = CHORD_PATTERN.matcher(chords);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String fullChord = matcher.group(0);
            String root = matcher.group(1);
            String bass = matcher.group(3) != null ? matcher.group(3) : root;
            String replacement = fullChord + " (LH: " + bass + ")";
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
