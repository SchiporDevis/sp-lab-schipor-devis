package com.chordbook.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(
        name = "music_elements",
        indexes = @Index(name = "idx_music_elements_parent_id", columnList = "parent_id")
)
@Inheritance(strategy = InheritanceType.JOINED)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public abstract class BaseMusicElement implements MusicElement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    @JsonIgnore
    private BaseMusicElement parent;

    @Column(name = "order_index")
    private Integer orderIndex;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC, id ASC")
    @BatchSize(size = 100)
    private List<BaseMusicElement> children = new ArrayList<>();

    protected BaseMusicElement() {
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    @JsonIgnore
    public BaseMusicElement getParent() {
        return parent;
    }

    public void setParent(BaseMusicElement parent) {
        this.parent = parent;
    }

    @Override
    public Integer getOrderIndex() {
        return orderIndex;
    }

    @Override
    public void setOrderIndex(Integer orderIndex) {
        this.orderIndex = orderIndex;
    }

    @Override
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public List<MusicElement> getChildren() {
        return Collections.unmodifiableList(children);
    }

    protected void addChild(MusicElement element) {
        if (!(element instanceof BaseMusicElement child)) {
            throw new IllegalArgumentException("Element must extend BaseMusicElement");
        }
        if (child.getOrderIndex() == null) {
            child.setOrderIndex(children.size());
        }
        child.setParent(this);
        children.add(child);
    }

    protected void removeChild(MusicElement element) {
        if (element instanceof BaseMusicElement child && children.remove(child)) {
            child.setParent(null);
        }
    }

    protected MusicElement getChild(int index) {
        return children.get(index);
    }

    @Override
    public void add(MusicElement element) {
        throw new UnsupportedOperationException(getElementType() + " does not support child elements");
    }

    @Override
    public void remove(MusicElement element) {
        throw new UnsupportedOperationException(getElementType() + " does not support child elements");
    }

    @Override
    public MusicElement get(int index) {
        throw new UnsupportedOperationException(getElementType() + " does not support child elements");
    }
}
