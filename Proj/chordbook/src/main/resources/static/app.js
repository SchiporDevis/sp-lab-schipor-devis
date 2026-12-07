(() => {
    "use strict";

    const state = {
        songbooks: [],
        selectedSongbookId: null,
        activeTab: "tree", // "tree" | "summary"
        summaryTargetId: null,
        mode: "ORIGINAL",
        steps: 0,
        capo: 0,
        currentTree: null,
        currentSummary: null,
        openDiagramIds: new Set()
    };

    const dom = {
        songbookList: document.getElementById("songbookList"),
        toggleNewSongbookBtn: document.getElementById("toggleNewSongbookBtn"),
        newSongbookForm: document.getElementById("newSongbookForm"),
        cancelNewSongbookBtn: document.getElementById("cancelNewSongbookBtn"),
        sbTitle: document.getElementById("sbTitle"),
        sbDescription: document.getElementById("sbDescription"),
        sbInstrument: document.getElementById("sbInstrument"),
        modeSelect: document.getElementById("modeSelect"),
        transposeControl: document.getElementById("transposeControl"),
        stepsMinusBtn: document.getElementById("stepsMinusBtn"),
        stepsPlusBtn: document.getElementById("stepsPlusBtn"),
        stepsValue: document.getElementById("stepsValue"),
        capoControl: document.getElementById("capoControl"),
        capoSelect: document.getElementById("capoSelect"),
        tabTreeBtn: document.getElementById("tabTreeBtn"),
        tabSummaryBtn: document.getElementById("tabSummaryBtn"),
        emptyState: document.getElementById("emptyState"),
        treePanel: document.getElementById("treePanel"),
        summaryPanel: document.getElementById("summaryPanel"),
        modalBackdrop: document.getElementById("modalBackdrop"),
        modalTitle: document.getElementById("modalTitle"),
        modalBody: document.getElementById("modalBody"),
        modalCloseBtn: document.getElementById("modalCloseBtn"),
        toast: document.getElementById("toast")
    };

    let toastTimer = null;

    // --- API Helpers ---

    async function api(url, options = {}) {
        const config = {
            headers: { "Content-Type": "application/json" },
            ...options
        };
        const response = await fetch(url, config);
        if (response.status === 204) {
            return null;
        }
        const text = await response.text();
        const data = text ? JSON.parse(text) : null;
        if (!response.ok) {
            const msg = (data && data.message) ? data.message : `Request failed (${response.status})`;
            throw new Error(msg);
        }
        return data;
    }

    function showToast(message, isError = false) {
        dom.toast.textContent = message;
        dom.toast.classList.toggle("error", isError);
        dom.toast.classList.remove("hidden");
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => dom.toast.classList.add("hidden"), 3200);
    }

    function escapeHtml(value) {
        return String(value ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function formatInstrument(inst) {
        if (!inst) return "";
        const map = { GUITAR: "Guitar", PIANO: "Piano", BOTH: "Guitar & Piano" };
        return map[inst] || inst;
    }

    function formatSeconds(sec) {
        if (sec == null) return "";
        const total = Math.max(0, Number(sec));
        const m = Math.floor(total / 60);
        const s = total % 60;
        return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
    }

    // --- Data Loading ---

    async function loadSongbooks(preferredId = null) {
        try {
            const list = await api("/api/songbooks");
            state.songbooks = Array.isArray(list) ? list : [];

            if (preferredId && state.songbooks.some(sb => sb.id === preferredId)) {
                state.selectedSongbookId = preferredId;
            } else if (state.selectedSongbookId && !state.songbooks.some(sb => sb.id === state.selectedSongbookId)) {
                state.selectedSongbookId = state.songbooks[0]?.id ?? null;
            } else if (!state.selectedSongbookId && state.songbooks.length > 0) {
                state.selectedSongbookId = state.songbooks[0].id;
            }

            renderSidebar();

            if (!state.selectedSongbookId) {
                state.currentTree = null;
                state.currentSummary = null;
                state.summaryTargetId = null;
                renderWorkspaceVisibility();
                return;
            }

            if (!state.summaryTargetId) {
                state.summaryTargetId = state.selectedSongbookId;
            }

            await refreshActiveData();
        } catch (err) {
            showToast(err.message, true);
        }
    }

    async function refreshActiveData() {
        if (!state.selectedSongbookId) {
            renderWorkspaceVisibility();
            return;
        }
        await loadTreeView();
        if (state.activeTab === "summary") {
            await loadSummaryView(state.summaryTargetId || state.selectedSongbookId);
        }
        renderWorkspaceVisibility();
    }

    async function loadTreeView() {
        const params = new URLSearchParams({
            mode: state.mode,
            steps: String(state.steps),
            capo: String(state.capo)
        });
        try {
            state.currentTree = await api(`/api/nodes/${state.selectedSongbookId}/view?${params.toString()}`);
            renderTree();
        } catch (err) {
            showToast(err.message, true);
        }
    }

    async function loadSummaryView(targetNodeId) {
        const nodeId = targetNodeId || state.selectedSongbookId;
        if (!nodeId) return;
        state.summaryTargetId = nodeId;
        try {
            state.currentSummary = await api(`/api/nodes/${nodeId}/summary`);
            renderSummary();
        } catch (err) {
            // Target may have been deleted; fallback to active songbook
            if (nodeId !== state.selectedSongbookId) {
                state.summaryTargetId = state.selectedSongbookId;
                return loadSummaryView(state.selectedSongbookId);
            }
            showToast(err.message, true);
        }
    }

    // --- Sidebar Rendering ---

    function renderSidebar() {
        if (state.songbooks.length === 0) {
            dom.songbookList.innerHTML = `<li class="muted-note" style="padding:8px;">No songbooks yet. Create one above.</li>`;
            return;
        }

        dom.songbookList.innerHTML = state.songbooks.map(sb => {
            const activeClass = sb.id === state.selectedSongbookId ? "active" : "";
            const songCount = Array.isArray(sb.children) ? sb.children.length : null;
            const metaParts = [formatInstrument(sb.defaultInstrument)];
            if (songCount !== null) {
                metaParts.push(`${songCount} ${songCount === 1 ? "song" : "songs"}`);
            }
            return `
                <li class="songbook-item ${activeClass}" data-songbook-id="${sb.id}">
                    <div class="songbook-item-info">
                        <div class="songbook-item-title">${escapeHtml(sb.title)}</div>
                        <div class="songbook-item-meta">${escapeHtml(metaParts.filter(Boolean).join(" · "))}</div>
                    </div>
                </li>
            `;
        }).join("");
    }

    // --- Workspace Visibility & Tabs ---

    function renderWorkspaceVisibility() {
        const hasSelection = Boolean(state.selectedSongbookId && state.currentTree);
        dom.emptyState.classList.toggle("hidden", hasSelection);
        dom.treePanel.classList.toggle("hidden", !hasSelection || state.activeTab !== "tree");
        dom.summaryPanel.classList.toggle("hidden", !hasSelection || state.activeTab !== "summary");

        dom.tabTreeBtn.classList.toggle("active", state.activeTab === "tree");
        dom.tabTreeBtn.setAttribute("aria-selected", String(state.activeTab === "tree"));
        dom.tabSummaryBtn.classList.toggle("active", state.activeTab === "summary");
        dom.tabSummaryBtn.setAttribute("aria-selected", String(state.activeTab === "summary"));
    }

    async function switchTab(tab, summaryNodeId = null) {
        state.activeTab = tab;
        if (tab === "summary") {
            const target = summaryNodeId || state.selectedSongbookId;
            await loadSummaryView(target);
        }
        renderWorkspaceVisibility();
    }

    // --- Tree Rendering (<view>) ---

    function renderTree() {
        const sb = state.currentTree;
        if (!sb) {
            dom.treePanel.innerHTML = "";
            return;
        }

        const meta = sb.metadata || {};
        const songs = sb.children || [];

        const songsHtml = songs.length === 0
            ? `<div class="empty-state">
                    <h3>This songbook has no songs yet</h3>
                    <p>Click <strong>+ Add Song</strong> to start building your setlist.</p>
               </div>`
            : `<div class="song-list">${songs.map(renderSongNode).join("")}</div>`;

        dom.treePanel.innerHTML = `
            <div class="songbook-hero">
                <div>
                    <div style="display:flex; align-items:center; gap:8px; flex-wrap:wrap;">
                        <h2>${escapeHtml(sb.title)}</h2>
                        ${meta.defaultInstrument ? `<span class="badge badge-primary">${escapeHtml(formatInstrument(meta.defaultInstrument))}</span>` : ""}
                        <span class="badge">${songs.length} ${songs.length === 1 ? "song" : "songs"}</span>
                    </div>
                    ${meta.description ? `<p>${escapeHtml(meta.description)}</p>` : ""}
                </div>
                <div class="hero-actions">
                    <button class="btn btn-primary btn-sm" data-action="add-song" data-id="${sb.id}">+ Add Song</button>
                    <button class="btn btn-secondary btn-sm" data-action="summary" data-id="${sb.id}">Summary</button>
                    <button class="btn btn-danger-ghost btn-sm" data-action="delete" data-id="${sb.id}" data-label="${escapeHtml(sb.title)}">Delete</button>
                </div>
            </div>
            ${songsHtml}
        `;
    }

    function renderSongNode(song) {
        const m = song.metadata || {};
        const sections = song.children || [];

        const badges = [];
        if (m.originalKey) badges.push(`<span class="badge badge-primary">Key: ${escapeHtml(m.originalKey)}</span>`);
        if (m.bpm) badges.push(`<span class="badge">${escapeHtml(m.bpm)} BPM</span>`);
        if (m.timeSignature) badges.push(`<span class="badge">${escapeHtml(m.timeSignature)}</span>`);
        if (m.capoFret != null && m.capoFret > 0) badges.push(`<span class="badge badge-amber">Capo ${escapeHtml(m.capoFret)}</span>`);
        if (m.instrument) badges.push(`<span class="badge badge-teal">${escapeHtml(formatInstrument(m.instrument))}</span>`);

        const sectionsHtml = sections.length === 0
            ? `<p class="muted-note">No sections yet. Add an Intro, Verse, or Chorus.</p>`
            : sections.map(sec => renderSectionNode(sec, false)).join("");

        return `
            <article class="song-card">
                <div class="song-header">
                    <div class="song-title-block">
                        <h3>
                            ${escapeHtml(song.title)}
                            ${m.artist ? `<span class="song-artist">— ${escapeHtml(m.artist)}</span>` : ""}
                        </h3>
                        <div class="song-meta">${badges.join("")}</div>
                    </div>
                    <div class="node-actions">
                        <button class="btn btn-secondary btn-sm" data-action="add-section" data-id="${song.id}" data-label="${escapeHtml(song.title)}">+ Add Section</button>
                        <button class="btn btn-ghost btn-sm" data-action="summary" data-id="${song.id}">Summary</button>
                        <button class="btn btn-danger-ghost btn-sm" data-action="delete" data-id="${song.id}" data-label="${escapeHtml(song.title)}">Delete</button>
                    </div>
                </div>
                <div class="song-body">
                    ${sectionsHtml}
                </div>
            </article>
        `;
    }

    function renderSectionNode(section, isNested) {
        const m = section.metadata || {};
        const children = section.children || [];
        const repeatBadge = m.repeatCount && m.repeatCount > 1
            ? `<span class="badge badge-amber">×${escapeHtml(m.repeatCount)}</span>`
            : "";

        const childrenHtml = children.length === 0
            ? `<p class="muted-note">Empty section — add chords, notes, timing, or diagrams.</p>`
            : children.map(child =>
                child.type === "SONG_SECTION"
                    ? renderSectionNode(child, true)
                    : renderLeafNode(child)
            ).join("");

        return `
            <div class="section-card ${isNested ? "nested" : ""}">
                <div class="section-header">
                    <div class="section-title">
                        <span>${escapeHtml(section.title)}</span>
                        ${repeatBadge}
                        ${isNested ? `<span class="badge">Sub-section</span>` : ""}
                    </div>
                    <div class="node-actions">
                        <button class="btn btn-secondary btn-sm" data-action="add-element" data-id="${section.id}" data-label="${escapeHtml(section.title)}">+ Add Element</button>
                        <button class="btn btn-ghost btn-sm" data-action="add-section" data-id="${section.id}" data-label="${escapeHtml(section.title)}">+ Sub-section</button>
                        <button class="btn btn-ghost btn-sm" data-action="summary" data-id="${section.id}">Summary</button>
                        <button class="btn btn-danger-ghost btn-sm" data-action="delete" data-id="${section.id}" data-label="${escapeHtml(section.title)}">Delete</button>
                    </div>
                </div>
                <div class="elements-stack">
                    ${childrenHtml}
                </div>
            </div>
        `;
    }

    function renderLeafNode(node) {
        switch (node.type) {
            case "CHORD_PROGRESSION":
                return renderChordProgression(node);
            case "EAR_NOTE":
                return renderEarNote(node);
            case "TIMING_BLOCK":
                return renderTimingBlock(node);
            case "CHORD_DIAGRAM":
            case "CHORD_DIAGRAM_PROXY":
                return renderChordDiagram(node);
            default:
                return `
                    <div class="leaf-card">
                        <div class="leaf-main">${escapeHtml(node.type)} ${escapeHtml(node.title || "")}</div>
                        <button class="btn btn-danger-ghost btn-sm" data-action="delete" data-id="${node.id}" data-label="element">Delete</button>
                    </div>
                `;
        }
    }

    function renderChordProgression(node) {
        const m = node.metadata || {};
        const formatted = m.formattedChords || m.originalChords || "";
        const original = m.originalChords || "";
        const segments = formatted.split("|").map(s => s.trim()).filter(Boolean);

        const badgesHtml = segments.map((seg, idx) => {
            const sep = idx < segments.length - 1 ? `<span class="chord-sep">|</span>` : "";
            return `<span class="chord-badge">${escapeHtml(seg)}</span>${sep}`;
        }).join("");

        const showOriginalHint = original && formatted && original !== formatted;

        return `
            <div class="leaf-card">
                <div class="leaf-main">
                    <div class="leaf-type-label">
                        <span>Chord Progression</span>
                        ${m.instrument ? `<span class="badge">${escapeHtml(formatInstrument(m.instrument))}</span>` : ""}
                    </div>
                    <div class="chord-badges">${badgesHtml}</div>
                    ${showOriginalHint ? `<div class="chord-original-hint">Original: ${escapeHtml(original)}</div>` : ""}
                    ${m.lyricLine ? `<div class="lyric-line">“${escapeHtml(m.lyricLine)}”</div>` : ""}
                    ${m.rhythmPattern ? `<div class="leaf-submeta"><span class="badge">Rhythm: ${escapeHtml(m.rhythmPattern)}</span></div>` : ""}
                </div>
                <button class="btn btn-danger-ghost btn-sm" data-action="delete" data-id="${node.id}" data-label="chord progression">Delete</button>
            </div>
        `;
    }

    function renderEarNote(node) {
        const m = node.metadata || {};
        return `
            <div class="leaf-card leaf-ear-note">
                <div class="leaf-main">
                    <div class="leaf-type-label">
                        <span>Ear Note</span>
                        ${m.category ? `<span class="badge badge-amber">${escapeHtml(m.category)}</span>` : ""}
                    </div>
                    <div class="ear-note-text">${escapeHtml(m.content || "")}</div>
                </div>
                <button class="btn btn-danger-ghost btn-sm" data-action="delete" data-id="${node.id}" data-label="ear note">Delete</button>
            </div>
        `;
    }

    function renderTimingBlock(node) {
        const m = node.metadata || {};
        const pills = [];
        if (m.bars != null) pills.push(`<span class="badge badge-primary">${escapeHtml(m.bars)} bars</span>`);
        if (m.durationSeconds != null) pills.push(`<span class="badge">${formatSeconds(m.durationSeconds)} (${escapeHtml(m.durationSeconds)}s)</span>`);
        if (m.bpmOverride != null) pills.push(`<span class="badge badge-amber">BPM Override: ${escapeHtml(m.bpmOverride)}</span>`);
        if (m.difficulty) pills.push(`<span class="badge badge-teal">${escapeHtml(m.difficulty)}</span>`);

        return `
            <div class="leaf-card">
                <div class="leaf-main">
                    <div class="leaf-type-label"><span>Timing / Bars</span></div>
                    <div class="timing-pills">${pills.join("")}</div>
                </div>
                <button class="btn btn-danger-ghost btn-sm" data-action="delete" data-id="${node.id}" data-label="timing block">Delete</button>
            </div>
        `;
    }

    function renderChordDiagram(node) {
        const m = node.metadata || {};
        const isProxy = node.type === "CHORD_DIAGRAM_PROXY";
        const isOpen = state.openDiagramIds.has(node.id);

        return `
            <div class="leaf-card">
                <div class="leaf-main">
                    <div class="leaf-type-label">
                        <span>Chord Diagram</span>
                        ${isProxy ? `<span class="badge badge-primary">Lazy Proxy</span>` : ""}
                        ${m.instrument ? `<span class="badge">${escapeHtml(formatInstrument(m.instrument))}</span>` : ""}
                    </div>
                    <div class="diagram-row">
                        <span class="diagram-chord-name">${escapeHtml(m.chordName || node.title || "")}</span>
                        ${m.fingeringNotation ? `<span class="diagram-fingering">${escapeHtml(m.fingeringNotation)}</span>` : ""}
                        <button class="btn btn-secondary btn-sm" data-action="toggle-diagram" data-id="${node.id}">
                            ${isOpen ? "Hide Preview" : "Preview Diagram"}
                        </button>
                    </div>
                    ${isOpen ? renderDiagramPreview(m) : ""}
                </div>
                <button class="btn btn-danger-ghost btn-sm" data-action="delete" data-id="${node.id}" data-label="diagram ${escapeHtml(m.chordName || "")}">Delete</button>
            </div>
        `;
    }

    function renderDiagramPreview(m) {
        const visualSvg = m.instrument === "PIANO"
            ? buildPianoSvg(m.chordName, m.fingeringNotation)
            : buildGuitarSvg(m.chordName, m.fingeringNotation);

        return `
            <div class="diagram-preview-box">
                <div>${visualSvg}</div>
                <div class="diagram-preview-meta">
                    <div><strong>Chord:</strong> ${escapeHtml(m.chordName || "-")} (${escapeHtml(formatInstrument(m.instrument))})</div>
                    ${m.fingeringNotation ? `<div><strong>Fingering:</strong> <code>${escapeHtml(m.fingeringNotation)}</code></div>` : ""}
                    ${m.imageUrl ? `<div><strong>Asset URL:</strong> <code>${escapeHtml(m.imageUrl)}</code></div>` : ""}
                    <div><strong>Proxy Loaded:</strong> ${m.loaded ? "Yes (lazy loaded on &lt;view&gt;)" : "No"}</div>
                </div>
            </div>
        `;
    }

    function buildGuitarSvg(chordName, fingering) {
        // Parse standard 6-string guitar notation like "320003" or "xx0232"
        const clean = String(fingering || "").trim().replace(/\s+/g, "");
        const frets = clean.length === 6
            ? clean.split("").map(ch => (ch.toLowerCase() === "x" ? -1 : parseInt(ch, 10)))
            : [0, 0, 0, 0, 0, 0];

        const numericFrets = frets.filter(f => !Number.isNaN(f) && f > 0);
        const maxFret = numericFrets.length ? Math.max(...numericFrets) : 4;
        const minFret = numericFrets.length ? Math.min(...numericFrets) : 1;
        const startFret = maxFret > 4 ? minFret : 1;

        const w = 136;
        const h = 132;
        const left = 24;
        const top = 30;
        const stringGap = 18;
        const fretGap = 20;

        let svg = `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" xmlns="http://www.w3.org/2000/svg" style="background:#fff;border:1px solid #e2e6f0;border-radius:6px;">`;
        svg += `<text x="${w / 2}" y="15" text-anchor="middle" font-size="12" font-weight="700" fill="#182030" font-family="monospace">${escapeHtml(chordName || "")}</text>`;

        // Nut or starting fret indicator
        if (startFret === 1) {
            svg += `<line x1="${left}" y1="${top}" x2="${left + 5 * stringGap}" y2="${top}" stroke="#182030" stroke-width="3"/>`;
        } else {
            svg += `<text x="8" y="${top + 13}" font-size="10" fill="#5c667a" font-family="monospace">${startFret}fr</text>`;
        }

        // Horizontal fret lines
        for (let f = 0; f <= 4; f++) {
            const y = top + f * fretGap;
            svg += `<line x1="${left}" y1="${y}" x2="${left + 5 * stringGap}" y2="${y}" stroke="#cbd2e1" stroke-width="1"/>`;
        }
        // Vertical string lines
        for (let s = 0; s < 6; s++) {
            const x = left + s * stringGap;
            svg += `<line x1="${x}" y1="${top}" x2="${x}" y2="${top + 4 * fretGap}" stroke="#64748b" stroke-width="1.2"/>`;
        }

        // Finger dots / X / O markers
        frets.forEach((fret, idx) => {
            const x = left + idx * stringGap;
            if (fret === -1 || Number.isNaN(fret)) {
                svg += `<text x="${x}" y="${top - 6}" text-anchor="middle" font-size="10" font-weight="700" fill="#dc2626" font-family="monospace">×</text>`;
            } else if (fret === 0) {
                svg += `<circle cx="${x}" cy="${top - 9}" r="3.2" fill="none" stroke="#0d9488" stroke-width="1.5"/>`;
            } else {
                const rel = fret - startFret + 1;
                if (rel >= 1 && rel <= 4) {
                    const y = top + (rel - 0.5) * fretGap;
                    svg += `<circle cx="${x}" cy="${y}" r="5.5" fill="#4f46e5"/>`;
                }
            }
        });

        svg += `</svg>`;
        return svg;
    }

    function buildPianoSvg(chordName, fingering) {
        // Highlight notes parsed from notation like "C4-E4-G4" or "A3-C4-E4"
        const activeNotes = new Set(
            String(fingering || "")
                .toUpperCase()
                .split(/[-,\s]+/)
                .map(n => n.replace(/[0-9]/g, "").trim())
                .filter(Boolean)
        );

        const whiteKeys = ["C", "D", "E", "F", "G", "A", "B"];
        const blackKeys = [
            { note: "C#", alt: "DB", afterIndex: 0 },
            { note: "D#", alt: "EB", afterIndex: 1 },
            { note: "F#", alt: "GB", afterIndex: 3 },
            { note: "G#", alt: "AB", afterIndex: 4 },
            { note: "A#", alt: "BB", afterIndex: 5 }
        ];

        const keyW = 24;
        const w = whiteKeys.length * keyW + 16;
        const h = 112;
        const left = 8;
        const top = 26;

        let svg = `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" xmlns="http://www.w3.org/2000/svg" style="background:#fff;border:1px solid #e2e6f0;border-radius:6px;">`;
        svg += `<text x="${w / 2}" y="16" text-anchor="middle" font-size="12" font-weight="700" fill="#182030" font-family="monospace">${escapeHtml(chordName || "")}</text>`;

        whiteKeys.forEach((note, i) => {
            const x = left + i * keyW;
            const isActive = activeNotes.has(note);
            const fill = isActive ? "#c7d2fe" : "#ffffff";
            svg += `<rect x="${x}" y="${top}" width="${keyW}" height="74" fill="${fill}" stroke="#94a3b8" stroke-width="1"/>`;
            svg += `<text x="${x + keyW / 2}" y="${top + 66}" text-anchor="middle" font-size="9" font-weight="${isActive ? "700" : "400"}" fill="${isActive ? "#312e81" : "#64748b"}" font-family="monospace">${note}</text>`;
        });

        blackKeys.forEach(bk => {
            const x = left + (bk.afterIndex + 1) * keyW - 7;
            const isActive = activeNotes.has(bk.note) || activeNotes.has(bk.alt);
            const fill = isActive ? "#4f46e5" : "#1e293b";
            svg += `<rect x="${x}" y="${top}" width="14" height="44" rx="2" fill="${fill}"/>`;
        });

        svg += `</svg>`;
        return svg;
    }

    // --- Summary Rendering (<summary>) ---

    function collectSummaryScopes(tree) {
        const scopes = [];
        if (!tree) return scopes;
        scopes.push({ id: tree.id, label: `Songbook: ${tree.title}` });
        const pushSections = (nodes, songTitle, depth) => {
            (nodes || []).forEach(node => {
                if (node.type === "SONG_SECTION") {
                    const indent = "  ".repeat(depth);
                    scopes.push({ id: node.id, label: `${indent}↳ Section: ${songTitle} / ${node.title}` });
                    pushSections(node.children, songTitle, depth + 1);
                }
            });
        };
        (tree.children || []).forEach(song => {
            scopes.push({ id: song.id, label: `Song: ${song.title}` });
            pushSections(song.children, song.title, 1);
        });
        return scopes;
    }

    function renderSummary() {
        const s = state.currentSummary;
        if (!s) {
            dom.summaryPanel.innerHTML = "";
            return;
        }

        const scopes = collectSummaryScopes(state.currentTree);
        const scopeOptions = scopes.map(sc =>
            `<option value="${sc.id}" ${sc.id === state.summaryTargetId ? "selected" : ""}>${escapeHtml(sc.label)}</option>`
        ).join("");

        const uniqueChords = s.uniqueChords || [];
        const freq = s.chordFrequency || {};
        const chordsHtml = uniqueChords.length === 0
            ? `<p class="muted-note">No chords found in this node.</p>`
            : `<div class="chord-freq-list">
                ${uniqueChords.map(ch => `
                    <span class="chord-freq-pill">
                        <span>${escapeHtml(ch)}</span>
                        ${freq[ch] != null ? `<span class="chord-freq-count">×${escapeHtml(freq[ch])}</span>` : ""}
                    </span>
                `).join("")}
               </div>`;

        const keysUsed = s.keysUsed || [];
        const keysHtml = keysUsed.length > 0
            ? keysUsed.map(k => `<span class="badge badge-primary">${escapeHtml(k)}</span>`).join(" ")
            : `<span class="muted-note">—</span>`;

        const elementCounts = s.elementCounts || {};
        const breakdownEntries = Object.entries(elementCounts);
        const breakdownHtml = breakdownEntries.length === 0
            ? `<p class="muted-note">No leaf elements yet.</p>`
            : `<div class="breakdown-grid">
                ${breakdownEntries.map(([type, count]) =>
                    `<span class="badge">${escapeHtml(type.replace(/_/g, " "))}: <strong>${escapeHtml(count)}</strong></span>`
                ).join("")}
               </div>`;

        dom.summaryPanel.innerHTML = `
            <div class="summary-header">
                <div>
                    <span class="badge badge-primary">${escapeHtml(s.targetType)}</span>
                    <h2>${escapeHtml(s.targetTitle || "Summary")}</h2>
                </div>
                <div class="summary-scope">
                    <label for="summaryScopeSelect" class="control-label">Scope</label>
                    <select id="summaryScopeSelect">${scopeOptions}</select>
                </div>
            </div>

            <div class="stats-grid">
                <div class="stat-card">
                    <div class="stat-label">Total Songs</div>
                    <div class="stat-value">${escapeHtml(s.totalSongs)}</div>
                </div>
                <div class="stat-card">
                    <div class="stat-label">Total Sections</div>
                    <div class="stat-value">${escapeHtml(s.totalSections)}</div>
                </div>
                <div class="stat-card">
                    <div class="stat-label">Total Duration</div>
                    <div class="stat-value">${escapeHtml(s.formattedDuration || "00:00")}</div>
                    <div class="stat-sub">${escapeHtml(s.totalDurationSeconds)} seconds</div>
                </div>
                <div class="stat-card">
                    <div class="stat-label">Total Bars</div>
                    <div class="stat-value">${escapeHtml(s.totalBars)}</div>
                </div>
                <div class="stat-card">
                    <div class="stat-label">Average BPM</div>
                    <div class="stat-value">${s.averageBpm ? Number(s.averageBpm).toFixed(1) : "—"}</div>
                </div>
                <div class="stat-card">
                    <div class="stat-label">Total Elements</div>
                    <div class="stat-value">${escapeHtml(s.totalElements)}</div>
                </div>
            </div>

            <div class="summary-section-card">
                <h3>Unique Chords Used (${uniqueChords.length})</h3>
                ${chordsHtml}
            </div>

            <div class="summary-section-card">
                <h3>Keys &amp; Element Breakdown</h3>
                <div style="margin-bottom:10px;">
                    <span class="control-label" style="margin-right:8px;">Keys:</span>
                    ${keysHtml}
                </div>
                ${breakdownHtml}
            </div>
        `;

        const scopeSelect = document.getElementById("summaryScopeSelect");
        if (scopeSelect) {
            scopeSelect.addEventListener("change", (e) => {
                loadSummaryView(Number(e.target.value));
            });
        }
    }

    // --- Modal & <add> Forms ---

    function openModal(title, bodyHtml) {
        dom.modalTitle.textContent = title;
        dom.modalBody.innerHTML = bodyHtml;
        dom.modalBackdrop.classList.remove("hidden");
    }

    function closeModal() {
        dom.modalBackdrop.classList.add("hidden");
        dom.modalBody.innerHTML = "";
    }

    function openAddSongModal(songbookId) {
        openModal("Add Song", `
            <form id="addSongForm" class="modal-form">
                <label>
                    <span>Title *</span>
                    <input name="title" type="text" placeholder="e.g. Wonderwall" required>
                </label>
                <label>
                    <span>Artist</span>
                    <input name="artist" type="text" placeholder="e.g. Oasis">
                </label>
                <div class="form-row">
                    <label>
                        <span>Original Key</span>
                        <input name="originalKey" type="text" placeholder="e.g. F#m, G, C">
                    </label>
                    <label>
                        <span>BPM</span>
                        <input name="bpm" type="number" min="20" max="300" placeholder="e.g. 87">
                    </label>
                </div>
                <div class="form-row">
                    <label>
                        <span>Time Signature</span>
                        <input name="timeSignature" type="text" value="4/4" placeholder="4/4">
                    </label>
                    <label>
                        <span>Capo Fret (0–12)</span>
                        <input name="capoFret" type="number" min="0" max="12" value="0">
                    </label>
                </div>
                <label>
                    <span>Instrument</span>
                    <select name="instrument">
                        <option value="GUITAR">Guitar</option>
                        <option value="PIANO">Piano</option>
                        <option value="BOTH">Both</option>
                    </select>
                </label>
                <div class="form-actions">
                    <button type="button" class="btn btn-ghost" data-close-modal>Cancel</button>
                    <button type="submit" class="btn btn-primary">Add Song</button>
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
                await api(`/api/songbooks/${songbookId}/songs`, {
                    method: "POST",
                    body: JSON.stringify(payload)
                });
                closeModal();
                showToast(`Added song "${payload.title}"`);
                await loadSongbooks(state.selectedSongbookId);
            } catch (err) {
                showToast(err.message, true);
            }
        });
    }

    function openAddSectionModal(parentId, parentLabel) {
        openModal(`Add Section to ${parentLabel}`, `
            <form id="addSectionForm" class="modal-form">
                <label>
                    <span>Section Name *</span>
                    <input name="name" type="text" placeholder="e.g. Intro, Verse 1, Chorus, Bridge" required>
                </label>
                <label>
                    <span>Repeat Count</span>
                    <input name="repeatCount" type="number" min="1" max="32" value="1">
                </label>
                <div class="form-actions">
                    <button type="button" class="btn btn-ghost" data-close-modal>Cancel</button>
                    <button type="submit" class="btn btn-primary">Add Section</button>
                </div>
            </form>
        `);

        document.getElementById("addSectionForm").addEventListener("submit", async (e) => {
            e.preventDefault();
            const fd = new FormData(e.target);
            const payload = {
                name: fd.get("name").trim(),
                repeatCount: fd.get("repeatCount") ? Number(fd.get("repeatCount")) : 1
            };
            try {
                await api(`/api/nodes/${parentId}/sections`, {
                    method: "POST",
                    body: JSON.stringify(payload)
                });
                closeModal();
                showToast(`Added section "${payload.name}"`);
                await refreshActiveData();
            } catch (err) {
                showToast(err.message, true);
            }
        });
    }

    function openAddElementModal(sectionId, sectionLabel) {
        openModal(`Add Element to ${sectionLabel}`, `
            <form id="addElementForm" class="modal-form">
                <label>
                    <span>Element Type *</span>
                    <select id="leafTypeSelect" name="type">
                        <option value="CHORD_PROGRESSION">Chord Progression</option>
                        <option value="EAR_NOTE">Ear Note (Playing Cue)</option>
                        <option value="TIMING_BLOCK">Timing / Bars</option>
                        <option value="CHORD_DIAGRAM">Chord Diagram (Lazy Proxy)</option>
                    </select>
                </label>

                <div id="fields_CHORD_PROGRESSION" class="leaf-field-group">
                    <label>
                        <span>Chords *</span>
                        <input name="chords" type="text" placeholder="e.g. G | D | Em | C">
                    </label>
                    <label>
                        <span>Lyric Line</span>
                        <input name="lyricLine" type="text" placeholder="Optional lyric or cue">
                    </label>
                    <div class="form-row">
                        <label>
                            <span>Rhythm Pattern</span>
                            <input name="rhythmPattern" type="text" placeholder="e.g. D DU UDU">
                        </label>
                        <label>
                            <span>Instrument</span>
                            <select name="progInstrument">
                                <option value="GUITAR">Guitar</option>
                                <option value="PIANO">Piano</option>
                                <option value="BOTH">Both</option>
                            </select>
                        </label>
                    </div>
                </div>

                <div id="fields_EAR_NOTE" class="leaf-field-group hidden">
                    <label>
                        <span>Category</span>
                        <input name="category" type="text" placeholder="e.g. Strumming Cue, Left Hand Bass, Dynamics">
                    </label>
                    <label>
                        <span>Note Content *</span>
                        <textarea name="content" placeholder="Tips for playing by ear..."></textarea>
                    </label>
                </div>

                <div id="fields_TIMING_BLOCK" class="leaf-field-group hidden">
                    <div class="form-row">
                        <label>
                            <span>Bars</span>
                            <input name="bars" type="number" min="1" placeholder="e.g. 4">
                        </label>
                        <label>
                            <span>Duration (seconds)</span>
                            <input name="durationSeconds" type="number" min="1" placeholder="e.g. 16">
                        </label>
                    </div>
                    <div class="form-row">
                        <label>
                            <span>BPM Override</span>
                            <input name="bpmOverride" type="number" min="20" max="300" placeholder="Optional">
                        </label>
                        <label>
                            <span>Difficulty</span>
                            <select name="difficulty">
                                <option value="EASY">EASY</option>
                                <option value="MEDIUM">MEDIUM</option>
                                <option value="HARD">HARD</option>
                            </select>
                        </label>
                    </div>
                </div>

                <div id="fields_CHORD_DIAGRAM" class="leaf-field-group hidden">
                    <div class="form-row">
                        <label>
                            <span>Chord Name *</span>
                            <input name="chordName" type="text" placeholder="e.g. Em7, Cadd9, F">
                        </label>
                        <label>
                            <span>Instrument</span>
                            <select name="diagInstrument">
                                <option value="GUITAR">Guitar</option>
                                <option value="PIANO">Piano</option>
                            </select>
                        </label>
                    </div>
                    <label>
                        <span>Fingering Notation</span>
                        <input name="fingeringNotation" type="text" placeholder="Guitar: 320003 | Piano: C4-E4-G4">
                    </label>
                    <label>
                        <span>Image / SVG URL</span>
                        <input name="imageUrl" type="text" placeholder="/images/chords/guitar-G.svg">
                    </label>
                </div>

                <div class="form-actions">
                    <button type="button" class="btn btn-ghost" data-close-modal>Cancel</button>
                    <button type="submit" class="btn btn-primary">Add Element</button>
                </div>
            </form>
        `);

        const typeSelect = document.getElementById("leafTypeSelect");
        const groups = dom.modalBody.querySelectorAll(".leaf-field-group");

        function updateVisibleGroup() {
            const selected = typeSelect.value;
            groups.forEach(g => g.classList.toggle("hidden", g.id !== `fields_${selected}`));
        }
        typeSelect.addEventListener("change", updateVisibleGroup);
        updateVisibleGroup();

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
                    category: fd.get("category").trim() || "Tip",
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
                await refreshActiveData();
            } catch (err) {
                showToast(err.message, true);
            }
        });
    }

    async function handleDeleteNode(nodeId, label) {
        if (!window.confirm(`Delete "${label}"? This also deletes any nested children.`)) {
            return;
        }
        try {
            await api(`/api/nodes/${nodeId}`, { method: "DELETE" });
            showToast(`Deleted "${label}"`);
            if (nodeId === state.selectedSongbookId) {
                state.selectedSongbookId = null;
                state.summaryTargetId = null;
            }
            await loadSongbooks(state.selectedSongbookId);
        } catch (err) {
            showToast(err.message, true);
        }
    }

    // --- Event Listeners ---

    dom.toggleNewSongbookBtn.addEventListener("click", () => {
        dom.newSongbookForm.classList.toggle("hidden");
        if (!dom.newSongbookForm.classList.contains("hidden")) {
            dom.sbTitle.focus();
        }
    });

    dom.cancelNewSongbookBtn.addEventListener("click", () => {
        dom.newSongbookForm.reset();
        dom.newSongbookForm.classList.add("hidden");
    });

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
            dom.newSongbookForm.reset();
            dom.newSongbookForm.classList.add("hidden");
            showToast(`Created songbook "${created.title}"`);
            state.summaryTargetId = created.id;
            await loadSongbooks(created.id);
        } catch (err) {
            showToast(err.message, true);
        }
    });

    dom.songbookList.addEventListener("click", async (e) => {
        const item = e.target.closest("[data-songbook-id]");
        if (!item) return;
        const id = Number(item.dataset.songbookId);
        if (id === state.selectedSongbookId) return;
        state.selectedSongbookId = id;
        state.summaryTargetId = id;
        state.openDiagramIds.clear();
        renderSidebar();
        await refreshActiveData();
    });

    function syncModeControls() {
        dom.transposeControl.classList.toggle("hidden", state.mode !== "TRANSPOSE");
        dom.capoControl.classList.toggle("hidden", state.mode !== "GUITAR_CAPO");
        dom.stepsValue.textContent = `${state.steps > 0 ? "+" : ""}${state.steps} st`;
    }

    dom.modeSelect.addEventListener("change", async () => {
        state.mode = dom.modeSelect.value;
        syncModeControls();
        if (state.selectedSongbookId) {
            await loadTreeView();
        }
    });

    dom.stepsMinusBtn.addEventListener("click", async () => {
        state.steps = Math.max(-12, state.steps - 1);
        syncModeControls();
        if (state.selectedSongbookId) await loadTreeView();
    });

    dom.stepsPlusBtn.addEventListener("click", async () => {
        state.steps = Math.min(12, state.steps + 1);
        syncModeControls();
        if (state.selectedSongbookId) await loadTreeView();
    });

    dom.capoSelect.addEventListener("change", async () => {
        state.capo = Number(dom.capoSelect.value);
        if (state.selectedSongbookId) await loadTreeView();
    });

    dom.tabTreeBtn.addEventListener("click", () => switchTab("tree"));
    dom.tabSummaryBtn.addEventListener("click", () => switchTab("summary", state.selectedSongbookId));

    dom.treePanel.addEventListener("click", async (e) => {
        const btn = e.target.closest("[data-action]");
        if (!btn) return;

        const action = btn.dataset.action;
        const id = Number(btn.dataset.id);
        const label = btn.dataset.label || "";

        if (action === "add-song") {
            openAddSongModal(id);
        } else if (action === "add-section") {
            openAddSectionModal(id, label);
        } else if (action === "add-element") {
            openAddElementModal(id, label);
        } else if (action === "summary") {
            await switchTab("summary", id);
        } else if (action === "delete") {
            await handleDeleteNode(id, label);
        } else if (action === "toggle-diagram") {
            if (state.openDiagramIds.has(id)) {
                state.openDiagramIds.delete(id);
            } else {
                state.openDiagramIds.add(id);
            }
            renderTree();
        }
    });

    dom.modalCloseBtn.addEventListener("click", closeModal);
    dom.modalBackdrop.addEventListener("click", (e) => {
        if (e.target === dom.modalBackdrop || e.target.closest("[data-close-modal]")) {
            closeModal();
        }
    });
    document.addEventListener("keydown", (e) => {
        if (e.key === "Escape" && !dom.modalBackdrop.classList.contains("hidden")) {
            closeModal();
        }
    });

    // --- Init ---
    syncModeControls();
    loadSongbooks();
})();
