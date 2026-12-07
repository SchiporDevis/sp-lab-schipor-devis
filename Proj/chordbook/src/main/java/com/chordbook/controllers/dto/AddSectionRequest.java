package com.chordbook.controllers.dto;

public record AddSectionRequest(
        String name,
        Integer repeatCount
) {
}
