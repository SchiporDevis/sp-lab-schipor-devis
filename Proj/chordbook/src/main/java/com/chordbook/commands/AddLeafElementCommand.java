package com.chordbook.commands;

import com.chordbook.controllers.dto.AddLeafElementRequest;
import com.chordbook.exceptions.BadRequestException;
import com.chordbook.exceptions.ResourceNotFoundException;
import com.chordbook.model.BaseMusicElement;
import com.chordbook.model.ChordDiagramProxy;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.EarNote;
import com.chordbook.model.SongSection;
import com.chordbook.model.TimingBlock;

import java.util.Locale;

public class AddLeafElementCommand implements Command<BaseMusicElement> {

    private final CommandContext context;
    private final Long sectionId;
    private final AddLeafElementRequest request;

    public AddLeafElementCommand(CommandContext context, Long sectionId, AddLeafElementRequest request) {
        this.context = context;
        this.sectionId = sectionId;
        this.request = request;
    }

    @Override
    public BaseMusicElement execute() {
        if (request == null || request.type() == null || request.type().isBlank()) {
            throw new BadRequestException("Leaf element type is required (CHORD_PROGRESSION, CHORD_DIAGRAM, EAR_NOTE, TIMING_BLOCK)");
        }

        BaseMusicElement parent = context.getMusicElementRepository().findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section not found with id: " + sectionId));

        if (!(parent instanceof SongSection section)) {
            throw new BadRequestException("Leaf elements can only be added to a SONG_SECTION, not " + parent.getElementType());
        }

        BaseMusicElement leaf = createLeafElement(request);
        section.add(leaf);
        return context.getMusicElementRepository().save(leaf);
    }

    private BaseMusicElement createLeafElement(AddLeafElementRequest req) {
        String normalizedType = req.type().trim().toUpperCase(Locale.ROOT);
        return switch (normalizedType) {
            case "CHORD_PROGRESSION" -> {
                if (req.chords() == null || req.chords().isBlank()) {
                    throw new BadRequestException("chords is required for CHORD_PROGRESSION");
                }
                yield new ChordProgression(
                        req.chords().trim(),
                        req.lyricLine(),
                        req.rhythmPattern(),
                        req.instrument()
                );
            }
            case "CHORD_DIAGRAM", "CHORD_DIAGRAM_PROXY" -> {
                if (req.chordName() == null || req.chordName().isBlank()) {
                    throw new BadRequestException("chordName is required for CHORD_DIAGRAM");
                }
                yield new ChordDiagramProxy(
                        req.chordName().trim(),
                        req.instrument(),
                        req.imageUrl(),
                        req.fingeringNotation()
                );
            }
            case "EAR_NOTE" -> {
                if (req.content() == null || req.content().isBlank()) {
                    throw new BadRequestException("content is required for EAR_NOTE");
                }
                yield new EarNote(req.category(), req.content().trim());
            }
            case "TIMING_BLOCK" -> {
                if (req.bars() == null && req.durationSeconds() == null) {
                    throw new BadRequestException("bars or durationSeconds is required for TIMING_BLOCK");
                }
                yield new TimingBlock(req.bars(), req.bpmOverride(), req.durationSeconds(), req.difficulty());
            }
            default -> throw new BadRequestException(
                    "Unsupported element type: " + req.type()
                            + ". Allowed: CHORD_PROGRESSION, CHORD_DIAGRAM, EAR_NOTE, TIMING_BLOCK"
            );
        };
    }
}
