package com.chordbook.commands;

import com.chordbook.exceptions.ResourceNotFoundException;
import com.chordbook.model.BaseMusicElement;

public class DeleteNodeCommand implements Command<Void> {

    private final CommandContext context;
    private final Long nodeId;

    public DeleteNodeCommand(CommandContext context, Long nodeId) {
        this.context = context;
        this.nodeId = nodeId;
    }

    @Override
    public Void execute() {
        BaseMusicElement node = context.getMusicElementRepository().findById(nodeId)
                .orElseThrow(() -> new ResourceNotFoundException("Node not found with id: " + nodeId));

        BaseMusicElement parent = node.getParent();
        if (parent != null) {
            parent.remove(node);
            context.getMusicElementRepository().save(parent);
        } else {
            context.getMusicElementRepository().deleteById(nodeId);
        }
        return null;
    }
}
