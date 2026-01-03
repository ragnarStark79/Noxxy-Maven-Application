// Dashboard JavaScript - Liquid Glass Edition
const API_BASE_URL = 'http://localhost:8081/api';

// Polyfill for crypto.randomUUID (for insecure contexts or older browsers)
if (!crypto.randomUUID) {
    crypto.randomUUID = function () {
        return ([1e7] + -1e3 + -4e3 + -8e3 + -1e11).replace(/[018]/g, c =>
            (c ^ crypto.getRandomValues(new Uint8Array(1))[0] & 15 >> c / 4).toString(16)
        );
    };
}

// Auth Check
const token = localStorage.getItem('token');
const username = localStorage.getItem('username');
if (!token) window.location.href = 'index.html';

// State
let notes = [];
let folders = [];
let currentView = 'all';
let selectedFolderId = null;
let editingNoteId = null;

// DOM
const notesGrid = document.getElementById('notesGrid');
const viewTitle = document.getElementById('viewTitle');
const sidebar = document.getElementById('sidebar');
const siderbarToggle = document.getElementById('siderbarToggle');
const sidebarClose = document.getElementById('sidebarClose');
const noteModal = document.getElementById('noteModal');
const alertModal = document.getElementById('alertModal');
const themeToggle = document.getElementById('themeToggle');
const sunIcon = themeToggle.querySelector('.sun-icon');
const moonIcon = themeToggle.querySelector('.moon-icon');

const alertTitle = document.getElementById('alertTitle');
const alertMessage = document.getElementById('alertMessage');
const alertIcon = document.getElementById('alertIcon');
const alertButtons = document.getElementById('alertButtons');

// Init
init();

async function init() {
    document.getElementById('userAvatar').textContent = username.charAt(0).toUpperCase();
    initTheme();
    await Promise.all([loadFolders(), loadNotes()]);

    // Intro Animation - Desktop Only
    if (window.innerWidth > 768) {
        gsap.from('.sidebar', { x: -30, opacity: 0, duration: 1, ease: 'power3.out' });
        gsap.from('.topbar', { y: -30, opacity: 0, duration: 1, ease: 'power3.out', delay: 0.2 });
    }
    gsap.to('.ambient-orb', { opacity: 0.6, duration: 2 });

    setupEventListeners();
    await loadAiSettings(); // Load initial AI settings
}

function initTheme() {
    const saved = localStorage.getItem('theme');
    const sysDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
    if (saved === 'dark' || (!saved && sysDark)) setTheme('dark');
    else setTheme('light');
}

function setTheme(theme) {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('theme', theme);
    if (theme === 'dark') {
        sunIcon.classList.remove('hidden');
        moonIcon.classList.add('hidden');
    } else {
        sunIcon.classList.add('hidden');
        moonIcon.classList.remove('hidden');
    }
}

function setupEventListeners() {
    // Sidebar
    siderbarToggle.addEventListener('click', () => {
        sidebar.classList.add('active');
        gsap.fromTo(sidebar, { x: '-100%' }, { x: '0%', duration: 0.4, ease: 'power3.out' });
    });

    const closeSidebar = () => {
        gsap.to(sidebar, { x: '-100%', duration: 0.3, ease: 'power3.in', onComplete: () => sidebar.classList.remove('active') });
    };

    sidebarClose.addEventListener('click', closeSidebar);

    // Add overlay click listener
    const overlay = document.getElementById('sidebarOverlay');
    if (overlay) overlay.addEventListener('click', closeSidebar);

    // Theme
    themeToggle.addEventListener('click', () => {
        const current = document.documentElement.getAttribute('data-theme');
        setTheme(current === 'dark' ? 'light' : 'dark');
    });

    // Nav
    document.querySelectorAll('.nav-item[data-view]').forEach(item => {
        item.addEventListener('click', (e) => {
            e.preventDefault();
            switchView(item.dataset.view);
            if (window.innerWidth <= 768) closeSidebar();
        });
    });

    // CRUD
    document.getElementById('addFolderBtn').addEventListener('click', openFolderModal);
    document.getElementById('addNoteBtn').addEventListener('click', () => openNoteModal());

    // Search
    const handleSearch = debounce(() => {
        filterNotes(document.getElementById('searchInput').value.toLowerCase());
    }, 300);
    document.getElementById('searchInput').addEventListener('input', handleSearch);

    // Modal
    document.querySelectorAll('.btn-close').forEach(btn => {
        btn.addEventListener('click', (e) => {
            if (e.target.closest('#noteModal')) closeNoteModal();
            else closeAlertModal();
        });
    });

    document.getElementById('cancelNote').addEventListener('click', closeNoteModal);
    document.getElementById('noteForm').addEventListener('submit', saveNote);

    // Folder Modal
    document.getElementById('cancelFolder').addEventListener('click', closeFolderModal);
    document.getElementById('folderForm').addEventListener('submit', createFolder);

    document.getElementById('logoutBtn').addEventListener('click', logout);
}

