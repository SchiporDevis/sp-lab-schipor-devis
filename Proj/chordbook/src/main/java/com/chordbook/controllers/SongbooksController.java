package com.chordbook.controllers;

import com.chordbook.commands.AddSongCommand;
import com.chordbook.commands.CommandContext;
import com.chordbook.commands.CreateSongbookCommand;
import com.chordbook.commands.GetAllSongbooksCommand;
import com.chordbook.controllers.dto.AddSongRequest;
import com.chordbook.controllers.dto.CreateSongbookRequest;
import com.chordbook.model.Song;
import com.chordbook.model.Songbook;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/songbooks")
public class SongbooksController {

    private final CommandContext commandContext;

    public SongbooksController(CommandContext commandContext) {
        this.commandContext = commandContext;
    }

    @GetMapping
    public ResponseEntity<List<Songbook>> getAllSongbooks() {
        List<Songbook> songbooks = commandContext.executeReadOnly(new GetAllSongbooksCommand(commandContext));
        return ResponseEntity.ok(songbooks);
    }

    @PostMapping
    public ResponseEntity<Songbook> createSongbook(@Valid @RequestBody CreateSongbookRequest request) {
        Songbook created = commandContext.execute(new CreateSongbookCommand(commandContext, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{songbookId}/songs")
    public ResponseEntity<Song> addSong(
            @PathVariable Long songbookId,
            @Valid @RequestBody AddSongRequest request
    ) {
        Song created = commandContext.execute(new AddSongCommand(commandContext, songbookId, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
