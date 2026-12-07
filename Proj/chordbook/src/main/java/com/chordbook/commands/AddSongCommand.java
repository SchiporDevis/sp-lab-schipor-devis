package com.chordbook.commands;

import com.chordbook.controllers.dto.AddSongRequest;
import com.chordbook.exceptions.BadRequestException;
import com.chordbook.exceptions.ResourceNotFoundException;
import com.chordbook.model.Song;
import com.chordbook.model.Songbook;

public class AddSongCommand implements Command<Song> {

    private final CommandContext context;
    private final Long songbookId;
    private final AddSongRequest request;

    public AddSongCommand(CommandContext context, Long songbookId, AddSongRequest request) {
        this.context = context;
        this.songbookId = songbookId;
        this.request = request;
    }

    @Override
    public Song execute() {
        if (request == null || request.title() == null || request.title().isBlank()) {
            throw new BadRequestException("Song title is required");
        }
        Songbook songbook = context.getSongbookRepository().findById(songbookId)
                .orElseThrow(() -> new ResourceNotFoundException("Songbook not found with id: " + songbookId));

        Song song = new Song(
                request.title().trim(),
                request.artist(),
                request.originalKey(),
                request.bpm(),
                request.timeSignature(),
                request.capoFret(),
                request.instrument()
        );
        songbook.add(song);
        return (Song) context.getMusicElementRepository().save(song);
    }
}
