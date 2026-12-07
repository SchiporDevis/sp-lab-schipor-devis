package com.chordbook.commands;

import com.chordbook.model.Songbook;

import java.util.List;

public class GetAllSongbooksCommand implements Command<List<Songbook>> {

    private final CommandContext context;

    public GetAllSongbooksCommand(CommandContext context) {
        this.context = context;
    }

    @Override
    public List<Songbook> execute() {
        return context.getSongbookRepository().findAll();
    }
}
