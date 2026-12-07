package com.chordbook.model;

import com.chordbook.visitor.MusicVisitor;

import java.util.List;

public interface MusicElement {

    Long getId();

    Integer getOrderIndex();

    void setOrderIndex(Integer orderIndex);

    void add(MusicElement element);

    void remove(MusicElement element);

    MusicElement get(int index);

    List<MusicElement> getChildren();

    void accept(MusicVisitor visitor);

    String getElementType();
}
