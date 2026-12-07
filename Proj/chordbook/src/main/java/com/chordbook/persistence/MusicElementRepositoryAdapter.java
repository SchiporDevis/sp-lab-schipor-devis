package com.chordbook.persistence;

import com.chordbook.model.BaseMusicElement;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@Primary
public class MusicElementRepositoryAdapter implements CrudRepository<BaseMusicElement, Long> {

    private final MusicElementJpaRepository musicElementJpaRepository;

    public MusicElementRepositoryAdapter(MusicElementJpaRepository musicElementJpaRepository) {
        this.musicElementJpaRepository = musicElementJpaRepository;
    }

    public MusicElementJpaRepository getJpaRepository() {
        return musicElementJpaRepository;
    }

    @Override
    public BaseMusicElement save(BaseMusicElement entity) {
        return musicElementJpaRepository.save(entity);
    }

    @Override
    public Optional<BaseMusicElement> findById(Long id) {
        return musicElementJpaRepository.findById(id);
    }

    @Override
    public List<BaseMusicElement> findAll() {
        return musicElementJpaRepository.findAll();
    }

    @Override
    public void deleteById(Long id) {
        musicElementJpaRepository.deleteById(id);
    }
}
