const authHeader = "Basic " + btoa("demo:demo123");
const els = {
  fileInput: document.querySelector("#fileInput"),
  dropzone: document.querySelector(".dropzone"),
  uploadState: document.querySelector("#uploadState"),
  documents: document.querySelector("#documents"),
  docCount: document.querySelector("#docCount"),
  chunkCount: document.querySelector("#chunkCount"),
  readyCount: document.querySelector("#readyCount"),
  refreshButton: document.querySelector("#refreshButton"),
  searchInput: document.querySelector("#searchInput"),
  searchButton: document.querySelector("#searchButton"),
  askForm: document.querySelector("#askForm"),
  askButton: document.querySelector("#askButton"),
  questionInput: document.querySelector("#questionInput"),
  chat: document.querySelector("#chat"),
  results: document.querySelector("#results"),
  resultCount: document.querySelector("#resultCount"),
  apiStatus: document.querySelector("#apiStatus")
};

let activeThinkingTimer = null;

async function api(path, options = {}) {
  const headers = new Headers(options.headers || {});
  headers.set("Authorization", authHeader);
  const response = await fetch(path, { ...options, headers });
  if (!response.ok) {
    throw new Error(await response.text() || response.statusText);
  }
  if (response.status === 204) {
    return null;
  }
  return response.json();
}

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, char => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    "\"": "&quot;",
    "'": "&#039;"
  }[char]));
}

function formatBytes(bytes) {
  if (!bytes) return "0 B";
  const units = ["B", "KB", "MB", "GB"];
  const index = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1);
  return `${(bytes / Math.pow(1024, index)).toFixed(index ? 1 : 0)} ${units[index]}`;
}

function setBusy(button, busy, busyLabel) {
  if (!button) return;
  if (busy) {
    button.dataset.label = button.textContent;
    button.textContent = busyLabel;
    button.disabled = true;
    return;
  }
  button.disabled = false;
  button.textContent = button.dataset.label || button.textContent;
}

function setApiStatus(text, state) {
  els.apiStatus.textContent = text;
  els.apiStatus.classList.remove("online", "offline");
  if (state) {
    els.apiStatus.classList.add(state);
  }
}

function renderDocuments(docs) {
  els.docCount.textContent = docs.length;
  els.chunkCount.textContent = docs.reduce((total, doc) => total + doc.chunks, 0);
  els.readyCount.textContent = docs.filter(doc => doc.status === "READY").length;
  if (!docs.length) {
    els.documents.innerHTML = `<div class="empty">Upload a document to start building the knowledge base.</div>`;
    return;
  }
  els.documents.innerHTML = docs.map((doc, index) => `
    <article class="doc" style="animation-delay:${Math.min(index * 45, 260)}ms">
      <div class="doc-head">
        <strong>${escapeHtml(doc.filename)}</strong>
        <span class="badge ${doc.status === "FAILED" ? "failed" : ""}">${doc.status}</span>
      </div>
      <p class="meta">${formatBytes(doc.sizeBytes)} &middot; ${doc.chunks} chunks</p>
      <p>${escapeHtml(doc.errorMessage || doc.summary || "Indexed and ready.")}</p>
    </article>
  `).join("");
}

function renderResults(results) {
  els.resultCount.textContent = `${results.length} result${results.length === 1 ? "" : "s"}`;
  if (!results.length) {
    els.results.innerHTML = `<div class="empty">Relevant citations will appear here.</div>`;
    return;
  }
  els.results.innerHTML = results.map((hit, index) => `
    <article class="result" style="animation-delay:${Math.min(index * 45, 260)}ms">
      <div class="panel-title">
        <strong>${escapeHtml(hit.filename)} &middot; chunk ${hit.chunkIndex + 1}</strong>
        <span class="score">${Math.round(hit.score * 100)}%</span>
      </div>
      <p>${escapeHtml(hit.text)}</p>
    </article>
  `).join("");
}

function appendMessage(role, text) {
  const message = document.createElement("div");
  message.className = `message ${role}`;
  message.textContent = text;
  els.chat.appendChild(message);
  scrollChat();
  return message;
}

