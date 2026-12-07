(() => {
    "use strict";

    const ICONS = {
        chevron: `<svg class="icon icon-xs" viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M6.25 4.25 10 8l-3.75 3.75" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
        plus: `<svg class="icon icon-xs" viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M8 3.25v9.5M3.25 8h9.5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>`,
        trash: `<svg class="icon icon-xs" viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M3.5 4.5h9M6 4.5V3.25h4V4.5M5 4.5l.5 8.25h5L11 4.5" stroke="currentColor" stroke-width="1.35" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
        close: `<svg class="icon icon-xs" viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M4.5 4.5l7 7M11.5 4.5l-7 7" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>`,
        note: `<svg class="icon icon-xs ear-note-icon" viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M3 4.5h10M3 8h7.5M3 11.5h5.5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>`,
        diagram: `<svg class="icon icon-xs" viewBox="0 0 16 16" fill="none" aria-hidden="true"><rect x="3" y="2.5" width="10" height="11" rx="1.5" stroke="currentColor" stroke-width="1.35"/><path d="M6.33 2.5v11M9.67 2.5v11M3 6.2h10M3 9.8h10" stroke="currentColor" stroke-width="1.1"/></svg>`,
        piano: `<svg class="icon icon-xs" viewBox="0 0 16 16" fill="none" aria-hidden="true"><rect x="2" y="3" width="12" height="10" rx="1.5" stroke="currentColor" stroke-width="1.35"/><path d="M6 3v10M10 3v10" stroke="currentColor" stroke-width="1.1"/><rect x="4.6" y="3" width="2.4" height="5.5" rx="0.5" fill="currentColor"/><rect x="9" y="3" width="2.4" height="5.5" rx="0.5" fill="currentColor"/></svg>`,
        subSection: `<svg class="icon icon-xs" viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M4 3.5v6.25a1.25 1.25 0 0 0 1.25 1.25H12M9.5 8.5 12 11l-2.5 2.5" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"/></svg>`
    };

    const state = {
        songbooks: [],
        expandedSongbookIds: new Set(),
        selectedSongbookId: null,
        selectedSongId: null, // null -> Songbook overview; id -> Song chord sheet
        songbookTree: null,
        activeSongTree: null,
        activeSummary: null,
        drawerSummary: null,
        summaryTargetId: null,
        drawerOpen: false,
        mode: "ORIGINAL",
        steps: 0,
        capo: 0,
        openDiagramIds: new Set(),
        inlineSectionParentId: null
    };

    const dom = {
        sidebar: document.getElementById("sidebar"),
        sidebarScrim: document.getElementById("sidebarScrim"),
        mobileMenuBtn: document.getElementById("mobileMenuBtn"),
        brandHomeLink: document.getElementById("brandHomeLink"),
        toggleNewSongbookBtn: document.getElementById("toggleNewSongbookBtn"),
        newSongbookForm: document.getElementById("newSongbookForm"),
        cancelNewSongbookBtn: document.getElementById("cancelNewSongbookBtn"),
        sbTitle: document.getElementById("sbTitle"),
        sbDescription: document.getElementById("sbDescription"),
        sbInstrument: document.getElementById("sbInstrument"),
        treeNav: document.getElementById("treeNav"),
        breadcrumb: document.getElementById("breadcrumb"),
        modeSelect: document.getElementById("modeSelect"),
        transposeControl: document.getElementById("transposeControl"),
        stepsMinusBtn: document.getElementById("stepsMinusBtn"),
        stepsPlusBtn: document.getElementById("stepsPlusBtn"),
        stepsValue: document.getElementById("stepsValue"),
        capoControl: document.getElementById("capoControl"),
        capoSelect: document.getElementById("capoSelect"),
        openSummaryBtn: document.getElementById("openSummaryBtn"),
        canvasInner: document.getElementById("canvasInner"),
        drawerBackdrop: document.getElementById("drawerBackdrop"),
        summaryDrawer: document.getElementById("summaryDrawer"),
        closeDrawerBtn: document.getElementById("closeDrawerBtn"),
        drawerBody: document.getElementById("drawerBody"),
        modalBackdrop: document.getElementById("modalBackdrop"),
        modalTitle: document.getElementById("modalTitle"),
        modalBody: document.getElementById("modalBody"),
        modalCloseBtn: document.getElementById("modalCloseBtn"),
        toast: document.getElementById("toast")
    };

    let toastTimer = null;

    // --- Utilities ---

    async function api(url, options = {}) {
        const res = await fetch(url, {
            headers: { "Content-Type": "application/json" },
            ...options
        });
        if (res.status === 204) return null;
        const text = await res.text();
        const data = text ? JSON.parse(text) : null;
        if (!res.ok) {
            throw new Error((data && data.message) || `Request failed (${res.status})`);
        }
        return data;
    }

    function escapeHtml(val) {
        return String(val ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function formatInstrument(inst) {
        const map = { GUITAR: "Guitar", PIANO: "Piano", BOTH: "Guitar & Piano" };
        return map[inst] || "";
    }

    function formatDifficulty(diff) {
        if (!diff) return "";
        const lower = String(diff).toLowerCase();
        return lower.charAt(0).toUpperCase() + lower.slice(1);
    }

    function formatSeconds(sec) {
        if (sec == null) return "";
        const total = Math.max(0, Number(sec));
        const m = Math.floor(total / 60);
        const s = total % 60;
        return `${m}:${String(s).padStart(2, "0")}`;
    }

    function formatElementTypeLabel(type) {
        const map = {
            CHORD_PROGRESSION: "Chord progressions",
            CHORD_DIAGRAM: "Chord diagrams",
            CHORD_DIAGRAM_PROXY: "Chord diagrams (lazy)",
            EAR_NOTE: "Ear notes",
            TIMING_BLOCK: "Timing blocks"
        };
        return map[type] || type;
    }

    function showToast(message, isError = false) {
        dom.toast.textContent = message;
        dom.toast.classList.toggle("error", isError);
        dom.toast.classList.remove("hidden");
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => dom.toast.classList.add("hidden"), 3200);
    }

    function closeMobileSidebar() {
        dom.sidebar.classList.remove("is-open");
        dom.sidebarScrim.classList.add("hidden");
    }

    // --- Data Loading ---

    async function loadLibrary({ songbookId = null, songId = undefined, autoSelectFirstSong = false } = {}) {
        try {
            const list = await api("/api/songbooks");
            state.songbooks = Array.isArray(list) ? list : [];

            if (state.songbooks.length === 0) {
                state.selectedSongbookId = null;
                state.selectedSongId = null;
                state.songbookTree = null;
                state.activeSongTree = null;
                state.activeSummary = null;
                renderAll();
                return;
            }

            if (songbookId && state.songbooks.some(sb => sb.id === songbookId)) {
                state.selectedSongbookId = songbookId;
            } else if (!state.selectedSongbookId || !state.songbooks.some(sb => sb.id === state.selectedSongbookId)) {
                state.selectedSongbookId = state.songbooks[0].id;
            }

            state.expandedSongbookIds.add(state.selectedSongbookId);

            const activeSb = state.songbooks.find(sb => sb.id === state.selectedSongbookId);
            const sbSongs = Array.isArray(activeSb?.children) ? activeSb.children : [];

            if (songId !== undefined) {
                state.selectedSongId = songId && sbSongs.some(s => s.id === songId) ? songId : null;
            } else if (autoSelectFirstSong && sbSongs.length > 0) {
                state.selectedSongId = sbSongs[0].id;
            } else if (state.selectedSongId && !sbSongs.some(s => s.id === state.selectedSongId)) {
                state.selectedSongId = null;
            }

            await refreshActiveWorkspace();
        } catch (err) {
            showToast(err.message, true);
        }
    }

    async function refreshActiveWorkspace() {
        if (!state.selectedSongbookId) {
            renderAll();
            return;
        }

        const params = new URLSearchParams({
            mode: state.mode,
            steps: String(state.steps),
            capo: String(state.capo)
        });

        const activeNodeId = state.selectedSongId || state.selectedSongbookId;

        try {
            const [sbTree, summary] = await Promise.all([
                api(`/api/nodes/${state.selectedSongbookId}/view?${params.toString()}`),
                api(`/api/nodes/${activeNodeId}/summary`)
            ]);

            state.songbookTree = sbTree;
            state.activeSummary = summary;
            state.activeSongTree = state.selectedSongId
                ? (sbTree.children || []).find(s => s.id === state.selectedSongId) || null
                : null;

            if (state.selectedSongId && !state.activeSongTree) {
                state.selectedSongId = null;
                state.activeSummary = await api(`/api/nodes/${state.selectedSongbookId}/summary`);
            }

            if (state.drawerOpen) {
                await loadDrawerSummary(state.summaryTargetId || activeNodeId);
            }

            renderAll();
        } catch (err) {
            showToast(err.message, true);
        }
    }

    async function loadDrawerSummary(targetId) {
        const fallbackId = state.selectedSongId || state.selectedSongbookId;
        const id = targetId || fallbackId;
        if (!id) return;
        state.summaryTargetId = id;
        try {
            state.drawerSummary = await api(`/api/nodes/${id}/summary`);
            renderSummaryDrawer();
        } catch (err) {
            if (id !== fallbackId && fallbackId) {
                return loadDrawerSummary(fallbackId);
            }
            showToast(err.message, true);
        }
    }

    // --- Rendering ---

    function renderAll() {
        renderSidebarTree();
        renderBreadcrumb();
        dom.openSummaryBtn.disabled = !state.selectedSongbookId;
        renderCanvas();
    }

    function renderSidebarTree() {
        if (state.songbooks.length === 0) {
            dom.treeNav.innerHTML = `<div class="tree-empty">No songbooks yet. Use <strong>New</strong> above to create one.</div>`;
            return;
        }

        dom.treeNav.innerHTML = state.songbooks.map(sb => {
            const songs = Array.isArray(sb.children) ? sb.children : [];
            const isExpanded = state.expandedSongbookIds.has(sb.id);
            const isSbActive = sb.id === state.selectedSongbookId && !state.selectedSongId;

            const songsHtml = isExpanded ? `
                <div class="tree-children">
                    ${songs.length === 0
                        ? `<div class="tree-empty-songs">No songs yet</div>`
                        : songs.map(song => {
                            const isSongActive = sb.id === state.selectedSongbookId && song.id === state.selectedSongId;
                            return `
                                <div class="tree-row tree-song-row ${isSongActive ? "active" : ""}">
                                    <button class="tree-row-btn" type="button" data-select-song="${song.id}" data-parent-sb="${sb.id}">
                                        <span class="tree-label">${escapeHtml(song.title)}</span>
                                        ${song.originalKey ? `<span class="tree-meta">${escapeHtml(song.originalKey)}</span>` : ""}
                                    </button>
                                </div>
                            `;
                        }).join("")
                    }
                </div>
            ` : "";

            return `
                <div class="tree-group">
                    <div class="tree-row ${isSbActive ? "active" : ""}">
                        <button class="tree-chevron ${isExpanded ? "expanded" : ""}" type="button" data-toggle-sb="${sb.id}" aria-label="${isExpanded ? "Collapse" : "Expand"} ${escapeHtml(sb.title)}" aria-expanded="${isExpanded}">
                            ${ICONS.chevron}
                        </button>
                        <button class="tree-row-btn" type="button" data-select-sb="${sb.id}">
                            <span class="tree-label">${escapeHtml(sb.title)}</span>
                            <span class="tree-meta">${songs.length}</span>
                        </button>
                    </div>
                    ${songsHtml}
                </div>
            `;
        }).join("");
    }

    function renderBreadcrumb() {
        if (!state.songbookTree) {
            dom.breadcrumb.innerHTML = `<span class="crumb-current">Library</span>`;
            return;
        }

        if (state.activeSongTree) {
            dom.breadcrumb.innerHTML = `
                <button type="button" class="crumb-btn" data-crumb-sb="${state.songbookTree.id}">${escapeHtml(state.songbookTree.title)}</button>
                <span class="crumb-sep" aria-hidden="true">/</span>
                <span class="crumb-current">${escapeHtml(state.activeSongTree.title)}</span>
            `;
        } else {
            dom.breadcrumb.innerHTML = `<span class="crumb-current">${escapeHtml(state.songbookTree.title)}</span>`;
        }
    }

    function renderCanvas() {
        if (!state.songbookTree) {
            dom.canvasInner.innerHTML = `
                <div class="empty-state">
                    <h2>Start your first songbook</h2>
                    <p>Organize songs into sections with chord progressions, playing notes, timing, and fretboard or piano diagrams.</p>
                    <button type="button" class="btn btn-primary" id="emptyCreateSbBtn">Create songbook</button>
                </div>
            `;
            const btn = document.getElementById("emptyCreateSbBtn");
            if (btn) btn.addEventListener("click", openNewSongbookForm);
            return;
        }

        if (state.activeSongTree) {
            renderSongSheet(state.activeSongTree);
        } else {
            renderSongbookOverview(state.songbookTree);
        }
    }

    // --- Songbook Overview ---

    function renderSongbookOverview(sb) {
        const meta = sb.metadata || {};
        const songs = sb.children || [];
        const s = state.activeSummary;

        const summaryLine = s ? `
            <div class="summary-strip">
                <div class="summary-strip-metrics">
                    <span><strong>${s.totalSongs}</strong> ${s.totalSongs === 1 ? "song" : "songs"}</span>
                    <span><strong>${s.totalSections}</strong> ${s.totalSections === 1 ? "section" : "sections"}</span>
                    <span><strong>${escapeHtml(s.formattedDuration || "00:00")}</strong></span>
                    <span><strong>${s.totalBars}</strong> bars</span>
                    ${s.averageBpm ? `<span><strong>${Number(s.averageBpm).toFixed(0)}</strong> avg BPM</span>` : ""}
                    <span><strong>${(s.uniqueChords || []).length}</strong> unique chords</span>
                </div>
                <button type="button" class="summary-strip-link" data-action="open-summary" data-id="${sb.id}">Full summary</button>
            </div>
        ` : "";

        const setlistHtml = songs.length === 0
            ? `
                <div class="empty-state">
                    <h2>No songs in this songbook</h2>
                    <p>Add your first song to start writing chord progressions, ear notes, and diagrams.</p>
                    <button type="button" class="btn btn-primary" data-action="add-song" data-id="${sb.id}">Add song</button>
                </div>
            `
            : `
                <div class="setlist" role="list">
                    ${songs.map(song => {
                        const m = song.metadata || {};
                        return `
                            <div class="setlist-row" role="listitem" data-open-song="${song.id}">
                                <div class="setlist-main">
                                    <div class="setlist-title">${escapeHtml(song.title)}</div>
                                    ${m.artist ? `<div class="setlist-artist">${escapeHtml(m.artist)}</div>` : ""}
                                </div>
                                <div class="setlist-specs">
                                    <span class="setlist-key">${escapeHtml(m.originalKey || "—")}</span>
                                    <span class="setlist-bpm">${m.bpm ? `${escapeHtml(m.bpm)} BPM` : "—"}</span>
                                    <span class="setlist-inst">${escapeHtml(formatInstrument(m.instrument) || "")}</span>
                                </div>
                                <div class="row-actions">
                                    <button type="button" class="btn btn-icon-xs btn-danger-quiet" data-action="delete" data-id="${song.id}" data-label="${escapeHtml(song.title)}" title="Delete song" aria-label="Delete ${escapeHtml(song.title)}">
                                        ${ICONS.trash}
                                    </button>
                                </div>
                            </div>
                        `;
                    }).join("")}
                </div>
            `;

        dom.canvasInner.innerHTML = `
            <header class="doc-header">
                <div class="doc-header-row">
                    <div>
                        <h1 class="doc-title">${escapeHtml(sb.title)}</h1>
                        ${meta.description ? `<p class="doc-subtitle">${escapeHtml(meta.description)}</p>` : ""}
                        ${meta.defaultInstrument ? `<div class="doc-meta-line"><span>${escapeHtml(formatInstrument(meta.defaultInstrument))}</span></div>` : ""}
                    </div>
                    <div class="doc-actions">
                        <button type="button" class="btn btn-primary btn-sm" data-action="add-song" data-id="${sb.id}">
                            ${ICONS.plus}
                            <span>Add song</span>
                        </button>
                        <button type="button" class="btn btn-icon btn-danger-quiet" data-action="delete" data-id="${sb.id}" data-label="${escapeHtml(sb.title)}" title="Delete songbook" aria-label="Delete ${escapeHtml(sb.title)}">
                            ${ICONS.trash}
                        </button>
                    </div>
                </div>
                ${summaryLine}
            </header>
            ${setlistHtml}
        `;
    }

    // --- Focused Song Chord Sheet ---

    function renderSongSheet(song) {
        const m = song.metadata || {};
        const sections = song.children || [];
        const s = state.activeSummary;

        const metaParts = [];
        if (m.artist) metaParts.push(`<span>${escapeHtml(m.artist)}</span>`);
        if (m.originalKey) metaParts.push(`<span class="meta-key">Key ${escapeHtml(m.originalKey)}</span>`);
        if (m.bpm) metaParts.push(`<span>${escapeHtml(m.bpm)} BPM</span>`);
        if (m.timeSignature) metaParts.push(`<span>${escapeHtml(m.timeSignature)}</span>`);
        if (m.capoFret != null && m.capoFret > 0) metaParts.push(`<span>Capo ${escapeHtml(m.capoFret)}</span>`);
        if (m.instrument) metaParts.push(`<span>${escapeHtml(formatInstrument(m.instrument))}</span>`);

        const summaryLine = s ? `
            <div class="summary-strip">
                <div class="summary-strip-metrics">
                    <span><strong>${s.totalSections}</strong> ${s.totalSections === 1 ? "section" : "sections"}</span>
                    <span><strong>${escapeHtml(s.formattedDuration || "00:00")}</strong></span>
                    <span><strong>${s.totalBars}</strong> bars</span>
                    <span><strong>${(s.uniqueChords || []).length}</strong> unique chords</span>
                </div>
                <button type="button" class="summary-strip-link" data-action="open-summary" data-id="${song.id}">Full summary</button>
            </div>
        ` : "";

        const sectionsHtml = sections.length === 0
            ? `
                <div class="empty-state">
                    <h2>No sections yet</h2>
                    <p>Add an Intro, Verse, or Chorus to start writing chords and cues for this song.</p>
                </div>
            `
            : sections.map(sec => renderSectionBlock(sec, false)).join("");

        const showTopLevelInlineForm = state.inlineSectionParentId === song.id;

        dom.canvasInner.innerHTML = `
            <header class="doc-header">
                <div class="doc-header-row">
                    <div>
                        <h1 class="doc-title">${escapeHtml(song.title)}</h1>
                        ${metaParts.length ? `<div class="doc-meta-line">${metaParts.join("")}</div>` : ""}
                    </div>
                    <div class="doc-actions">
                        <button type="button" class="btn btn-primary btn-sm" data-action="start-add-section" data-id="${song.id}">
                            ${ICONS.plus}
                            <span>Add section</span>
                        </button>
                        <button type="button" class="btn btn-icon btn-danger-quiet" data-action="delete" data-id="${song.id}" data-label="${escapeHtml(song.title)}" title="Delete song" aria-label="Delete ${escapeHtml(song.title)}">
                            ${ICONS.trash}
                        </button>
                    </div>
                </div>
                ${summaryLine}
            </header>

            <div class="sheet-body">
                ${sectionsHtml}
                ${showTopLevelInlineForm ? renderInlineSectionForm(song.id, false) : ""}
            </div>
        `;

        if (showTopLevelInlineForm) {
            focusInlineSectionInput();
        }
    }

    function renderSectionBlock(section, isNested) {
        const m = section.metadata || {};
        const children = section.children || [];

        const timingBlocks = [];
        const diagrams = [];
        const contentItems = [];
        const nestedSections = [];

        children.forEach(child => {
            if (child.type === "TIMING_BLOCK") {
                timingBlocks.push(child);
            } else if (child.type === "CHORD_DIAGRAM" || child.type === "CHORD_DIAGRAM_PROXY") {
                diagrams.push(child);
            } else if (child.type === "SONG_SECTION") {
                nestedSections.push(child);
            } else {
                contentItems.push(child);
            }
        });

        const timingHtml = timingBlocks.length > 0 ? `
            <div class="timing-group">
                ${timingBlocks.map(tb => {
                    const tm = tb.metadata || {};
                    const bits = [];
                    if (tm.bars != null) bits.push(`${tm.bars} bars`);
                    if (tm.durationSeconds != null) bits.push(formatSeconds(tm.durationSeconds));
                    if (tm.bpmOverride != null) bits.push(`${tm.bpmOverride} BPM`);
                    if (tm.difficulty) bits.push(formatDifficulty(tm.difficulty));
                    return `
                        <span class="timing-pill">
                            <span>${escapeHtml(bits.join(" · "))}</span>
                            <button type="button" class="timing-del" data-action="delete" data-id="${tb.id}" data-label="timing block" title="Remove timing" aria-label="Remove timing">
                                ${ICONS.close}
                            </button>
                        </span>
                    `;
                }).join("")}
            </div>
        ` : "";

        const contentHtml = contentItems.map(item => {
            if (item.type === "CHORD_PROGRESSION") return renderChordProgression(item);
            if (item.type === "EAR_NOTE") return renderEarNote(item);
            return "";
        }).join("");

        const diagramsHtml = diagrams.length > 0 ? renderDiagramsGroup(diagrams) : "";
        const nestedHtml = nestedSections.map(sub => renderSectionBlock(sub, true)).join("");
        const showInlineSubForm = state.inlineSectionParentId === section.id;

        const isEmpty = !contentHtml && !diagramsHtml && !nestedHtml && timingBlocks.length === 0;

        return `
            <section class="sheet-section ${isNested ? "is-nested" : ""}">
                <div class="section-header">
                    <div class="section-heading-group">
                        <h2 class="section-title">${escapeHtml(section.title)}</h2>
                        ${m.repeatCount && m.repeatCount > 1 ? `<span class="repeat-tag">×${escapeHtml(m.repeatCount)}</span>` : ""}
                    </div>
                    <div class="section-header-right">
                        ${timingHtml}
                        <div class="row-actions">
                            <button type="button" class="btn btn-xs btn-quiet" data-action="add-element" data-id="${section.id}" data-label="${escapeHtml(section.title)}" title="Add chords, note, timing, or diagram">
                                ${ICONS.plus}
                                <span>Element</span>
                            </button>
                            <button type="button" class="btn btn-icon-xs btn-quiet" data-action="start-add-section" data-id="${section.id}" title="Add sub-section" aria-label="Add sub-section to ${escapeHtml(section.title)}">
                                ${ICONS.subSection}
                            </button>
                            <button type="button" class="btn btn-icon-xs btn-danger-quiet" data-action="delete" data-id="${section.id}" data-label="${escapeHtml(section.title)}" title="Delete section" aria-label="Delete ${escapeHtml(section.title)}">
                                ${ICONS.trash}
                            </button>
                        </div>
                    </div>
                </div>

                <div class="section-content">
                    ${isEmpty ? `<p class="section-empty-hint">Empty section — hover header to add chords, notes, timing, or diagrams.</p>` : ""}
                    ${contentHtml}
                    ${diagramsHtml}
                    ${nestedHtml}
                    ${showInlineSubForm ? renderInlineSectionForm(section.id, true) : ""}
                </div>
            </section>
        `;
    }

    function renderChordProgression(node) {
        const m = node.metadata || {};
        const formatted = m.formattedChords || m.originalChords || "";
        const original = m.originalChords || "";
        const segments = formatted.split("|").map(s => s.trim()).filter(Boolean);

        const chordsHtml = segments.map((seg, i) => `
            <span class="chord-token">${escapeHtml(seg)}</span>
            ${i < segments.length - 1 ? `<span class="chord-bar-sep" aria-hidden="true">|</span>` : ""}
        `).join("");

        const showOriginal = original && formatted && original !== formatted;

        return `
            <div class="leaf-row">
                <div class="leaf-body">
                    <div class="prog-top">
                        <div class="chord-line">${chordsHtml}</div>
                        ${m.rhythmPattern ? `<span class="rhythm-hint">${escapeHtml(m.rhythmPattern)}</span>` : ""}
                    </div>
                    ${showOriginal ? `<div class="original-chords-note">Original: ${escapeHtml(original)}</div>` : ""}
                    ${m.lyricLine ? `<div class="lyric-text">${escapeHtml(m.lyricLine)}</div>` : ""}
                </div>
                <div class="row-actions">
                    <button type="button" class="btn btn-icon-xs btn-danger-quiet" data-action="delete" data-id="${node.id}" data-label="chord progression" title="Delete progression" aria-label="Delete progression">
                        ${ICONS.trash}
                    </button>
                </div>
            </div>
        `;
    }

    function renderEarNote(node) {
        const m = node.metadata || {};
        return `
            <div class="leaf-row">
                <div class="leaf-body">
                    <div class="ear-note-line">
                        ${ICONS.note}
                        <span>
                            ${m.category ? `<span class="ear-note-cat">${escapeHtml(m.category)}:</span> ` : ""}${escapeHtml(m.content || "")}
                        </span>
                    </div>
                </div>
                <div class="row-actions">
                    <button type="button" class="btn btn-icon-xs btn-danger-quiet" data-action="delete" data-id="${node.id}" data-label="ear note" title="Delete note" aria-label="Delete note">
                        ${ICONS.trash}
                    </button>
                </div>
            </div>
        `;
    }

    function renderDiagramsGroup(diagrams) {
        const openDiagrams = diagrams.filter(d => state.openDiagramIds.has(d.id));

        const chipsHtml = diagrams.map(d => {
            const m = d.metadata || {};
            const isOpen = state.openDiagramIds.has(d.id);
            const name = m.chordName || d.title || "Chord";
            const chipIcon = m.instrument === "PIANO" ? ICONS.piano : ICONS.diagram;
            return `
                <span class="diagram-chip-wrap ${isOpen ? "is-open" : ""}">
                    <button type="button" class="diagram-chip-btn" data-action="toggle-diagram" data-id="${d.id}" aria-expanded="${isOpen}">
                        ${chipIcon}
                        <span class="diagram-chip-name">${escapeHtml(name)}</span>
                        ${m.fingeringNotation ? `<span class="diagram-chip-fingering">${escapeHtml(m.fingeringNotation)}</span>` : ""}
                    </button>
                    <button type="button" class="diagram-chip-del" data-action="delete" data-id="${d.id}" data-label="diagram ${escapeHtml(name)}" title="Remove diagram" aria-label="Remove ${escapeHtml(name)} diagram">
                        ${ICONS.close}
                    </button>
                </span>
            `;
        }).join("");

        const trayHtml = openDiagrams.length > 0 ? `
            <div class="diagram-tray">
                ${openDiagrams.map(d => {
                    const m = d.metadata || {};
                    const svg = m.instrument === "PIANO"
                        ? buildPianoSvg(m.chordName, m.fingeringNotation)
                        : buildGuitarSvg(m.chordName, m.fingeringNotation);
                    return `
                        <div class="diagram-preview-item">
                            <div>${svg}</div>
                            <div class="diagram-preview-meta">
                                <strong>${escapeHtml(m.chordName || d.title || "")} · ${escapeHtml(formatInstrument(m.instrument))}</strong>
                                ${m.fingeringNotation ? `<code>${escapeHtml(m.fingeringNotation)}</code>` : ""}
                                ${m.imageUrl ? `<code>${escapeHtml(m.imageUrl)}</code>` : ""}
                            </div>
                        </div>
                    `;
                }).join("")}
            </div>
        ` : "";

        return `
            <div class="diagrams-block">
                <div class="diagram-chips">${chipsHtml}</div>
                ${trayHtml}
            </div>
        `;
    }

    function renderInlineSectionForm(parentId, isSub) {
        return `
            <div class="inline-section-add">
                <form class="inline-section-form" data-inline-section-parent="${parentId}">
                    <input type="text" name="name" placeholder="${isSub ? "Sub-section name (e.g. Turnaround)" : "Section name (e.g. Verse 2, Bridge)"}" required>
                    <input type="number" name="repeatCount" min="1" max="32" value="1" title="Repeat count" aria-label="Repeat count">
                    <button type="submit" class="btn btn-primary btn-sm">Add</button>
                    <button type="button" class="btn btn-quiet btn-sm" data-action="cancel-add-section">Cancel</button>
                </form>
            </div>
        `;
    }

    function focusInlineSectionInput() {
        const input = dom.canvasInner.querySelector('.inline-section-form input[name="name"]');
        if (input) input.focus();
    }

    // --- Minimalist SVG Chord Diagrams (Forest Pine + Warm Stone) ---

    function buildGuitarSvg(chordName, fingering) {
        const clean = String(fingering || "").trim().replace(/\s+/g, "");
        const frets = clean.length === 6
            ? clean.split("").map(ch => (ch.toLowerCase() === "x" ? -1 : parseInt(ch, 10)))
            : [0, 0, 0, 0, 0, 0];

        const numeric = frets.filter(f => !Number.isNaN(f) && f > 0);
        const maxFret = numeric.length ? Math.max(...numeric) : 4;
        const minFret = numeric.length ? Math.min(...numeric) : 1;
        const startFret = maxFret > 4 ? minFret : 1;

        const w = 128;
        const h = 124;
        const left = 22;
        const top = 28;
        const sg = 17;
        const fg = 19;

        let svg = `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" xmlns="http://www.w3.org/2000/svg" style="background:#FFFFFF;border:1px solid #E7E5E4;border-radius:6px;display:block;">`;
        svg += `<text x="${w / 2}" y="14" text-anchor="middle" font-size="11" font-weight="600" fill="#1C1917" font-family="ui-monospace,monospace">${escapeHtml(chordName || "")}</text>`;

        if (startFret === 1) {
            svg += `<line x1="${left}" y1="${top}" x2="${left + 5 * sg}" y2="${top}" stroke="#1C1917" stroke-width="2.5"/>`;
        } else {
            svg += `<text x="6" y="${top + 12}" font-size="9.5" fill="#615C57" font-family="ui-monospace,monospace">${startFret}fr</text>`;
        }

        for (let f = 0; f <= 4; f++) {
            const y = top + f * fg;
            svg += `<line x1="${left}" y1="${y}" x2="${left + 5 * sg}" y2="${y}" stroke="#E7E5E4" stroke-width="1"/>`;
        }
        for (let s = 0; s < 6; s++) {
            const x = left + s * sg;
            svg += `<line x1="${x}" y1="${top}" x2="${x}" y2="${top + 4 * fg}" stroke="#A8A29E" stroke-width="1.1"/>`;
        }

        frets.forEach((fret, idx) => {
            const x = left + idx * sg;
            if (fret === -1 || Number.isNaN(fret)) {
                svg += `<path d="M${x - 3} ${top - 11}l6 6M${x + 3} ${top - 11}l-6 6" stroke="#78716C" stroke-width="1.3" stroke-linecap="round"/>`;
            } else if (fret === 0) {
                svg += `<circle cx="${x}" cy="${top - 8}" r="2.8" fill="none" stroke="#1F6F54" stroke-width="1.4"/>`;
            } else {
                const rel = fret - startFret + 1;
                if (rel >= 1 && rel <= 4) {
                    const y = top + (rel - 0.5) * fg;
                    svg += `<circle cx="${x}" cy="${y}" r="5" fill="#1F6F54"/>`;
                }
            }
        });

        svg += `</svg>`;
        return svg;
    }

    function buildPianoSvg(chordName, fingering) {
        const active = new Set(
            String(fingering || "")
                .toUpperCase()
                .split(/[-,\s]+/)
                .map(n => n.replace(/[0-9]/g, "").trim())
                .filter(Boolean)
        );

        const whites = ["C", "D", "E", "F", "G", "A", "B"];
        const blacks = [
            { note: "C#", alt: "DB", after: 0 },
            { note: "D#", alt: "EB", after: 1 },
            { note: "F#", alt: "GB", after: 3 },
            { note: "G#", alt: "AB", after: 4 },
            { note: "A#", alt: "BB", after: 5 }
        ];

        const kw = 22;
        const w = whites.length * kw + 16;
        const h = 104;
        const left = 8;
        const top = 24;

        let svg = `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" xmlns="http://www.w3.org/2000/svg" style="background:#FFFFFF;border:1px solid #E7E5E4;border-radius:6px;display:block;">`;
        svg += `<text x="${w / 2}" y="15" text-anchor="middle" font-size="11" font-weight="600" fill="#1C1917" font-family="ui-monospace,monospace">${escapeHtml(chordName || "")}</text>`;

        whites.forEach((note, i) => {
            const x = left + i * kw;
            const on = active.has(note);
            svg += `<rect x="${x}" y="${top}" width="${kw}" height="70" fill="${on ? "#EBF6F1" : "#FFFFFF"}" stroke="#D6D3D1" stroke-width="1"/>`;
            svg += `<text x="${x + kw / 2}" y="${top + 61}" text-anchor="middle" font-size="9" font-weight="${on ? "700" : "400"}" fill="${on ? "#14533E" : "#78716C"}" font-family="ui-monospace,monospace">${note}</text>`;
        });

        blacks.forEach(bk => {
            const x = left + (bk.after + 1) * kw - 6.5;
            const on = active.has(bk.note) || active.has(bk.alt);
            svg += `<rect x="${x}" y="${top}" width="13" height="42" rx="1.5" fill="${on ? "#1F6F54" : "#292524"}"/>`;
        });

        svg += `</svg>`;
        return svg;
    }

    // --- Slide-over Summary Drawer ---

    function collectScopes(tree) {
        const scopes = [];
        if (!tree) return scopes;
        scopes.push({ id: tree.id, label: `Songbook — ${tree.title}` });
        const walkSections = (nodes, songTitle, depth) => {
            (nodes || []).forEach(node => {
                if (node.type === "SONG_SECTION") {
                    const pad = "  ".repeat(depth);
                    scopes.push({ id: node.id, label: `${pad}${songTitle} / ${node.title}` });
                    walkSections(node.children, songTitle, depth + 1);
                }
            });
        };
        (tree.children || []).forEach(song => {
            scopes.push({ id: song.id, label: `Song — ${song.title}` });
            walkSections(song.children, song.title, 1);
        });
        return scopes;
    }

    async function openSummaryDrawer(targetId = null) {
        if (!state.selectedSongbookId) return;
        state.drawerOpen = true;
        dom.drawerBackdrop.classList.remove("hidden");
        dom.summaryDrawer.classList.add("is-open");
        dom.summaryDrawer.setAttribute("aria-hidden", "false");
        await loadDrawerSummary(targetId || state.selectedSongId || state.selectedSongbookId);
    }

    function closeSummaryDrawer() {
        state.drawerOpen = false;
        dom.drawerBackdrop.classList.add("hidden");
        dom.summaryDrawer.classList.remove("is-open");
        dom.summaryDrawer.setAttribute("aria-hidden", "true");
    }

    function renderSummaryDrawer() {
        const s = state.drawerSummary;
        if (!s) {
            dom.drawerBody.innerHTML = `<p class="section-empty-hint">Loading summary…</p>`;
            return;
        }

        const scopes = collectScopes(state.songbookTree);
        const scopeOptions = scopes.map(sc =>
            `<option value="${sc.id}" ${sc.id === state.summaryTargetId ? "selected" : ""}>${escapeHtml(sc.label)}</option>`
        ).join("");

        const uniqueChords = s.uniqueChords || [];
        const freq = s.chordFrequency || {};
        const chordsHtml = uniqueChords.length === 0
            ? `<p class="section-empty-hint">No chords found in this selection.</p>`
            : `<div class="chord-freq-grid">
                ${uniqueChords.map(ch => `
                    <span class="chord-freq-chip">
                        <span>${escapeHtml(ch)}</span>
                        ${freq[ch] != null ? `<span class="chord-freq-count">×${escapeHtml(freq[ch])}</span>` : ""}
                    </span>
                `).join("")}
               </div>`;

        const keysUsed = s.keysUsed || [];
        const counts = Object.entries(s.elementCounts || {});

        dom.drawerBody.innerHTML = `
            <div class="field">
                <label for="drawerScopeSelect">Scope</label>
                <select id="drawerScopeSelect">${scopeOptions}</select>
            </div>

            <div class="drawer-metrics-grid">
                <div class="drawer-metric">
                    <div class="drawer-metric-label">Songs</div>
                    <div class="drawer-metric-val">${escapeHtml(s.totalSongs)}</div>
                </div>
                <div class="drawer-metric">
                    <div class="drawer-metric-label">Sections</div>
                    <div class="drawer-metric-val">${escapeHtml(s.totalSections)}</div>
                </div>
                <div class="drawer-metric">
                    <div class="drawer-metric-label">Duration</div>
                    <div class="drawer-metric-val">${escapeHtml(s.formattedDuration || "00:00")}</div>
                    <div class="drawer-metric-sub">${escapeHtml(s.totalDurationSeconds)} sec</div>
                </div>
                <div class="drawer-metric">
                    <div class="drawer-metric-label">Total bars</div>
                    <div class="drawer-metric-val">${escapeHtml(s.totalBars)}</div>
                </div>
                <div class="drawer-metric">
                    <div class="drawer-metric-label">Average BPM</div>
                    <div class="drawer-metric-val">${s.averageBpm ? Number(s.averageBpm).toFixed(1) : "—"}</div>
                </div>
                <div class="drawer-metric">
                    <div class="drawer-metric-label">Elements</div>
                    <div class="drawer-metric-val">${escapeHtml(s.totalElements)}</div>
                </div>
            </div>

            <div class="drawer-section">
                <h3>Unique chords (${uniqueChords.length})</h3>
                ${chordsHtml}
            </div>

            ${keysUsed.length > 0 ? `
                <div class="drawer-section">
                    <h3>Keys</h3>
                    <div class="chord-freq-grid">
                        ${keysUsed.map(k => `<span class="meta-key">${escapeHtml(k)}</span>`).join("")}
                    </div>
                </div>
            ` : ""}

            ${counts.length > 0 ? `
                <div class="drawer-section">
                    <h3>Elements breakdown</h3>
                    <ul class="breakdown-list">
                        ${counts.map(([type, count]) => `
                            <li>
                                <span>${escapeHtml(formatElementTypeLabel(type))}</span>
                                <strong>${escapeHtml(count)}</strong>
                            </li>
                        `).join("")}
                    </ul>
                </div>
            ` : ""}
        `;

        const scopeEl = document.getElementById("drawerScopeSelect");
        if (scopeEl) {
            scopeEl.addEventListener("change", (e) => loadDrawerSummary(Number(e.target.value)));
        }
    }

    // --- Modal Dialogs (Add Song / Add Element) ---

    function openModal(title, html) {
        dom.modalTitle.textContent = title;
        dom.modalBody.innerHTML = html;
        dom.modalBackdrop.classList.remove("hidden");
        const firstInput = dom.modalBody.querySelector("input, select, textarea");
        if (firstInput) firstInput.focus();
    }

    function closeModal() {
        dom.modalBackdrop.classList.add("hidden");
        dom.modalBody.innerHTML = "";
    }

    function openAddSongModal(songbookId) {
        openModal("Add song", `
            <form id="addSongForm" class="modal-form">
                <div class="field">
                    <label for="fSongTitle">Title *</label>
                    <input id="fSongTitle" name="title" type="text" placeholder="e.g. Wonderwall" required>
                </div>
                <div class="field">
                    <label for="fSongArtist">Artist</label>
                    <input id="fSongArtist" name="artist" type="text" placeholder="e.g. Oasis">
                </div>
                <div class="form-row-2">
                    <div class="field">
                        <label for="fSongKey">Original key</label>
                        <input id="fSongKey" name="originalKey" type="text" placeholder="e.g. G, C, F#m">
                    </div>
                    <div class="field">
                        <label for="fSongBpm">BPM</label>
                        <input id="fSongBpm" name="bpm" type="number" min="20" max="300" placeholder="e.g. 87">
                    </div>
                </div>
                <div class="form-row-2">
                    <div class="field">
                        <label for="fSongSig">Time signature</label>
                        <input id="fSongSig" name="timeSignature" type="text" value="4/4">
                    </div>
                    <div class="field">
                        <label for="fSongCapo">Capo fret</label>
                        <input id="fSongCapo" name="capoFret" type="number" min="0" max="12" value="0">
                    </div>
                </div>
                <div class="field">
                    <label for="fSongInst">Instrument</label>
                    <select id="fSongInst" name="instrument">
                        <option value="GUITAR">Guitar</option>
                        <option value="PIANO">Piano</option>
                        <option value="BOTH">Guitar &amp; Piano</option>
                    </select>
                </div>
                <div class="modal-actions">
                    <button type="button" class="btn btn-quiet" data-close-modal>Cancel</button>
                    <button type="submit" class="btn btn-primary">Add song</button>
                </div>
            </form>
        `);

        document.getElementById("addSongForm").addEventListener("submit", async (e) => {
            e.preventDefault();
            const fd = new FormData(e.target);
            const payload = {
                title: fd.get("title").trim(),
                artist: fd.get("artist").trim() || null,
                originalKey: fd.get("originalKey").trim() || null,
                bpm: fd.get("bpm") ? Number(fd.get("bpm")) : null,
                timeSignature: fd.get("timeSignature").trim() || null,
                capoFret: fd.get("capoFret") !== "" ? Number(fd.get("capoFret")) : 0,
                instrument: fd.get("instrument")
            };
            try {
                const created = await api(`/api/songbooks/${songbookId}/songs`, {
                    method: "POST",
                    body: JSON.stringify(payload)
                });
                closeModal();
                showToast(`Added "${created.title}"`);
                await loadLibrary({ songbookId, songId: created.id });
            } catch (err) {
                showToast(err.message, true);
            }
        });
    }

    function openAddElementModal(sectionId, sectionLabel) {
        openModal(`Add to ${sectionLabel}`, `
            <form id="addElementForm" class="modal-form">
                <div class="field">
                    <label for="leafTypeSelect">Element type</label>
                    <select id="leafTypeSelect" name="type">
                        <option value="CHORD_PROGRESSION">Chord progression</option>
                        <option value="EAR_NOTE">Ear note</option>
                        <option value="TIMING_BLOCK">Timing / bars</option>
                        <option value="CHORD_DIAGRAM">Chord diagram</option>
                    </select>
                </div>

                <div id="fields_CHORD_PROGRESSION" class="leaf-field-group">
                    <div class="field">
                        <label for="fChords">Chords *</label>
                        <input id="fChords" name="chords" type="text" placeholder="e.g. G | D | Em | C">
                    </div>
                    <div class="field">
                        <label for="fLyric">Lyric line</label>
                        <input id="fLyric" name="lyricLine" type="text" placeholder="Optional lyric or cue">
                    </div>
                    <div class="form-row-2">
                        <div class="field">
                            <label for="fRhythm">Rhythm pattern</label>
                            <input id="fRhythm" name="rhythmPattern" type="text" placeholder="e.g. D DU UDU">
                        </div>
                        <div class="field">
                            <label for="fProgInst">Instrument</label>
                            <select id="fProgInst" name="progInstrument">
                                <option value="GUITAR">Guitar</option>
                                <option value="PIANO">Piano</option>
                                <option value="BOTH">Guitar &amp; Piano</option>
                            </select>
                        </div>
                    </div>
                </div>

                <div id="fields_EAR_NOTE" class="leaf-field-group hidden">
                    <div class="field">
                        <label for="fNoteCat">Category</label>
                        <input id="fNoteCat" name="category" type="text" placeholder="e.g. Strumming, Left hand, Dynamics">
                    </div>
                    <div class="field">
                        <label for="fNoteBody">Note *</label>
                        <textarea id="fNoteBody" name="content" placeholder="Playing cue or ear reference…"></textarea>
                    </div>
                </div>

                <div id="fields_TIMING_BLOCK" class="leaf-field-group hidden">
                    <div class="form-row-2">
                        <div class="field">
                            <label for="fBars">Bars</label>
                            <input id="fBars" name="bars" type="number" min="1" placeholder="e.g. 4">
                        </div>
                        <div class="field">
                            <label for="fDuration">Duration (sec)</label>
                            <input id="fDuration" name="durationSeconds" type="number" min="1" placeholder="e.g. 16">
                        </div>
                    </div>
                    <div class="form-row-2">
                        <div class="field">
                            <label for="fBpmOver">BPM override</label>
                            <input id="fBpmOver" name="bpmOverride" type="number" min="20" max="300" placeholder="Optional">
                        </div>
                        <div class="field">
                            <label for="fDiff">Difficulty</label>
                            <select id="fDiff" name="difficulty">
                                <option value="EASY">Easy</option>
                                <option value="MEDIUM">Medium</option>
                                <option value="HARD">Hard</option>
                            </select>
                        </div>
                    </div>
                </div>

                <div id="fields_CHORD_DIAGRAM" class="leaf-field-group hidden">
                    <div class="form-row-2">
                        <div class="field">
                            <label for="fDiagChord">Chord name *</label>
                            <input id="fDiagChord" name="chordName" type="text" placeholder="e.g. Em7, Cadd9, F">
                        </div>
                        <div class="field">
                            <label for="fDiagInst">Instrument</label>
                            <select id="fDiagInst" name="diagInstrument">
                                <option value="GUITAR">Guitar</option>
                                <option value="PIANO">Piano</option>
                            </select>
                        </div>
                    </div>
                    <div class="field">
                        <label for="fFingering">Fingering</label>
                        <input id="fFingering" name="fingeringNotation" type="text" placeholder="Guitar: 320003 · Piano: C4-E4-G4">
                    </div>
                    <div class="field">
                        <label for="fImageUrl">Asset URL</label>
                        <input id="fImageUrl" name="imageUrl" type="text" placeholder="/images/chords/guitar-G.svg">
                    </div>
                </div>

                <div class="modal-actions">
                    <button type="button" class="btn btn-quiet" data-close-modal>Cancel</button>
                    <button type="submit" class="btn btn-primary">Add element</button>
                </div>
            </form>
        `);

        const typeSelect = document.getElementById("leafTypeSelect");
        const groups = dom.modalBody.querySelectorAll(".leaf-field-group");

        function toggleGroups() {
            const val = typeSelect.value;
            groups.forEach(g => g.classList.toggle("hidden", g.id !== `fields_${val}`));
        }
        typeSelect.addEventListener("change", toggleGroups);
        toggleGroups();

        document.getElementById("addElementForm").addEventListener("submit", async (e) => {
            e.preventDefault();
            const fd = new FormData(e.target);
            const type = fd.get("type");
            let payload = { type };

            if (type === "CHORD_PROGRESSION") {
                payload = {
                    type,
                    chords: fd.get("chords").trim(),
                    lyricLine: fd.get("lyricLine").trim() || null,
                    rhythmPattern: fd.get("rhythmPattern").trim() || null,
                    instrument: fd.get("progInstrument")
                };
            } else if (type === "EAR_NOTE") {
                payload = {
                    type,
                    category: fd.get("category").trim() || null,
                    content: fd.get("content").trim()
                };
            } else if (type === "TIMING_BLOCK") {
                payload = {
                    type,
                    bars: fd.get("bars") ? Number(fd.get("bars")) : null,
                    durationSeconds: fd.get("durationSeconds") ? Number(fd.get("durationSeconds")) : null,
                    bpmOverride: fd.get("bpmOverride") ? Number(fd.get("bpmOverride")) : null,
                    difficulty: fd.get("difficulty")
                };
            } else if (type === "CHORD_DIAGRAM") {
                payload = {
                    type,
                    chordName: fd.get("chordName").trim(),
                    instrument: fd.get("diagInstrument"),
                    fingeringNotation: fd.get("fingeringNotation").trim() || null,
                    imageUrl: fd.get("imageUrl").trim() || null
                };
            }

            try {
                await api(`/api/nodes/${sectionId}/elements`, {
                    method: "POST",
                    body: JSON.stringify(payload)
                });
                closeModal();
                showToast("Element added");
                await refreshActiveWorkspace();
            } catch (err) {
                showToast(err.message, true);
            }
        });
    }

    async function handleDeleteNode(nodeId, label) {
        if (!window.confirm(`Delete "${label}"? Nested items inside it will also be removed.`)) {
            return;
        }
        try {
            await api(`/api/nodes/${nodeId}`, { method: "DELETE" });
            showToast(`Deleted "${label}"`);

            if (nodeId === state.selectedSongbookId) {
                state.selectedSongbookId = null;
                state.selectedSongId = null;
                closeSummaryDrawer();
                await loadLibrary({ autoSelectFirstSong: true });
            } else if (nodeId === state.selectedSongId) {
                state.selectedSongId = null;
                await loadLibrary({ songbookId: state.selectedSongbookId, songId: null });
            } else {
                await loadLibrary({ songbookId: state.selectedSongbookId, songId: state.selectedSongId });
            }
        } catch (err) {
            showToast(err.message, true);
        }
    }

    function openNewSongbookForm() {
        dom.newSongbookForm.classList.remove("hidden");
        dom.toggleNewSongbookBtn.setAttribute("aria-expanded", "true");
        dom.sbTitle.focus();
    }

    function closeNewSongbookForm() {
        dom.newSongbookForm.reset();
        dom.newSongbookForm.classList.add("hidden");
        dom.toggleNewSongbookBtn.setAttribute("aria-expanded", "false");
    }

    function syncPlaybackControls() {
        dom.transposeControl.classList.toggle("hidden", state.mode !== "TRANSPOSE");
        dom.capoControl.classList.toggle("hidden", state.mode !== "GUITAR_CAPO");
        dom.stepsValue.textContent = `${state.steps > 0 ? "+" : ""}${state.steps} st`;
    }

    // --- Event Wiring ---

    dom.brandHomeLink.addEventListener("click", async (e) => {
        e.preventDefault();
        if (state.selectedSongbookId) {
            state.selectedSongId = null;
            state.inlineSectionParentId = null;
            await refreshActiveWorkspace();
        }
    });

    dom.mobileMenuBtn.addEventListener("click", () => {
        dom.sidebar.classList.add("is-open");
        dom.sidebarScrim.classList.remove("hidden");
    });

    dom.sidebarScrim.addEventListener("click", closeMobileSidebar);

    dom.toggleNewSongbookBtn.addEventListener("click", () => {
        if (dom.newSongbookForm.classList.contains("hidden")) {
            openNewSongbookForm();
        } else {
            closeNewSongbookForm();
        }
    });

    dom.cancelNewSongbookBtn.addEventListener("click", closeNewSongbookForm);

    dom.newSongbookForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const payload = {
            title: dom.sbTitle.value.trim(),
            description: dom.sbDescription.value.trim() || null,
            defaultInstrument: dom.sbInstrument.value
        };
        if (!payload.title) return;
        try {
            const created = await api("/api/songbooks", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            closeNewSongbookForm();
            showToast(`Created "${created.title}"`);
            await loadLibrary({ songbookId: created.id, songId: null });
            closeMobileSidebar();
        } catch (err) {
            showToast(err.message, true);
        }
    });

    dom.treeNav.addEventListener("click", async (e) => {
        const toggleBtn = e.target.closest("[data-toggle-sb]");
        if (toggleBtn) {
            const id = Number(toggleBtn.dataset.toggleSb);
            if (state.expandedSongbookIds.has(id)) {
                state.expandedSongbookIds.delete(id);
            } else {
                state.expandedSongbookIds.add(id);
            }
            renderSidebarTree();
            return;
        }

        const sbBtn = e.target.closest("[data-select-sb]");
        if (sbBtn) {
            const id = Number(sbBtn.dataset.selectSb);
            state.selectedSongbookId = id;
            state.selectedSongId = null;
            state.inlineSectionParentId = null;
            state.expandedSongbookIds.add(id);
            closeMobileSidebar();
            await refreshActiveWorkspace();
            return;
        }

        const songBtn = e.target.closest("[data-select-song]");
        if (songBtn) {
            const songId = Number(songBtn.dataset.selectSong);
            const sbId = Number(songBtn.dataset.parentSb);
            state.selectedSongbookId = sbId;
            state.selectedSongId = songId;
            state.inlineSectionParentId = null;
            state.openDiagramIds.clear();
            state.expandedSongbookIds.add(sbId);
            closeMobileSidebar();
            await refreshActiveWorkspace();
        }
    });

    dom.breadcrumb.addEventListener("click", async (e) => {
        const btn = e.target.closest("[data-crumb-sb]");
        if (!btn) return;
        state.selectedSongId = null;
        state.inlineSectionParentId = null;
        await refreshActiveWorkspace();
    });

    dom.modeSelect.addEventListener("change", async () => {
        state.mode = dom.modeSelect.value;
        syncPlaybackControls();
        if (state.selectedSongbookId) await refreshActiveWorkspace();
    });

    dom.stepsMinusBtn.addEventListener("click", async () => {
        state.steps = Math.max(-12, state.steps - 1);
        syncPlaybackControls();
        if (state.selectedSongbookId) await refreshActiveWorkspace();
    });

    dom.stepsPlusBtn.addEventListener("click", async () => {
        state.steps = Math.min(12, state.steps + 1);
        syncPlaybackControls();
        if (state.selectedSongbookId) await refreshActiveWorkspace();
    });

    dom.capoSelect.addEventListener("change", async () => {
        state.capo = Number(dom.capoSelect.value);
        if (state.selectedSongbookId) await refreshActiveWorkspace();
    });

    dom.openSummaryBtn.addEventListener("click", () => openSummaryDrawer());
    dom.closeDrawerBtn.addEventListener("click", closeSummaryDrawer);
    dom.drawerBackdrop.addEventListener("click", closeSummaryDrawer);

    dom.canvasInner.addEventListener("click", async (e) => {
        const actionBtn = e.target.closest("[data-action]");
        if (actionBtn) {
            e.stopPropagation();
            const action = actionBtn.dataset.action;
            const id = Number(actionBtn.dataset.id);
            const label = actionBtn.dataset.label || "";

            if (action === "add-song") {
                openAddSongModal(id);
            } else if (action === "start-add-section") {
                state.inlineSectionParentId = id;
                renderCanvas();
                focusInlineSectionInput();
            } else if (action === "cancel-add-section") {
                state.inlineSectionParentId = null;
                renderCanvas();
            } else if (action === "add-element") {
                openAddElementModal(id, label);
            } else if (action === "open-summary") {
                await openSummaryDrawer(id);
            } else if (action === "delete") {
                await handleDeleteNode(id, label);
            } else if (action === "toggle-diagram") {
                if (state.openDiagramIds.has(id)) {
                    state.openDiagramIds.delete(id);
                } else {
                    state.openDiagramIds.add(id);
                }
                renderCanvas();
            }
            return;
        }

        const songRow = e.target.closest("[data-open-song]");
        if (songRow) {
            state.selectedSongId = Number(songRow.dataset.openSong);
            state.inlineSectionParentId = null;
            state.openDiagramIds.clear();
            await refreshActiveWorkspace();
        }
    });

    dom.canvasInner.addEventListener("submit", async (e) => {
        const form = e.target.closest("[data-inline-section-parent]");
        if (!form) return;
        e.preventDefault();

        const parentId = Number(form.dataset.inlineSectionParent);
        const fd = new FormData(form);
        const name = fd.get("name").trim();
        const repeatCount = fd.get("repeatCount") ? Number(fd.get("repeatCount")) : 1;
        if (!name) return;

        try {
            await api(`/api/nodes/${parentId}/sections`, {
                method: "POST",
                body: JSON.stringify({ name, repeatCount })
            });
            state.inlineSectionParentId = null;
            showToast(`Added section "${name}"`);
            await refreshActiveWorkspace();
        } catch (err) {
            showToast(err.message, true);
        }
    });

    dom.modalCloseBtn.addEventListener("click", closeModal);
    dom.modalBackdrop.addEventListener("click", (e) => {
        if (e.target === dom.modalBackdrop || e.target.closest("[data-close-modal]")) {
            closeModal();
        }
    });

    document.addEventListener("keydown", (e) => {
        if (e.key !== "Escape") return;
        if (!dom.modalBackdrop.classList.contains("hidden")) {
            closeModal();
        } else if (state.drawerOpen) {
            closeSummaryDrawer();
        } else if (state.inlineSectionParentId !== null) {
            state.inlineSectionParentId = null;
            renderCanvas();
        }
    });

    // --- Boot ---
    syncPlaybackControls();
    loadLibrary({ autoSelectFirstSong: true });
})();
