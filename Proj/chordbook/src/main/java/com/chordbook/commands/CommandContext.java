package com.chordbook.commands;

import com.chordbook.model.BaseMusicElement;
import com.chordbook.model.Songbook;
import com.chordbook.persistence.CrudRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CommandContext {

    private final CrudRepository<Songbook, Long> songbookRepository;
    private final CrudRepository<BaseMusicElement, Long> musicElementRepository;

    public CommandContext(
            CrudRepository<Songbook, Long> songbookRepository,
            CrudRepository<BaseMusicElement, Long> musicElementRepository
    ) {
        this.songbookRepository = songbookRepository;
        this.musicElementRepository = musicElementRepository;
    }

    public CrudRepository<Songbook, Long> getSongbookRepository() {
        return songbookRepository;
    }

    public CrudRepository<BaseMusicElement, Long> getMusicElementRepository() {
        return musicElementRepository;
    }

    @Transactional
    public <T> T execute(Command<T> command) {
        return command.execute();
    }

    @Transactional(readOnly = true)
    public <T> T executeReadOnly(Command<T> command) {
        return command.execute();
    }
}