function appendThinkingMessage(label) {
  clearThinkingTimer();
  const startedAt = Date.now();
  const message = document.createElement("div");
  message.className = "message assistant thinking";
  message.innerHTML = `
    <div class="thinking-row">
      <span>${escapeHtml(label)}</span>
      <span class="dots" aria-hidden="true"><span></span><span></span><span></span></span>
    </div>
    <span class="elapsed">Ollama is working locally: 0s</span>
  `;
  els.chat.appendChild(message);
  scrollChat();
  const elapsed = message.querySelector(".elapsed");
  activeThinkingTimer = window.setInterval(() => {
    elapsed.textContent = `Ollama is working locally: ${Math.round((Date.now() - startedAt) / 1000)}s`;
  }, 1000);
  return message;
}

function clearThinkingTimer() {
  if (activeThinkingTimer) {
    window.clearInterval(activeThinkingTimer);
    activeThinkingTimer = null;
  }
}

function replaceMessage(message, role, text) {
  clearThinkingTimer();
  message.className = `message ${role}`;
  message.textContent = text;
  scrollChat();
}

function scrollChat() {
  els.chat.scrollTop = els.chat.scrollHeight;
}

async function loadDocuments() {
  setBusy(els.refreshButton, true, "Syncing");
  try {
    const docs = await api("/api/documents");
    renderDocuments(docs);
  } finally {
    setBusy(els.refreshButton, false);
  }
}

async function uploadDocument(file) {
  els.uploadState.textContent = `Indexing ${file.name}`;
  const form = new FormData();
  form.append("file", file);
  const progress = appendThinkingMessage(`Indexing ${file.name}`);
  try {
    await api("/api/documents", { method: "POST", body: form });
    await loadDocuments();
    replaceMessage(progress, "assistant", `${file.name} is ready for search and RAG questions.`);
  } catch (error) {
    replaceMessage(progress, "assistant", error.message);
  } finally {
    els.uploadState.textContent = "Drop files here";
  }
}

async function runSearch() {
  const query = els.searchInput.value.trim();
  if (!query) return;
  setBusy(els.searchButton, true, "Finding");
  try {
    const results = await api(`/api/search?q=${encodeURIComponent(query)}&limit=8`);
    renderResults(results);
  } finally {
    setBusy(els.searchButton, false);
  }
}

async function ask(question) {
  appendMessage("user", question);
  els.questionInput.value = "";
  setBusy(els.askButton, true, "Thinking");
  const thinking = appendThinkingMessage("Reading the most relevant passages");
  try {
    const response = await api("/api/chat", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ question })
    });
    replaceMessage(thinking, "assistant", response.answer);
    renderResults(response.citations || []);
  } catch (error) {
    replaceMessage(thinking, "assistant", error.message);
  } finally {
    setBusy(els.askButton, false);
  }
}

function handleFiles(fileList) {
  const [file] = Array.from(fileList || []);
  if (!file) return;
  uploadDocument(file).catch(error => appendMessage("assistant", error.message));
}

els.fileInput.addEventListener("change", event => {
  handleFiles(event.target.files);
  event.target.value = "";
});

["dragenter", "dragover"].forEach(eventName => {
  els.dropzone.addEventListener(eventName, event => {
    event.preventDefault();
    els.dropzone.classList.add("dragging");
    els.uploadState.textContent = "Release to upload";
  });
});

["dragleave", "drop"].forEach(eventName => {
  els.dropzone.addEventListener(eventName, event => {
    event.preventDefault();
    els.dropzone.classList.remove("dragging");
    els.uploadState.textContent = "Drop files here";
  });
});

els.dropzone.addEventListener("drop", event => handleFiles(event.dataTransfer.files));
els.refreshButton.addEventListener("click", () => loadDocuments().catch(error => appendMessage("assistant", error.message)));
els.searchButton.addEventListener("click", () => runSearch().catch(error => appendMessage("assistant", error.message)));
els.searchInput.addEventListener("keydown", event => {
  if (event.key === "Enter") {
    runSearch().catch(error => appendMessage("assistant", error.message));
  }
});
els.askForm.addEventListener("submit", event => {
  event.preventDefault();
  const question = els.questionInput.value.trim();
  if (question && !els.askButton.disabled) {
    ask(question).catch(error => appendMessage("assistant", error.message));
  }
});

api("/api/health")
  .then(data => {
    setApiStatus(data.status === "ok" ? "API online" : "API unavailable", data.status === "ok" ? "online" : "offline");
  })
  .catch(() => {
    setApiStatus("API unavailable", "offline");
  });

renderResults([]);
appendMessage("assistant", "Upload PDFs, Word files, or text files, then ask questions with citations.");
loadDocuments().catch(error => appendMessage("assistant", error.message));
