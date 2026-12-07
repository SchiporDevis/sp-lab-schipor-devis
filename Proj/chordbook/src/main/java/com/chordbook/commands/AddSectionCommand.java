package com.chordbook.commands;

import com.chordbook.controllers.dto.AddSectionRequest;
import com.chordbook.exceptions.BadRequestException;
import com.chordbook.exceptions.ResourceNotFoundException;
import com.chordbook.model.BaseMusicElement;
import com.chordbook.model.Song;
import com.chordbook.model.SongSection;

public class AddSectionCommand implements Command<SongSection> {

    private final CommandContext context;
    private final Long parentId;
    private final AddSectionRequest request;

    public AddSectionCommand(CommandContext context, Long parentId, AddSectionRequest request) {
        this.context = context;
        this.parentId = parentId;
        this.request = request;
    }

    @Override
    public SongSection execute() {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new BadRequestException("Section name is required");
        }
        BaseMusicElement parent = context.getMusicElementRepository().findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent node not found with id: " + parentId));

        if (!(parent instanceof Song) && !(parent instanceof SongSection)) {
            throw new BadRequestException("Sections can only be added to a SONG or SONG_SECTION, not " + parent.getElementType());
        }

        SongSection section = new SongSection(request.name().trim(), request.repeatCount());
        parent.add(section);
        return (SongSection) context.getMusicElementRepository().save(section);
    }
}
