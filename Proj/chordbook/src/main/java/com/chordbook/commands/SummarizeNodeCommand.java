package com.chordbook.commands;

import com.chordbook.exceptions.ResourceNotFoundException;
import com.chordbook.model.BaseMusicElement;
import com.chordbook.visitor.SongbookSummaryVisitor;
import com.chordbook.visitor.SummaryDto;

public class SummarizeNodeCommand implements Command<SummaryDto> {

    private final CommandContext context;
    private final Long nodeId;

    public SummarizeNodeCommand(CommandContext context, Long nodeId) {
        this.context = context;
        this.nodeId = nodeId;
    }

    @Override
    public SummaryDto execute() {
        BaseMusicElement node = context.getMusicElementRepository().findById(nodeId)
                .orElseThrow(() -> new ResourceNotFoundException("Node not found with id: " + nodeId));

        SongbookSummaryVisitor visitor = new SongbookSummaryVisitor();
        node.accept(visitor);
        return visitor.getSummary();
    }
}
