package com.chordbook.persistence;

import com.chordbook.model.Songbook;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@Primary
public class SongbookRepositoryAdapter implements CrudRepository<Songbook, Long> {

    private final SongbookJpaRepository songbookJpaRepository;

    public SongbookRepositoryAdapter(SongbookJpaRepository songbookJpaRepository) {
        this.songbookJpaRepository = songbookJpaRepository;
    }

    public SongbookJpaRepository getJpaRepository() {
        return songbookJpaRepository;
    }

    @Override
    public Songbook save(Songbook entity) {
        return songbookJpaRepository.save(entity);
    }

    @Override
    public Optional<Songbook> findById(Long id) {
        return songbookJpaRepository.findById(id);
    }

    @Override
    public List<Songbook> findAll() {
        return songbookJpaRepository.findAll();
    }

    @Override
    public void deleteById(Long id) {
        songbookJpaRepository.deleteById(id);
    }
}
