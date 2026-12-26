import axios from "axios";
import { API_BASE_URL } from "../config";

const API_URL = `${API_BASE_URL}/notes`;
const CACHE_KEY = "cartmind_notes_cache";
const PENDING_CREATES_KEY = "cartmind_pending_creates";
const PENDING_DELETES_KEY = "cartmind_pending_deletes";

const read = (key) => {
  try {
    return JSON.parse(localStorage.getItem(key) || "[]");
  } catch {
    return [];
  }
};
const write = (key, value) => localStorage.setItem(key, JSON.stringify(value));
const authHeaders = (token) => ({
  headers: { Authorization: `Bearer ${token}` },
});

// Server notes + queued offline notes, minus notes queued for deletion
const merge = (serverNotes) => {
  const deleted = new Set(read(PENDING_DELETES_KEY));
  const pending = read(PENDING_CREATES_KEY).map((n) => ({
    ...n,
    isOffline: true,
  }));
  return [...pending, ...serverNotes.filter((n) => !deleted.has(n.id))];
};

export const clearOfflineData = () => {
  [CACHE_KEY, PENDING_CREATES_KEY, PENDING_DELETES_KEY].forEach((k) =>
    localStorage.removeItem(k),
  );
};

export const noteService = {
  syncPending: async (token) => {
    if (!navigator.onLine) return;

    const remainingCreates = [];
    for (const note of read(PENDING_CREATES_KEY)) {
      try {
        await axios.post(
          API_URL,
          { title: note.title, rawContent: note.rawContent },
          authHeaders(token),
        );
      } catch (error) {
        console.error(
          "Frontend log: could not sync offline note; keeping it queued.",
          error,
        );
        remainingCreates.push(note);
      }
    }
    write(PENDING_CREATES_KEY, remainingCreates);

    const remainingDeletes = [];
    for (const id of read(PENDING_DELETES_KEY)) {
      try {
        await axios.delete(`${API_URL}/${id}`, authHeaders(token));
      } catch (error) {
        // 400/404 means the note is already gone on the server, so the delete is effectively done
        if (![400, 404].includes(error.response?.status))
          remainingDeletes.push(id);
      }
    }
    write(PENDING_DELETES_KEY, remainingDeletes);
  },

  getNotes: async (token) => {
    if (!navigator.onLine) return merge(read(CACHE_KEY));
    try {
      await noteService.syncPending(token);
      const response = await axios.get(API_URL, authHeaders(token));
      write(CACHE_KEY, response.data);
      return merge(response.data);
    } catch (error) {
      console.error(
        "Frontend log: API failure fetching notes. Using local cache.",
        error,
      );
      return merge(read(CACHE_KEY));
    }
  },

  createNote: async (noteData, token) => {
    if (!navigator.onLine) {
      const tempNote = {
        id: `offline-${Date.now()}`,
        title: noteData.title,
        rawContent: noteData.rawContent,
        createdAt: new Date().toISOString(),
      };
      write(PENDING_CREATES_KEY, [...read(PENDING_CREATES_KEY), tempNote]);
      return { ...tempNote, isOffline: true };
    }
    return (await axios.post(API_URL, noteData, authHeaders(token))).data;
  },

  searchNotes: async (query, token) => {
    const q = query.toLowerCase();
    if (!navigator.onLine) {
      return merge(read(CACHE_KEY)).filter(
        (n) =>
          n.title.toLowerCase().includes(q) ||
          n.rawContent.toLowerCase().includes(q),
      );
    }
    const response = await axios.get(
      `${API_URL}/search?q=${encodeURIComponent(query)}`,
      authHeaders(token),
    );
    return response.data;
  },

  deleteNote: async (id, token) => {
    if (typeof id === "string" && id.startsWith("offline-")) {
      write(
        PENDING_CREATES_KEY,
        read(PENDING_CREATES_KEY).filter((n) => n.id !== id),
      );
      return;
    }
    if (!navigator.onLine) {
      write(PENDING_DELETES_KEY, [...read(PENDING_DELETES_KEY), id]);
      return;
    }
    await axios.delete(`${API_URL}/${id}`, authHeaders(token));
  },

  convertNoteToCart: async (noteId, token) => {
    const response = await axios.post(
      `${API_URL}/${noteId}/convert`,
      {},
      authHeaders(token),
    );
    return response.data;
  },
};
