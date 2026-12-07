package com.chordbook.commands;

import com.chordbook.controllers.dto.CreateSongbookRequest;
import com.chordbook.exceptions.BadRequestException;
import com.chordbook.model.Songbook;

public class CreateSongbookCommand implements Command<Songbook> {

    private final CommandContext context;
    private final CreateSongbookRequest request;

    public CreateSongbookCommand(CommandContext context, CreateSongbookRequest request) {
        this.context = context;
        this.request = request;
    }

    @Override
    public Songbook execute() {
        if (request == null || request.title() == null || request.title().isBlank()) {
            throw new BadRequestException("Songbook title is required");
        }
        Songbook songbook = new Songbook(
                request.title().trim(),
                request.description(),
                request.defaultInstrument()
        );
        return context.getSongbookRepository().save(songbook);
    }
}