// Data Logic
async function loadFolders() {
    try {
        folders = await apiCall('/folders');
        renderFolders();
    } catch (err) { console.error(err); }
}

function renderFolders() {
    const list = document.getElementById('foldersList');
    list.innerHTML = folders.map(f => `
        <div class="folder-item-container" style="display: flex; align-items: center; justify-content: space-between; padding-right: 1rem;">
            <a href="#" class="nav-item folder-link" data-folder="${f.id}" style="border: none; flex: 1; background: transparent;">
                <i class="ph ph-folder" style="font-size: 1.2rem;"></i>
                <span>${escapeHtml(f.name)}</span>
            </a>
            <button onclick="deleteFolder('${f.id}')" style="background: none; border: none; cursor: pointer; color: var(--text-muted); opacity: 0.6; transition: 0.2s;" title="Delete">
                <i class="ph ph-x"></i>
            </button>
        </div>
    `).join('');

    list.querySelectorAll('.folder-link').forEach(link => {
        link.addEventListener('click', (e) => {
            e.preventDefault();
            filterByFolder(link.dataset.folder, link.querySelector('span').textContent);
            if (window.innerWidth <= 768) document.getElementById('sidebarClose').click();
        });
    });

    const select = document.getElementById('noteFolder');
    select.innerHTML = '<option value="">No Folder</option>' +
        folders.map(f => `<option value="${f.id}">${escapeHtml(f.name)}</option>`).join('');
}

async function loadNotes() {
    try {
        let url = '/notes';
        const params = new URLSearchParams();
        if (currentView === 'starred') params.append('favorites', 'true');
        if (currentView === 'archived') params.append('archived', 'true');
        if (currentView === 'trash') params.append('includeTrash', 'true');
        if (selectedFolderId) params.append('folderId', selectedFolderId);

        const str = params.toString();
        if (str) url += '?' + str;

        notes = await apiCall(url);

        if (currentView === 'trash') notes = notes.filter(n => n.deletedAt);
        else if (currentView === 'reminders') {
            notes = notes.filter(n => n.reminderAt && !n.deletedAt);
            notes.sort((a, b) => new Date(a.reminderAt) - new Date(b.reminderAt));
        } else notes = notes.filter(n => !n.deletedAt);

        renderNotes();
    } catch (err) { console.error(err); showAlert('Error', 'Failed to load notes', 'error'); }
}

function renderNotes(filtered = null) {
    const display = filtered || notes;

    if (display.length === 0) {
        notesGrid.innerHTML = `
            <div style="grid-column: 1/-1; text-align: center; padding: 4rem; opacity: 0.5;">
                <i class="ph ph-notepad" style="font-size: 4rem; margin-bottom: 1rem; color: var(--text-muted);"></i>
                <h3>No notes found</h3>
                <p>Create a new note to get started.</p>
            </div>
        `;
        return;
    }

    notesGrid.innerHTML = display.map(note => `
        <div class="note-card" onclick="editNote('${note.id}')">
            <div style="display: flex; justify-content: space-between; align-items: flex-start;">
                <div class="note-title">${escapeHtml(note.title)}</div>
                <div style="display: flex; gap: 4px;">
                    ${note.isFavorite ? '<i class="ph ph-star-fill" style="color: #f59e0b;"></i>' : ''}
                    ${note.isArchived ? '<i class="ph ph-archive-box" style="color: var(--text-secondary);"></i>' : ''}
                </div>
            </div>
            
            <div class="note-content">${escapeHtml(note.content || '')}</div>
            
            <div class="note-footer">
                <div style="display: flex; align-items: center; gap: 0.5rem;">
                    <span>${formatDate(note.updatedAt)}</span>
                    ${note.reminderAt ? `<span style="color: var(--primary); font-weight: 600; display: flex; align-items: center; gap: 4px;"><i class="ph ph-clock"></i> ${formatDate(note.reminderAt)}</span>` : ''}
                </div>

                <div class="note-actions" onclick="event.stopPropagation()">
                    <button class="icon-btn" onclick="toggleFavorite('${note.id}', event)" title="Favorite">
                        <i class="${note.isFavorite ? 'ph ph-star-fill' : 'ph ph-star'}"></i>
                    </button>
                    ${note.deletedAt ? `
                        <button class="icon-btn" onclick="restoreNote('${note.id}', event)" title="Restore"><i class="ph ph-arrow-u-up-left"></i></button>
                        <button class="icon-btn" onclick="deleteNotePermanent('${note.id}', event)" title="Delete Forever" style="color: #ef4444;"><i class="ph ph-trash"></i></button>
                    ` : `
                        <button class="icon-btn" onclick="deleteNote('${note.id}', event)" title="Trash"><i class="ph ph-trash"></i></button>
                    `}
                </div>
            </div>
            ${(!note.deletedAt && globalAiEnabled) ? `<div class="ai-badge"><i class="ph ph-sparkle-fill"></i> AI Enabled</div>` : ''}
        </div>
    `).join('');

    // Stagger Animation
    gsap.from('.note-card', {
        y: 30,
        opacity: 0,
        duration: 0.5,
        stagger: 0.05,
        ease: 'back.out(1.2)'
    });
}

