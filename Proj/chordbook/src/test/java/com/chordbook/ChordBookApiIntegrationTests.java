package com.chordbook;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testchordbookapi;DB_CLOSE_DELAY=-1"
})
class ChordBookApiIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void fullApiFlowAddViewSummaryAndDelete() throws Exception {
        // 1. Seeded demo songbook (Colinde Chill) is returned by GET /api/songbooks
        MvcResult seededListResult = mockMvc.perform(get("/api/songbooks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].title", is("Colinde Chill — Chitară & Pian")))
                .andExpect(jsonPath("$[0].children", hasSize(3)))
                .andReturn();
        long seededSongbookId = objectMapper.readTree(seededListResult.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        // Verify <summary> and <view> work cleanly on the seeded carols songbook
        mockMvc.perform(get("/api/nodes/{nodeId}/summary", seededSongbookId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSongs", is(3)))
                .andExpect(jsonPath("$.totalBars", is(156)))
                .andExpect(jsonPath("$.totalDurationSeconds", is(447)))
                .andExpect(jsonPath("$.formattedDuration", is("07:27")));

        mockMvc.perform(get("/api/nodes/{nodeId}/view", seededSongbookId)
                        .param("mode", "GUITAR_CAPO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.children[1].children[0].children[0].metadata.formattedChords",
                        is("G | G | D7 | G")))
                .andExpect(jsonPath("$.children[2].children[0].children[0].metadata.formattedChords",
                        is("Am | Dm | E7 | Am")));

        // 2. <add> Create songbook
        MvcResult songbookResult = mockMvc.perform(post("/api/songbooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Acoustic Session",
                                  "description": "Live campfire setlist",
                                  "defaultInstrument": "GUITAR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title", is("Acoustic Session")))
                .andReturn();
        long songbookId = extractId(songbookResult);

        // 3. <add> Add song to songbook (originalKey A, capoFret 2)
        MvcResult songResult = mockMvc.perform(post("/api/songbooks/{songbookId}/songs", songbookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Wonderwall Demo",
                                  "artist": "Test Artist",
                                  "originalKey": "A",
                                  "bpm": 90,
                                  "timeSignature": "4/4",
                                  "capoFret": 2,
                                  "instrument": "GUITAR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title", is("Wonderwall Demo")))
                .andReturn();
        long songId = extractId(songResult);

        // 4. <add> Add main section to song (repeatCount = 2)
        MvcResult verseResult = mockMvc.perform(post("/api/nodes/{parentId}/sections", songId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Verse 1",
                                  "repeatCount": 2
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("Verse 1")))
                .andReturn();
        long verseId = extractId(verseResult);

        // 5. <add> Add sub-section inside section
        MvcResult subSectionResult = mockMvc.perform(post("/api/nodes/{parentId}/sections", verseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Pre-Chorus Tag",
                                  "repeatCount": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Pre-Chorus Tag")))
                .andReturn();
        long subSectionId = extractId(subSectionResult);

        // 6. <add> Add all 4 leaf element types to Verse 1
        mockMvc.perform(post("/api/nodes/{sectionId}/elements", verseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "CHORD_PROGRESSION",
                                  "chords": "A | E | F#m | D",
                                  "lyricLine": "Sample lyric line",
                                  "rhythmPattern": "D DU UDU",
                                  "instrument": "GUITAR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.elementType", is("CHORD_PROGRESSION")));

        mockMvc.perform(post("/api/nodes/{sectionId}/elements", verseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "CHORD_DIAGRAM",
                                  "chordName": "A",
                                  "instrument": "GUITAR",
                                  "imageUrl": "/images/chords/guitar-A.svg",
                                  "fingeringNotation": "x02220"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.elementType", is("CHORD_DIAGRAM_PROXY")));

        mockMvc.perform(post("/api/nodes/{sectionId}/elements", verseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "EAR_NOTE",
                                  "category": "Dynamics",
                                  "content": "Palm mute on the first two bars"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.elementType", is("EAR_NOTE")));

        mockMvc.perform(post("/api/nodes/{sectionId}/elements", verseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "TIMING_BLOCK",
                                  "bars": 4,
                                  "durationSeconds": 12,
                                  "difficulty": "EASY"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.elementType", is("TIMING_BLOCK")));

        // 7. <view> ORIGINAL mode on full songbook (triggers lazy diagram loading)
        mockMvc.perform(get("/api/nodes/{nodeId}/view", songbookId)
                        .param("mode", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type", is("SONGBOOK")))
                .andExpect(jsonPath("$.title", is("Acoustic Session")))
                .andExpect(jsonPath("$.children[0].type", is("SONG")))
                .andExpect(jsonPath("$.children[0].children[0].type", is("SONG_SECTION")))
                .andExpect(jsonPath("$.children[0].children[0].children[1].metadata.formattedChords", is("A | E | F#m | D")))
                .andExpect(jsonPath("$.children[0].children[0].children[2].metadata.loaded", is(true)));

        // 8. <view> TRANSPOSE mode (+2 semitones: A|E|F#m|D -> B|F#|G#m|E)
        mockMvc.perform(get("/api/nodes/{nodeId}/view", songId)
                        .param("mode", "TRANSPOSE")
                        .param("steps", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.children[0].children[1].metadata.formattedChords", is("B | F# | G#m | E")));

        // 9. <view> GUITAR_CAPO mode using song's capoFret=2 (A|E|F#m|D -> G|D|Em|C)
        mockMvc.perform(get("/api/nodes/{nodeId}/view", songId)
                        .param("mode", "GUITAR_CAPO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.children[0].children[1].metadata.formattedChords", is("G | D | Em | C")));

        // 10. <view> PIANO_VOICING mode
        mockMvc.perform(get("/api/nodes/{nodeId}/view", songId)
                        .param("mode", "PIANO_VOICING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.children[0].children[1].metadata.formattedChords",
                        is("A (LH: A) | E (LH: E) | F#m (LH: F#) | D (LH: D)")));

        // 11. <summary> on songbook (repeatCount = 2 doubles bars & duration)
        mockMvc.perform(get("/api/nodes/{nodeId}/summary", songbookId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetType", is("SONGBOOK")))
                .andExpect(jsonPath("$.totalSongs", is(1)))
                .andExpect(jsonPath("$.totalSections", is(2)))
                .andExpect(jsonPath("$.totalElements", is(4)))
                .andExpect(jsonPath("$.totalBars", is(8)))
                .andExpect(jsonPath("$.totalDurationSeconds", is(24)))
                .andExpect(jsonPath("$.formattedDuration", is("00:24")))
                .andExpect(jsonPath("$.uniqueChords", contains("A", "E", "F#m", "D")));

        // 12. DELETE sub-section and verify updated summary + 404 on deleted node
        mockMvc.perform(delete("/api/nodes/{nodeId}", subSectionId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/nodes/{nodeId}/summary", subSectionId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/nodes/{nodeId}/summary", songbookId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSections", is(1)));

        // 13. DELETE whole songbook and verify subtree is gone
        mockMvc.perform(delete("/api/nodes/{nodeId}", songbookId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/nodes/{nodeId}/view", songbookId))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/nodes/{nodeId}/summary", songId))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsClean404And400Responses() throws Exception {
        // 404 on missing nodes
        mockMvc.perform(get("/api/nodes/999999/view"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(get("/api/nodes/999999/summary"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(delete("/api/nodes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        // 400 on blank songbook title
        mockMvc.perform(post("/api/songbooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        // 400 on invalid view mode
        mockMvc.perform(get("/api/nodes/1/view")
                        .param("mode", "INVALID_MODE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    private long extractId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
