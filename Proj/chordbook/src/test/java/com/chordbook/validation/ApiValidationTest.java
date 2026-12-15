package com.chordbook.validation;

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

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testchordbookvalidation;DB_CLOSE_DELAY=-1"
})
class ApiValidationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void rejectsInvalidSongbookAndSongInputsWith400() throws Exception {
        // Blank songbook title
        mockMvc.perform(post("/api/songbooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.title", notNullValue()));

        // Create a valid songbook to test song validation against it
        long songbookId = createSongbook("Validation Book");

        // Blank song title
        mockMvc.perform(post("/api/songbooks/{id}/songs", songbookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "bpm": 100,
                                  "capoFret": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title", notNullValue()));

        // BPM <= 0 (zero and negative)
        mockMvc.perform(post("/api/songbooks/{id}/songs", songbookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Bad BPM Zero",
                                  "bpm": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.bpm", notNullValue()));

        mockMvc.perform(post("/api/songbooks/{id}/songs", songbookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Bad BPM Negative",
                                  "bpm": -15
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.bpm", notNullValue()));

        // capoFret > 12 and < 0
        mockMvc.perform(post("/api/songbooks/{id}/songs", songbookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Bad Capo High",
                                  "bpm": 100,
                                  "capoFret": 15
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.capoFret", notNullValue()));

        mockMvc.perform(post("/api/songbooks/{id}/songs", songbookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Bad Capo Negative",
                                  "bpm": 100,
                                  "capoFret": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.capoFret", notNullValue()));
    }

    @Test
    void rejectsInvalidSectionElementAndViewModeWith400() throws Exception {
        long songbookId = createSongbook("Section & Leaf Validation Book");
        long songId = createSong(songbookId, "Valid Song");
        long sectionId = createSection(songId, "Verse 1", 1);

        // Blank section name
        mockMvc.perform(post("/api/nodes/{id}/sections", songId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  ",
                                  "repeatCount": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name", notNullValue()));

        // repeatCount <= 0
        mockMvc.perform(post("/api/nodes/{id}/sections", songId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Chorus",
                                  "repeatCount": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.repeatCount", notNullValue()));

        // bars <= 0
        mockMvc.perform(post("/api/nodes/{id}/elements", sectionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "TIMING_BLOCK",
                                  "bars": 0,
                                  "durationSeconds": 10,
                                  "difficulty": "3"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.bars", notNullValue()));

        // difficulty outside 1..5 / EASY|MEDIUM|HARD
        mockMvc.perform(post("/api/nodes/{id}/elements", sectionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "TIMING_BLOCK",
                                  "bars": 4,
                                  "durationSeconds": 10,
                                  "difficulty": "9"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.difficulty", notNullValue()));

        // Invalid element type
        mockMvc.perform(post("/api/nodes/{id}/elements", sectionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "UNKNOWN_LEAF"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        // Invalid view mode
        mockMvc.perform(get("/api/nodes/{id}/view", songbookId)
                        .param("mode", "INVALID_MODE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    @Test
    void returns404NotFoundForNonExistentNodeIds() throws Exception {
        long missingId = 999999L;

        mockMvc.perform(get("/api/nodes/{id}/view", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(get("/api/nodes/{id}/summary", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(delete("/api/nodes/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(post("/api/songbooks/{id}/songs", missingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Orphan Song",
                                  "bpm": 100,
                                  "capoFret": 0
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(post("/api/nodes/{id}/sections", missingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Orphan Section",
                                  "repeatCount": 1
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void validEndToEndLifecycleCreateViewSummaryDelete() throws Exception {
        long songbookId = createSongbook("E2E Validation Setlist");
        long songId = createSong(songbookId, "E2E Song");
        long sectionId = createSection(songId, "Chorus", 2);

        mockMvc.perform(post("/api/nodes/{id}/elements", sectionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "CHORD_PROGRESSION",
                                  "chords": "G | D/F# | Em7 | Cadd9",
                                  "lyricLine": "Validated line",
                                  "instrument": "GUITAR"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/nodes/{id}/elements", sectionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "TIMING_BLOCK",
                                  "bars": 4,
                                  "durationSeconds": 15,
                                  "difficulty": "3"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/nodes/{id}/view", songbookId).param("mode", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("E2E Validation Setlist")))
                .andExpect(jsonPath("$.children[0].children[0].children[0].metadata.formattedChords",
                        is("G | D/F# | Em7 | Cadd9")));

        mockMvc.perform(get("/api/nodes/{id}/summary", songbookId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSongs", is(1)))
                .andExpect(jsonPath("$.totalSections", is(1)))
                .andExpect(jsonPath("$.totalBars", is(8)))
                .andExpect(jsonPath("$.formattedDuration", is("00:30")));

        mockMvc.perform(delete("/api/nodes/{id}", songbookId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/nodes/{id}/view", songbookId))
                .andExpect(status().isNotFound());
    }

    private long createSongbook(String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/songbooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "description": "Test description",
                                  "defaultInstrument": "GUITAR"
                                }
                                """.formatted(title)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long createSong(long songbookId, String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/songbooks/{id}/songs", songbookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "artist": "Test Artist",
                                  "originalKey": "G",
                                  "bpm": 100,
                                  "timeSignature": "4/4",
                                  "capoFret": 0,
                                  "instrument": "GUITAR"
                                }
                                """.formatted(title)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long createSection(long parentId, String name, int repeatCount) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/nodes/{id}/sections", parentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "repeatCount": %d
                                }
                                """.formatted(name, repeatCount)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long extractId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
