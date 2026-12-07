package com.chordbook.model;

import com.chordbook.visitor.MusicVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "song_sections")
public class SongSection extends BaseMusicElement {

    private String name;

    private Integer repeatCount = 1;

    public SongSection() {
    }

    public SongSection(String name) {
        this(name, 1);
    }

    public SongSection(String name, Integer repeatCount) {
        this.name = name;
        this.repeatCount = (repeatCount != null && repeatCount > 0) ? repeatCount : 1;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getRepeatCount() {
        return repeatCount;
    }

    public void setRepeatCount(Integer repeatCount) {
        this.repeatCount = (repeatCount != null && repeatCount > 0) ? repeatCount : 1;
    }

    @Override
    public void add(MusicElement element) {
        addChild(element);
    }

    @Override
    public void remove(MusicElement element) {
        removeChild(element);
    }

    @Override
    public MusicElement get(int index) {
        return getChild(index);
    }

    @Override
    public void accept(MusicVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public String getElementType() {
        return "SONG_SECTION";
    }
}
