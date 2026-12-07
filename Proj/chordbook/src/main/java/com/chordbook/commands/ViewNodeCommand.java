package com.chordbook.commands;

import com.chordbook.exceptions.BadRequestException;
import com.chordbook.exceptions.ResourceNotFoundException;
import com.chordbook.model.BaseMusicElement;
import com.chordbook.strategy.ChordFormatStrategy;
import com.chordbook.strategy.GuitarCapoStrategy;
import com.chordbook.strategy.OriginalChordStrategy;
import com.chordbook.strategy.PianoVoicingStrategy;
import com.chordbook.strategy.TransposeChordStrategy;
import com.chordbook.visitor.RenderNodeDto;
import com.chordbook.visitor.RenderTreeVisitor;

import java.util.Locale;

public class ViewNodeCommand implements Command<RenderNodeDto> {

    private final CommandContext context;
    private final Long nodeId;
    private final String mode;
    private final int steps;
    private final int capo;

    public ViewNodeCommand(CommandContext context, Long nodeId, String mode, int steps, int capo) {
        this.context = context;
        this.nodeId = nodeId;
        this.mode = mode;
        this.steps = steps;
        this.capo = capo;
    }

    @Override
    public RenderNodeDto execute() {
        ChordFormatStrategy strategy = resolveStrategy();

        BaseMusicElement node = context.getMusicElementRepository().findById(nodeId)
                .orElseThrow(() -> new ResourceNotFoundException("Node not found with id: " + nodeId));

        RenderTreeVisitor visitor = new RenderTreeVisitor(strategy);
        node.accept(visitor);
        return visitor.getResult();
    }

    private ChordFormatStrategy resolveStrategy() {
        String normalizedMode = (mode == null || mode.isBlank())
                ? "ORIGINAL"
                : mode.trim().toUpperCase(Locale.ROOT);

        return switch (normalizedMode) {
            case "ORIGINAL" -> new OriginalChordStrategy();
            case "TRANSPOSE" -> new TransposeChordStrategy(steps);
            case "GUITAR_CAPO" -> {
                if (capo < 0) {
                    throw new BadRequestException("Capo fret cannot be negative");
                }
                yield capo > 0 ? new GuitarCapoStrategy(capo) : new GuitarCapoStrategy();
            }
            case "PIANO_VOICING" -> new PianoVoicingStrategy();
            default -> throw new BadRequestException(
                    "Unsupported view mode: " + mode
                            + ". Allowed: ORIGINAL, TRANSPOSE, GUITAR_CAPO, PIANO_VOICING"
            );
        };
    }
}
