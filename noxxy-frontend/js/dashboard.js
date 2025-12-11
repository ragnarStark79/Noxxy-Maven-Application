// Dashboard JavaScript - Liquid Glass Edition
const API_BASE_URL = 'http://localhost:8080/api';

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
        document.getElementById('noteTitle').value = note.title;
        document.getElementById('noteContent').value = note.content || '';
        document.getElementById('noteFolder').value = note.folderId || '';
        document.getElementById('noteReminder').value = note.reminderAt ? note.reminderAt.slice(0, 16) : '';
    } else {
        document.getElementById('noteForm').reset();
    }
    noteModal.classList.add('active');
}

function closeNoteModal() { noteModal.classList.remove('active'); }

async function saveNote(e) {
    e.preventDefault();
    const data = {
        title: document.getElementById('noteTitle').value,
        content: document.getElementById('noteContent').value,
        folderId: document.getElementById('noteFolder').value || null,
        reminderAt: document.getElementById('noteReminder').value || null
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