function filterNotes(q) {
    if (!q) { renderNotes(); return; }
    renderNotes(notes.filter(n => n.title.toLowerCase().includes(q) || (n.content && n.content.toLowerCase().includes(q))));
}

function switchView(view) {
    currentView = view;
    selectedFolderId = null;
    document.querySelectorAll('.nav-item').forEach(i => i.classList.remove('active'));
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add('active');

    const titles = { all: 'All Notes', reminders: 'Reminders', starred: 'Favorites', archived: 'Archive', trash: 'Trash' };
    viewTitle.textContent = titles[view];
    loadNotes();
}

function filterByFolder(id, name) {
    currentView = 'all';
    selectedFolderId = id;
    document.querySelectorAll('.nav-item').forEach(i => i.classList.remove('active'));
    document.querySelector(`.folder-link[data-folder="${id}"]`).classList.add('active');
    viewTitle.textContent = name;
    loadNotes();
}

// Actions
const folderModal = document.getElementById('folderModal');

function openFolderModal() {
    document.getElementById('folderForm').reset();
    folderModal.classList.add('active');
    setTimeout(() => {
        const input = document.getElementById('folderNameInput');
        if (input) input.focus();
    }, 100);
}

function closeFolderModal() {
    folderModal.classList.remove('active');
}

async function createFolder(e) {
    if (e) e.preventDefault();
    const name = document.getElementById('folderNameInput').value;
    if (!name) return;
    try {
        await apiCall('/folders', 'POST', { name });
        closeFolderModal();
        showAlert('Success', 'Folder created', 'success');
        loadFolders();
    } catch (err) { showAlert('Error', err.message, 'error'); }
}

async function deleteFolder(id) {
    showAlert('Delete Folder', 'Delete this folder? Notes inside will remain.', 'warning', async () => {
        try {
            await apiCall(`/folders/${id}`, 'DELETE');
            showAlert('Success', 'Folder deleted', 'success');
            loadFolders();
            if (selectedFolderId === id) switchView('all');
        } catch (e) { showAlert('Error', 'Failed to delete', 'error'); }
    });
}

