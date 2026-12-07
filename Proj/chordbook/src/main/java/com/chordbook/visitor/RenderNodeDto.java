package com.chordbook.visitor;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hierarchical JSON-ready DTO produced by {@link RenderTreeVisitor} for the {@code <view>} operation.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RenderNodeDto {

    private final Long id;
    private final String type;
    private final String title;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private final Map<String, Object> metadata = new LinkedHashMap<>();

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private final List<RenderNodeDto> children = new ArrayList<>();

    public RenderNodeDto(Long id, String type, String title) {
        this.id = id;
        this.type = type;
        this.title = title;
    }

    public Long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public Map<String, Object> getMetadata() {
        return Collections.unmodifiableMap(metadata);
    }

    public List<RenderNodeDto> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public void putMetadata(String key, Object value) {
        if (value != null) {
            metadata.put(key, value);
        }
    }

    public void addChild(RenderNodeDto child) {
        children.add(child);
    }
}
