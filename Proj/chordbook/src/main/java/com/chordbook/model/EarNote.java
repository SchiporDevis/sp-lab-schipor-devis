package com.chordbook.model;

import com.chordbook.visitor.MusicVisitor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "ear_notes")
public class EarNote extends BaseMusicElement {

    private String category;

    @Column(length = 2000)
    private String content;

    public EarNote() {
    }

    public EarNote(String category, String content) {
        this.category = category;
        this.content = content;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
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
        return "EAR_NOTE";
    }
}
