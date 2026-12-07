package com.chordbook;

import com.chordbook.model.ChordDiagram;
import com.chordbook.model.ChordDiagramProxy;
import com.chordbook.model.ChordProgression;
import com.chordbook.model.EarNote;
import com.chordbook.model.Instrument;
import com.chordbook.model.TimingBlock;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChordDiagramProxyTest {

    @Test
    void proxyLoadsRealDiagramLazilyOnlyOnRender() throws Exception {
        ChordDiagramProxy proxy = new ChordDiagramProxy(
                "Em",
                Instrument.GUITAR,
                "/images/chords/guitar-Em.svg",
                "022000"
        );

        // Metadata access must NOT load the real diagram (e.g. during <summary>)
        assertEquals("Em", proxy.getChordName());
        assertEquals(Instrument.GUITAR, proxy.getInstrument());
        assertEquals("/images/chords/guitar-Em.svg", proxy.getImageUrl());
        assertEquals("022000", proxy.getFingeringNotation());
        assertFalse(proxy.isLoaded());
        assertNull(proxy.getRealDiagram());

        // JSON serialization must NOT trigger lazy loading or expose realDiagram
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(proxy);
        assertTrue(json.contains("Em"));
        assertFalse(json.contains("realDiagram"));
        assertFalse(proxy.isLoaded());

        // Explicit rendering triggers lazy loading once and caches the real diagram
        String rendered = proxy.renderImageContent();
        assertTrue(proxy.isLoaded());
        assertNotNull(proxy.getRealDiagram());
        assertTrue(rendered.contains("data-chord=\"Em\""));
        assertTrue(rendered.contains("data-fingering=\"022000\""));

        ChordDiagram firstInstance = proxy.loadDiagram();
        ChordDiagram secondInstance = proxy.loadDiagram();
        assertSame(firstInstance, secondInstance);
    }

    @Test
    void leafElementsRejectChildOperations() {
        ChordDiagramProxy proxy = new ChordDiagramProxy("G", Instrument.GUITAR, "/g.svg", "320003");
        ChordProgression progression = new ChordProgression("G | D | Em | C", "", "D DU UDU", Instrument.GUITAR);
        EarNote note = new EarNote("Cue", "Start on beat 1");
        TimingBlock timing = new TimingBlock(4, null, 12, "EASY");

        assertThrows(UnsupportedOperationException.class, () -> proxy.add(note));
        assertThrows(UnsupportedOperationException.class, () -> progression.add(timing));
        assertThrows(UnsupportedOperationException.class, () -> note.remove(timing));
        assertThrows(UnsupportedOperationException.class, () -> timing.get(0));
    }
}