function openNoteModal(note = null) {
    editingNoteId = note ? note.id : null;
    document.getElementById('modalTitle').textContent = note ? 'Edit Note' : 'New Note';
    if (note) {
        document.getElementById('noteId').value = note.id; // Critical: Set hidden ID
        document.getElementById('noteTitle').value = note.title;
        document.getElementById('noteContent').value = note.content || '';
        document.getElementById('noteFolder').value = note.folderId || '';
        document.getElementById('noteReminder').value = note.reminderAt ? note.reminderAt.slice(0, 16) : '';
    } else {
        document.getElementById('noteId').value = ''; // Clear for new note
        document.getElementById('noteForm').reset();
    }
    // Render Persistent AI Blocks
    const appendedContainer = document.getElementById('aiAppendedContent');
    if (appendedContainer) {
        appendedContainer.innerHTML = ''; // Clear previous

        // Add Header if needed (or if blocks exist)
        // We always add header container, but verify visibility
        const header = document.createElement('div');
        header.className = 'ai-appended-header';
        header.innerHTML = '<i class="ph ph-magic-wand"></i> AI Enhancements';
        appendedContainer.appendChild(header);

        if (note && note.aiData && note.aiData.appendedBlocks && note.aiData.appendedBlocks.length > 0) {
            note.aiData.appendedBlocks.forEach(block => {
                const blockEl = document.createElement('div');
                blockEl.className = 'ai-block';
                blockEl.innerHTML = `
                    <div class="ai-block-title">
                        <i class="ph ph-sparkle"></i> ${(block.feature || 'AI').toUpperCase()} Result
                        <button type="button" onclick="this.parentElement.parentElement.remove()" style="float: right; background: none; border: none; cursor: pointer; color: var(--text-muted);"><i class="ph ph-trash"></i></button>
                    </div>
                    <div class="ai-block-content" style="white-space: pre-wrap; line-height: 1.6;">${block.content}</div>
                `;
                appendedContainer.appendChild(blockEl);
            });
            appendedContainer.style.display = 'block';
            appendedContainer.classList.add('visible');
        } else {
            appendedContainer.style.display = 'none';
            appendedContainer.classList.remove('visible');
        }
    }

    // (Old clearing logic removed)


    // AI Tools Visibility
    const aiTools = document.getElementById('aiMagicTools');
    const resultsArea = document.getElementById('aiResultsArea');
    if (aiTools) {
        if (globalAiEnabled) {
            aiTools.classList.add('visible');
            resultsArea.innerHTML = '';
            resultsArea.classList.remove('show');
        } else {
            aiTools.classList.remove('visible');
        }
    }

    noteModal.classList.add('active');
}

function closeNoteModal() { noteModal.classList.remove('active'); }

async function saveNote(e) {
    e.preventDefault();

    // Main content remains clean (user text only)
    let content = document.getElementById('noteContent').value;

    // Gather AI blocks
    const appendedContainer = document.getElementById('aiAppendedContent');
    const blockElements = appendedContainer ? appendedContainer.querySelectorAll('.ai-block') : [];

    const aiBlocks = Array.from(blockElements).map(block => {
        const titleEl = block.querySelector('.ai-block-title');
        const contentEl = block.querySelector('.ai-block-content');

        // Extract feature name from title (e.g., "SUMMARY Result" -> "summary")
        let feature = 'unknown';
        if (titleEl) {
            const rawTitle = titleEl.textContent.trim(); // "✨ SUMMARY Result"
            const parts = rawTitle.split(' ');
            if (parts.length > 1) feature = parts[1].toLowerCase(); // "summary"
        }

        return {
            id: crypto.randomUUID(),
            feature: feature,
            content: contentEl ? contentEl.innerText : '',
            html: contentEl ? contentEl.innerHTML : '',
            appendedAt: new Date().toISOString()
        };
    });

    // Construct AI Data object
    // Preserve existing AI data to avoid wiping summaries/translations
    let existingAiData = {};
    if (editingNoteId) {
        const currentNote = notes.find(n => n.id === editingNoteId);
        if (currentNote && currentNote.aiData) {
            existingAiData = { ...currentNote.aiData };
        }
    }

    const aiData = {
        ...existingAiData,
        appendedBlocks: aiBlocks
    };

    const data = {
        title: document.getElementById('noteTitle').value,
        content: content,
        folderId: document.getElementById('noteFolder').value || null,
        reminderAt: document.getElementById('noteReminder').value || null,
        aiData: aiData
    };
    try {
        if (editingNoteId) await apiCall(`/notes/${editingNoteId}`, 'PUT', data);
        else await apiCall('/notes', 'POST', data);
        closeNoteModal();
        loadNotes();
        showAlert('Success', editingNoteId ? 'Note Updated' : 'Note Created', 'success');
    } catch (e) { showAlert('Error', 'Failed to save', 'error'); }
}

async function editNote(id) {
    try {
        const note = await apiCall(`/notes/${id}`);
        openNoteModal(note);
    } catch (e) { showAlert('Error', 'Failed load note', 'error'); }
}

async function deleteNote(id, e) {
    if (e) e.stopPropagation();
    showAlert('Trash', 'Move note to trash?', 'warning', async () => {
        try { await apiCall(`/notes/${id}`, 'DELETE'); loadNotes(); }
        catch (e) { showAlert('Error', 'Failed', 'error'); }
    });
}

async function deleteNotePermanent(id, e) {
    if (e) e.stopPropagation();
    showAlert('Delete Forever', 'This cannot be undone!', 'error', async () => {
        try { await apiCall(`/notes/${id}/permanent`, 'DELETE'); loadNotes(); }
        catch (e) { showAlert('Error', 'Failed', 'error'); }
    });
}

