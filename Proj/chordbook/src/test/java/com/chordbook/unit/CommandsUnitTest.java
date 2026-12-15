package com.chordbook.unit;

import com.chordbook.commands.AddSongCommand;
import com.chordbook.commands.CommandContext;
import com.chordbook.commands.CreateSongbookCommand;
import com.chordbook.commands.DeleteNodeCommand;
import com.chordbook.commands.SummarizeNodeCommand;
import com.chordbook.commands.ViewNodeCommand;
import com.chordbook.controllers.dto.AddSongRequest;
import com.chordbook.controllers.dto.CreateSongbookRequest;
import com.chordbook.exceptions.BadRequestException;
import com.chordbook.exceptions.ResourceNotFoundException;
import com.chordbook.model.BaseMusicElement;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.Instrument;
import com.chordbook.model.Song;
import com.chordbook.model.SongSection;
import com.chordbook.model.Songbook;
import com.chordbook.model.TimingBlock;
import com.chordbook.persistence.CrudRepository;
import com.chordbook.visitor.RenderNodeDto;
import com.chordbook.visitor.SummaryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommandsUnitTest {

    @Mock
    private CrudRepository<Songbook, Long> songbookRepository;

    @Mock
    private CrudRepository<BaseMusicElement, Long> musicElementRepository;

    private CommandContext commandContext;

    @BeforeEach
    void setUp() {
        commandContext = new CommandContext(songbookRepository, musicElementRepository);
    }

    @Test
    void createSongbookCommandSavesTrimmedSongbook() {
        CreateSongbookRequest request = new CreateSongbookRequest("  My Setlist  ", "Acoustic", Instrument.GUITAR);
        when(songbookRepository.save(any(Songbook.class))).thenAnswer(inv -> inv.getArgument(0));

        Songbook created = new CreateSongbookCommand(commandContext, request).execute();

        assertEquals("My Setlist", created.getTitle());
        assertEquals(Instrument.GUITAR, created.getDefaultInstrument());
        verify(songbookRepository).save(any(Songbook.class));
    }

    @Test
    void addSongCommandAddsSongToExistingSongbookAndThrowsWhenMissing() {
        Songbook songbook = new Songbook("Rock Book", "Classics", Instrument.GUITAR);
        AddSongRequest request = new AddSongRequest("Blackbird", "Beatles", "G", 94, "4/4", 0, Instrument.GUITAR);

        when(songbookRepository.findById(1L)).thenReturn(Optional.of(songbook));
        when(musicElementRepository.save(any(BaseMusicElement.class))).thenAnswer(inv -> inv.getArgument(0));

        Song saved = new AddSongCommand(commandContext, 1L, request).execute();

        assertEquals("Blackbird", saved.getTitle());
        assertEquals(1, songbook.getChildren().size());
        verify(musicElementRepository).save(saved);

        when(songbookRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> new AddSongCommand(commandContext, 999L, request).execute());
    }

    @Test
    void viewNodeCommandRendersWithStrategyAndThrowsForMissingNodeOrInvalidMode() {
        Song song = new Song("Test Song", "Artist", "G", 100, "4/4", 0, Instrument.GUITAR);
        SongSection verse = new SongSection("Verse", 1);
        verse.add(new ChordProgression("G | D | Em | C", "", "", Instrument.GUITAR));
        song.add(verse);

        when(musicElementRepository.findById(10L)).thenReturn(Optional.of(song));

        RenderNodeDto result = new ViewNodeCommand(commandContext, 10L, "TRANSPOSE", 2, 0).execute();
        assertEquals("A | E | F#m | D",
                result.getChildren().get(0).getChildren().get(0).getMetadata().get("formattedChords"));

        when(musicElementRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> new ViewNodeCommand(commandContext, 999L, "ORIGINAL", 0, 0).execute());

        assertThrows(BadRequestException.class,
                () -> new ViewNodeCommand(commandContext, 10L, "UNKNOWN_MODE", 0, 0).execute());
    }

    @Test
    void summarizeNodeCommandReturnsSummaryAndThrowsWhenNodeMissing() {
        Song song = new Song("Demo", "Artist", "C", 120, "4/4", 0, Instrument.PIANO);
        SongSection chorus = new SongSection("Chorus", 2);
        chorus.add(new ChordProgression("C | G | Am | F", "", "", Instrument.PIANO));
        chorus.add(new TimingBlock(4, null, 10, "EASY"));
        song.add(chorus);

        when(musicElementRepository.findById(5L)).thenReturn(Optional.of(song));

        SummaryDto summary = new SummarizeNodeCommand(commandContext, 5L).execute();
        assertEquals(8, summary.getTotalBars());
        assertEquals(20, summary.getTotalDurationSeconds());
        assertEquals("00:20", summary.getFormattedDuration());

        when(musicElementRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> new SummarizeNodeCommand(commandContext, 999L).execute());
    }

    @Test
    void deleteNodeCommandDeletesRootOrDetachesChildAndThrowsWhenMissing() {
        // Root node (no parent) -> deleteById
        Songbook root = new Songbook("Root", "Desc", Instrument.BOTH);
        when(musicElementRepository.findById(1L)).thenReturn(Optional.of(root));

        new DeleteNodeCommand(commandContext, 1L).execute();
        verify(musicElementRepository).deleteById(1L);

        // Child node (has parent) -> detaches from parent and saves parent
        Songbook parent = new Songbook("Parent", "Desc", Instrument.GUITAR);
        Song child = new Song("Child Song", "Artist", "G", 90, "4/4", 0, Instrument.GUITAR);
        parent.add(child);
        when(musicElementRepository.findById(2L)).thenReturn(Optional.of(child));

        new DeleteNodeCommand(commandContext, 2L).execute();
        assertEquals(0, parent.getChildren().size());
        verify(musicElementRepository).save(parent);

        // Missing node -> ResourceNotFoundException
        when(musicElementRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> new DeleteNodeCommand(commandContext, 999L).execute());
    }
}
