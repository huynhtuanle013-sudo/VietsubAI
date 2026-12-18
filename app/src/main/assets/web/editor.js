const API_BASE = "/api/v2";
const params = new URLSearchParams(window.location.search);
const videoName = params.get("video") || "";
const jobId = params.get("job") || "default";

const videoPlayer = document.getElementById("videoPlayer");
const subOverlay = document.getElementById("subOverlay");
const editorVideoName = document.getElementById("editorVideoName");
const timelineList = document.getElementById("timelineList");
const btnAddLine = document.getElementById("btnAddLine");
const btnExport = document.getElementById("btnExport");
const btnTranslateAll = document.getElementById("btnTranslateAll");
const chkDucking = document.getElementById("chkDucking");
const ttsVoice = document.getElementById("ttsVoice");
const subFont = document.getElementById("subFont");
const subSize = document.getElementById("subSize");
const subColor = document.getElementById("subColor");

let lines = [
  { id: 1, startMs: 0, endMs: 2500, originalText: "Original dialogue", translatedText: "Lời thoại tiếng Việt mẫu" }
];

if (videoName) {
  editorVideoName.textContent = videoName;
  videoPlayer.src = `${API_BASE}/media/files/${encodeURIComponent(videoName)}`;
}

// Live Subtitle Overlay synced with video playback
videoPlayer.addEventListener("timeupdate", () => {
  const nowMs = videoPlayer.currentTime * 1000;
  const active = lines.find(l => nowMs >= l.startMs && nowMs <= l.endMs);
  subOverlay.textContent = active ? (active.translatedText || active.originalText) : "";
});

function applySubStyle() {
  subOverlay.style.fontFamily = subFont.value;
  subOverlay.style.fontSize = subSize.value;
  subOverlay.style.color = subColor.value;
}
subFont.addEventListener("change", applySubStyle);
subSize.addEventListener("change", applySubStyle);
subColor.addEventListener("input", applySubStyle);

function renderLines() {
  timelineList.innerHTML = lines.map((line, idx) => `
    <div class="video-item" style="flex-direction:column;align-items:stretch;gap:8px">
      <div style="display:flex;justify-content:space-between;align-items:center;font-size:0.8rem;color:var(--muted)">
        <div class="time-inputs">
          <button class="btn" style="padding:3px 8px;font-size:0.72rem;background:var(--border)" onclick="seekTo(${line.startMs})">#${idx + 1}</button>
          <input type="number" step="0.1" value="${(line.startMs / 1000).toFixed(1)}" onchange="updateTime(${idx}, 'startMs', this.value)" />
          <span>-</span>
          <input type="number" step="0.1" value="${(line.endMs / 1000).toFixed(1)}" onchange="updateTime(${idx}, 'endMs', this.value)" />
          <span>s</span>
        </div>
        <button class="btn primary" style="flex:0;padding:4px 10px;font-size:0.75rem" onclick="previewTts(${idx})">Nghe TTS</button>
      </div>
      <input type="text" value="${(line.translatedText || "").replace(/"/g, '&quot;')}"
        onchange="updateLineText(${idx}, this.value)"
        style="width:100%;background:var(--card);border:1px solid var(--border);color:var(--text);padding:8px;border-radius:8px" />
    </div>
  `).join("");
}

window.seekTo = function(ms) {
  videoPlayer.currentTime = ms / 1000;
  videoPlayer.play();
};

window.updateTime = async function(idx, field, secVal) {
  lines[idx][field] = Math.max(0, Math.round(parseFloat(secVal || 0) * 1000));
  await saveLines();
};

window.updateLineText = async function(idx, val) {
  lines[idx].translatedText = val;
  await saveLines();
};

async function saveLines() {
  await fetch(`${API_BASE}/jobs/${jobId}/lines`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ lines })
  });
}

window.previewTts = async function(idx) {
  const res = await fetch(`${API_BASE}/ai/tts`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ text: lines[idx].translatedText, voice: ttsVoice.value })
  });
  const data = await res.json();
  alert(`Đã tạo TTS (${data.voice}): ${data.audioUrl}`);
};

btnTranslateAll.addEventListener("click", async () => {
  btnTranslateAll.textContent = "Đang dịch...";
  try {
    const res = await fetch(`${API_BASE}/ai/translate`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        lines,
        sourceLanguage: document.getElementById("srcLang").value,
        targetLanguage: document.getElementById("dstLang").value,
        genre: document.getElementById("transStyle").value
      })
    });
    const data = await res.json();
    if (data.error) alert(data.error);
    else alert("Đã gửi yêu cầu dịch AI thành công!");
  } finally {
    btnTranslateAll.textContent = "Dịch AI";
  }
});

document.getElementById("btnExportSrt").addEventListener("click", () => {
  window.open(`${API_BASE}/jobs/${jobId}/srt`, "_blank");
});

btnAddLine.addEventListener("click", () => {
  const lastEnd = lines.length ? lines[lines.length - 1].endMs : 0;
  lines.push({ id: lines.length + 1, startMs: lastEnd, endMs: lastEnd + 2500, originalText: "", translatedText: "" });
  async function loadJobLines() {
  if (!jobId || jobId === "default") return;
  try {
    const res = await fetch(`${API_BASE}/jobs/${jobId}`);
    const job = await res.json();
    if (job.lines && job.lines.length) {
      lines = job.lines;
      renderLines();
    } else if (job.status === "running") {
      setTimeout(loadJobLines, 1500);
    }
  } catch (e) { console.error(e); }
}

renderLines();
loadJobLines();
});

btnExport.addEventListener("click", async () => {
  const res = await fetch(`${API_BASE}/jobs/${jobId}/export`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      videoName,
      enableDucking: chkDucking.checked,
      burnSubtitles: true
    })
  });
  const data = await res.json();
  alert(`Đang xuất video với Auto Ducking (${chkDucking.checked ? "BẬT" : "TẮT"}):\n${data.outputUrl}`);
});

async function loadJobLines() {
  if (!jobId || jobId === "default") return;
  try {
    const res = await fetch(`${API_BASE}/jobs/${jobId}`);
    const job = await res.json();
    if (job.lines && job.lines.length) {
      lines = job.lines;
      renderLines();
    } else if (job.status === "running") {
      setTimeout(loadJobLines, 1500);
    }
  } catch (e) { console.error(e); }
}

renderLines();
loadJobLines();
