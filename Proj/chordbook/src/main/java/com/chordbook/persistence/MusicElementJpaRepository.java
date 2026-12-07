package com.chordbook.persistence;

import com.chordbook.model.BaseMusicElement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MusicElementJpaRepository extends JpaRepository<BaseMusicElement, Long> {
}
