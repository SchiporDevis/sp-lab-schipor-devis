package com.chordbook.controllers;

import com.chordbook.commands.AddLeafElementCommand;
import com.chordbook.commands.AddSectionCommand;
import com.chordbook.commands.CommandContext;
import com.chordbook.commands.DeleteNodeCommand;
import com.chordbook.commands.SummarizeNodeCommand;
import com.chordbook.commands.ViewNodeCommand;
import com.chordbook.controllers.dto.AddLeafElementRequest;
import com.chordbook.controllers.dto.AddSectionRequest;
import com.chordbook.model.BaseMusicElement;
import com.chordbook.model.SongSection;
import com.chordbook.visitor.RenderNodeDto;
import com.chordbook.visitor.SummaryDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/nodes")
public class NodesController {

    private final CommandContext commandContext;

    public NodesController(CommandContext commandContext) {
        this.commandContext = commandContext;
    }

    @PostMapping("/{parentId}/sections")
    public ResponseEntity<SongSection> addSection(
            @PathVariable Long parentId,
            @Valid @RequestBody AddSectionRequest request
    ) {
        SongSection created = commandContext.execute(new AddSectionCommand(commandContext, parentId, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{sectionId}/elements")
    public ResponseEntity<BaseMusicElement> addLeafElement(
            @PathVariable Long sectionId,
            @Valid @RequestBody AddLeafElementRequest request
    ) {
        BaseMusicElement created = commandContext.execute(new AddLeafElementCommand(commandContext, sectionId, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{nodeId}/view")
    public ResponseEntity<RenderNodeDto> viewNode(
            @PathVariable Long nodeId,
            @RequestParam(defaultValue = "ORIGINAL") String mode,
            @RequestParam(defaultValue = "0") int steps,
            @RequestParam(defaultValue = "0") int capo
    ) {
        RenderNodeDto rendered = commandContext.executeReadOnly(
                new ViewNodeCommand(commandContext, nodeId, mode, steps, capo)
        );
        return ResponseEntity.ok(rendered);
    }

    @GetMapping("/{nodeId}/summary")
    public ResponseEntity<SummaryDto> summarizeNode(@PathVariable Long nodeId) {
        SummaryDto summary = commandContext.executeReadOnly(new SummarizeNodeCommand(commandContext, nodeId));
        return ResponseEntity.ok(summary);
    }

    @DeleteMapping("/{nodeId}")
    public ResponseEntity<Void> deleteNode(@PathVariable Long nodeId) {
        commandContext.execute(new DeleteNodeCommand(commandContext, nodeId));
        return ResponseEntity.noContent().build();
    }
}