async function restoreNote(id, e) {
    if (e) e.stopPropagation();
    try { await apiCall(`/notes/${id}/restore`, 'POST'); showAlert('Restored', 'Note restored', 'success'); loadNotes(); }
    catch (e) { showAlert('Error', 'Failed', 'error'); }
}

async function toggleFavorite(id, e) {
    if (e) e.stopPropagation();
    try { await apiCall(`/notes/${id}/favorite`, 'POST'); loadNotes(); }
    catch (e) { showAlert('Error', 'Failed', 'error'); }
}

function logout() {
    showAlert('Sign Out', 'Are you sure?', 'warning', () => {
        localStorage.removeItem('token');
        localStorage.removeItem('username');
        window.location.href = 'index.html';
    });
}

// Alert System
function showAlert(title, message, type = 'info', onConfirm = null) {
    alertTitle.textContent = title;
    alertMessage.textContent = message;

    // Choose icon
    alertIcon.innerHTML = type === 'success' ? '<i class="ph ph-check-circle" style="color: #4CAF50;"></i>' :
        type === 'error' ? '<i class="ph ph-x-circle" style="color: #F44336;"></i>' :
            '<i class="ph ph-info" style="color: #2196F3;"></i>';

    alertButtons.innerHTML = '';
    if (onConfirm) {
        const cancel = document.createElement('button');
        cancel.className = 'btn-secondary';
        cancel.textContent = 'Cancel';
        cancel.onclick = closeAlertModal;

        const confirm = document.createElement('button');
        confirm.className = 'btn-primary';
        confirm.textContent = 'Confirm';
        confirm.onclick = () => { closeAlertModal(); onConfirm(); };

        alertButtons.appendChild(cancel);
        alertButtons.appendChild(confirm);
    } else {
        const ok = document.createElement('button');
        ok.className = 'btn-primary';
        ok.textContent = 'Okay';
        ok.onclick = closeAlertModal;
        alertButtons.appendChild(ok);
    }
    alertModal.classList.add('active');
}

function closeAlertModal() { alertModal.classList.remove('active'); }

