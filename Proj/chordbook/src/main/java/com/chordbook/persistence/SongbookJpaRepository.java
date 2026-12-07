package com.chordbook.persistence;

import com.chordbook.model.Songbook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SongbookJpaRepository extends JpaRepository<Songbook, Long> {
}
