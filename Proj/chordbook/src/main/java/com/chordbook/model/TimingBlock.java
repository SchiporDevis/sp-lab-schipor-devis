package com.chordbook.model;

import com.chordbook.visitor.MusicVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "timing_blocks")
public class TimingBlock extends BaseMusicElement {

    private Integer bars;

    private Integer bpmOverride;

    private Integer durationSeconds;

    private String difficulty;

    public TimingBlock() {
    }

    public TimingBlock(Integer bars, Integer bpmOverride, Integer durationSeconds, String difficulty) {
        this.bars = bars;
        this.bpmOverride = bpmOverride;
        this.durationSeconds = durationSeconds;
        this.difficulty = difficulty;
    }

    public Integer getBars() {
        return bars;
    }

    public void setBars(Integer bars) {
        this.bars = bars;
    }

    public Integer getBpmOverride() {
        return bpmOverride;
    }

    public void setBpmOverride(Integer bpmOverride) {
        this.bpmOverride = bpmOverride;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    @Override
    public List<MusicElement> getChildren() {
        return Collections.emptyList();
    }

    @Override
    public void accept(MusicVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public String getElementType() {
        return "TIMING_BLOCK";
    }
}