// API
async function apiCall(endpoint, method = 'GET', body = null) {
    const opts = { method, headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${token}` } };
    if (body) opts.body = JSON.stringify(body);
    const res = await fetch(`${API_BASE_URL}${endpoint}`, opts);
    if (res.status === 204) return null;
    const data = await res.json();
    if (res.status === 401) { logout(); return; }
    if (!res.ok) throw new Error(data.message || 'API Error');
    return data;
}

// Utils
function escapeHtml(t) { if (!t) return ''; const d = document.createElement('div'); d.textContent = t; return d.innerHTML; }
function formatDate(d) {
    const date = new Date(d);
    return date.toLocaleDateString(undefined, { month: 'short', day: 'numeric' }) + ' ' +
        date.toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' });
}
function debounce(fn, ms) { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); } }

// ============================================
// AI Features (Persistent & Inline)
// ============================================

let aiUsageStats = null;
let globalAiEnabled = false;

// Initialize
// loadAiUsage(); // Moved to loadAiSettings to ensure sequence

// Load AI usage stats
async function loadAiUsage() {
    try {
        aiUsageStats = await apiCall('/ai/usage/me');
        updateUsageMeter();
    } catch (e) { console.error('Failed to load AI usage:', e); }
}

// Toggle AI Panel Visibility (Persistent)
async function toggleAiPanel(noteId, event) {
    if (event) event.stopPropagation();

    const note = notes.find(n => n.id === noteId);
    if (!note) return;

    // Optimistic UI update
    const newState = !note.aiPanelOpen;
    note.aiPanelOpen = newState;
    renderNotes(); // Re-render to show/hide panel

    try {
        // Persist state
        await apiCall(`/notes/${noteId}`, 'PUT', { aiPanelOpen: newState });
    } catch (e) {
        console.error('Failed to persist AI toggle:', e);
        // Revert on error
        note.aiPanelOpen = !newState;
        renderNotes();
        showAlert('Error', 'Failed to save preference', 'error');
    }
}

// Execute AI feature
async function executeAiFeature(noteId, feature, targetLang = null) {
    const note = notes.find(n => n.id === noteId);
    if (!note) return;

    // Show loading
    setAiLoading(noteId, feature, true);

    try {
        const body = { feature };
        if (targetLang) body.targetLang = targetLang;

        const response = await apiCall(`/ai/notes/${noteId}/run`, 'POST', body);

        if (response.ok) {
            // Update local note data with result
            if (!note.aiData) note.aiData = {};
            note.aiData.stale = false; // Reset stale flag

            // Map result to AiData structure based on feature
            const result = response.result;
            switch (feature) {
                case 'summarize': note.aiData.summary = result.summary; break;
                case 'bullets': note.aiData.bullets = result.bullets; break;
                case 'eli5': note.aiData.eli5 = result.explanation; break;
                case 'grammar': note.aiData.grammarFix = { corrected: result.corrected, changes: result.changes }; break;
                case 'title': note.aiData.autoTitles = result.titles; break;
                case 'translate':
                    if (!note.aiData.translations) note.aiData.translations = {};
                    note.aiData.translations[result.target] = result.translated;
                    break;
            }

            loadAiUsage();
            renderNotes(); // Show result
        } else {
            showAlert('AI Error', response.error || 'Failed to generate', 'error');
        }
    } catch (e) {
        showAlert('Error', e.message, 'error');
    } finally {
        setAiLoading(noteId, feature, false);
    }
}

function setAiLoading(noteId, feature, loading) {
    const btn = document.querySelector(`button[data-ai-action="${noteId}-${feature}"]`);
    if (btn) {
        if (loading) {
            btn.dataset.originalText = btn.innerHTML;
            btn.innerHTML = '<i class="ph ph-spinner" style="animation: spin 1s linear infinite;"></i> Processing...';
            btn.disabled = true;
        } else {
            btn.innerHTML = btn.dataset.originalText || btn.innerHTML;
            btn.disabled = false;
        }
    }
}

// Trigger AI Action from Modal
async function triggerAiAction(feature) {
    const noteId = document.getElementById('noteId').value;
    const content = document.getElementById('noteContent').value;
    const resultsArea = document.getElementById('aiResultsArea');

    if (!content) {
        showToast('Please verify content first', 'info');
        return;
    }

    // Show loading state in results area
    resultsArea.innerHTML = `
        <div style="display: flex; align-items: center; gap: 0.5rem; justify-content: center; padding: 1rem; color: var(--text-muted);">
            <i class="ph ph-spinner ph-spin"></i> working magic...
        </div>
    `;
    resultsArea.classList.add('show');

    try {
        let targetId = noteId;
        if (!targetId) {
            resultsArea.innerHTML = '<div style="color: var(--primary); padding: 1rem;">Please save the note first to use Magic Tools.</div>';
            resultsArea.classList.add('show');
            return;
        }

        // Language Selection for Translation
        if (feature === 'translate') {
            renderLanguageSelector(targetId);
            resultsArea.classList.add('show');
            return;
        }

        // Execute directly for other features
        await executeAiFeatureCall(targetId, feature, 'es');
    } catch (e) {
        console.error(e);
    }
}

// Render Language Selection Grid
function renderLanguageSelector(noteId) {
    const resultsArea = document.getElementById('aiResultsArea');
    const languages = [
        { code: 'ja', name: 'Japanese', native: '日本語' },
        { code: 'zh', name: 'Chinese', native: '中文' },
        { code: 'ru', name: 'Russian', native: 'Русский' },
        { code: 'ko', name: 'Korean', native: '한국어' },
        { code: 'es', name: 'Spanish', native: 'Español' },
        { code: 'fr', name: 'French', native: 'Français' },
        { code: 'de', name: 'German', native: 'Deutsch' },
        { code: 'it', name: 'Italian', native: 'Italiano' }
    ];

    resultsArea.innerHTML = `
        <div style="padding: 1rem;">
            <div style="margin-bottom: 1rem; font-weight: 600; color: var(--text-primary);">Select Language</div>
            <div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(120px, 1fr)); gap: 0.8rem;">
                ${languages.map(lang => `
                    <button onclick="executeAiFeatureCall('${noteId}', 'translate', '${lang.code}')" 
                        class="btn-secondary" style="display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 0.8rem; height: 80px; gap: 0.3rem;">
                        <span style="font-size: 1.2rem;">${getLangFlag(lang.code)}</span>
                        <span style="font-size: 0.85rem;">${lang.name}</span>
                    </button>
                `).join('')}
            </div>
            <div style="margin-top: 1.5rem; text-align: center; font-size: 0.75rem; color: var(--text-muted); padding: 0.5rem; border-top: 1px dashed var(--glass-border);">
                ✨ New language features will be added soon!
            </div>
             <div style="text-align: right; margin-top: 1rem;">
                <button onclick="cancelAiPreview()" class="btn-small btn-cancel" style="display: inline-flex;">Cancel</button>
            </div>
        </div>
    `;
}

function getLangFlag(code) {
    const flags = { ja: '🇯🇵', zh: '🇨🇳', ru: '🇷🇺', ko: '🇰🇷', es: '🇪🇸', fr: '🇫🇷', de: '🇩🇪', it: '🇮🇹' };
    return flags[code] || '🌐';
}

// Execute the actual API call
async function executeAiFeatureCall(targetId, feature, targetLang) {
    const resultsArea = document.getElementById('aiResultsArea');

    // Show loading
    resultsArea.innerHTML = `
        <div style="display: flex; flex-direction: column; align-items: center; gap: 1rem; justify-content: center; padding: 2rem; color: var(--text-muted);">
            <i class="ph ph-spinner ph-spin" style="font-size: 2rem; color: var(--primary);"></i>
            <span>Working magic...</span>
        </div>
    `;

    try {
        const response = await apiCall(`/ai/notes/${targetId}/run`, 'POST', {
            feature: feature,
            targetLang: targetLang
        });

        if (response.ok && response.result) {
            // Robust parsing logic
            let data = parseZenResponse(response.result);

            // Render Result in Preview Card
            let html = '';
            let rawText = '';

            if (data.summary) {
                html = `<div class="zen-result zen-summary">
                    <div class="zen-label">Summary</div>
                    <div class="zen-text">${data.summary}</div>
                </div>`;
                rawText = data.summary;
            }
            else if (data.bullets) {
                const list = Array.isArray(data.bullets) ? data.bullets : [data.bullets];
                html = `<div class="zen-result zen-list">
                    <div class="zen-label">Key Points</div>
                    <ul class="zen-ul">${list.map(b => `<li>${b}</li>`).join('')}</ul>
                </div>`;
                rawText = list.join('\n- ');
            }
            else if (data.explanation || data.eli5) {
                const text = data.explanation || data.eli5;
                html = `<div class="zen-result zen-explain">
                    <div class="zen-label">Explanation</div>
                    <div class="zen-text">${text}</div>
                </div>`;
                rawText = text;
            }
            else if (data.corrected) {
                html = `<div class="zen-result zen-grammar">
                    <div class="zen-label">Refined Text</div>
                    <div class="zen-text">${data.corrected}</div>
                </div>`;
                rawText = data.corrected;
            }
            else if (data.translated) {
                html = `<div class="zen-result zen-translate">
                    <div class="zen-label">Translation <span class="zen-tag">${data.target || targetLang}</span></div>
                    <div class="zen-text">${data.translated}</div>
                </div>`;
                rawText = data.translated;
            }

            // Fallback
            if (!html) {
                const fallbackText = typeof data === 'string' ? data : JSON.stringify(data, null, 2);
                html = `<div class="zen-result zen-raw">${fallbackText}</div>`;
                rawText = fallbackText;
            }

            // Preview UI with Action Buttons
            resultsArea.innerHTML = `
                <div class="ai-preview-card">
                    <div class="ai-preview-content">
                        ${html}
                    </div>
                    <div class="ai-preview-actions">
                        <button onclick="cancelAiPreview()" class="btn-small btn-cancel">Cancel</button>
                        <button onclick="confirmAppend('${feature}')" class="btn-small btn-append">Append to Note</button>
                    </div>
                </div>
            `;
            resultsArea.dataset.rawHtml = rawText;
        }
    } catch (e) {
        console.error('AI Service Error:', e);
        resultsArea.innerHTML = `<div style="color: #ff6b6b; padding: 1rem;">Process interrupted. Please try again.</div>`;
    }
}

// Helper: Recursively unwrap and parse AI response
function parseZenResponse(input) {
    if (!input) return {};
    if (typeof input === 'object' && input.text && Object.keys(input).length === 1) return parseZenResponse(input.text);
    if (typeof input === 'string') {
        const clean = input.replace(/```json\n?|```/g, '').trim();
        try { return parseZenResponse(JSON.parse(clean)); } catch (e) { return input; }
    }
    return input;
}

function cancelAiPreview() {
    const resultsArea = document.getElementById('aiResultsArea');
    resultsArea.innerHTML = '';
    resultsArea.classList.remove('show');
}

function confirmAppend(feature) {
    const resultsArea = document.getElementById('aiResultsArea');
    const contentHtml = resultsArea.dataset.rawHtml;
    const appendContainer = document.getElementById('aiAppendedContent');
    if (!contentHtml) return;

    const block = document.createElement('div');
    block.className = 'ai-block';
    block.innerHTML = `
        <div class="ai-block-title">
            <i class="ph ph-sparkle"></i> ${feature.toUpperCase()} Result
            <button type="button" onclick="this.parentElement.parentElement.remove()" style="float: right; background: none; border: none; cursor: pointer; color: var(--text-muted);"><i class="ph ph-trash"></i></button>
        </div>
        <div class="ai-block-content" style="white-space: pre-wrap; line-height: 1.6;">${contentHtml}</div>
    `;

    // Add to container
    appendContainer.insertBefore(block, appendContainer.querySelector('.ai-appended-header') ? appendContainer.querySelector('.ai-appended-header').nextSibling : appendContainer.firstChild);
    appendContainer.style.display = 'block';
    appendContainer.classList.add('visible');

    // Clear preview
    cancelAiPreview();

    // Scroll to bottom
    const modal = document.querySelector('.modal');
    if (modal) {
        setTimeout(() => { appendContainer.scrollIntoView({ behavior: 'smooth', block: 'end' }); }, 100);
    }
}

// Restore toggle AI Opt-In (Global)
async function toggleAiOptIn(optIn) {
    try {
        const response = await apiCall('/ai/settings/opt-in', 'POST', { aiOptIn: optIn });

        // Update local state immediately
        globalAiEnabled = optIn;
        loadAiUsage();

        // Re-render notes to show/hide AI panels logic based on new global setting
        renderNotes();

        showAlert('Success', optIn ? 'AI features enabled' : 'AI features disabled', 'success');
    } catch (e) {
        console.error('Failed to update AI settings:', e);
        const toggle = document.getElementById('aiOptInToggle');
        if (toggle) toggle.checked = !optIn;
        showAlert('Error', 'Failed to update settings', 'error');
    }
}

// Load AI Settings on Startup
async function loadAiSettings() {
    try {
        const settings = await apiCall('/ai/settings');
        const toggle = document.getElementById('aiOptInToggle');
        if (toggle) {
            toggle.checked = settings.aiOptIn;
        }

        // Set global state
        globalAiEnabled = settings.aiOptIn;

        // Re-render notes to reflect global state
        renderNotes();

        // Load usage if opted in (or always, if we want to show it)
        loadAiUsage();
    } catch (e) {
        console.error('Failed to load AI settings:', e);
    }
}

// Restore Usage Meter Logic
function updateUsageMeter() {
    const meter = document.getElementById('aiUsageMeter');
    if (!meter || !aiUsageStats) return;

    const callsPercent = (aiUsageStats.callsUsed / aiUsageStats.callsQuota) * 100;
    const tokensPercent = (aiUsageStats.tokensUsed / aiUsageStats.tokensQuota) * 100;
    const maxPercent = Math.max(callsPercent, tokensPercent);

    meter.innerHTML = `
        <div style="font-size: 0.75rem; color: var(--text-muted); margin-bottom: 0.25rem;">
            AI Usage Today
        </div>
        <div style="background: rgba(125,125,125,0.2); height: 4px; border-radius: 2px; overflow: hidden; margin-bottom: 0.25rem;">
            <div style="width: ${maxPercent}%; height: 100%; background: ${maxPercent > 80 ? '#F44336' : 'var(--primary)'}; transition: width 0.3s;"></div>
        </div>
        <div style="font-size: 0.7rem; color: var(--text-muted);">
            ${aiUsageStats.callsUsed}/${aiUsageStats.callsQuota} calls • ${aiUsageStats.tokensUsed}/${aiUsageStats.tokensQuota} tokens
        </div>
    `;
}

async function applyTitle(noteId, title, e) {
    if (e) e.stopPropagation();
    try {
        const note = notes.find(n => n.id === noteId);
        if (!note) return;
        await apiCall(`/ notes / ${noteId} `, 'PUT', { title });
        loadNotes();
        showAlert('Success', 'Title updated', 'success');
    } catch (e) { showAlert('Error', 'Failed to update title', 'error'); }
}

// Add CSS animation for spinner
const style = document.createElement('style');
style.textContent = `
    @keyframes spin {
        from { transform: rotate(0deg); }
        to { transform: rotate(360deg); }
    }
    `;
document.head.appendChild(style);
