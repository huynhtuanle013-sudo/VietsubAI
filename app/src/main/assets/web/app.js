const API_BASE = "/api/v2";

const elUrl = document.getElementById("downloadUrl");
const elThreads = document.getElementById("downloadThreads");
const btnDownload = document.getElementById("btnDownload");
const btnCancel = document.getElementById("btnCancelDownload");
const wrapProgress = document.getElementById("downloadProgressWrap");
const dlStatusText = document.getElementById("dlStatusText");
const dlSpeedText = document.getElementById("dlSpeedText");
const dlProgressBar = document.getElementById("dlProgressBar");
const videoList = document.getElementById("videoList");
const systemBadge = document.getElementById("systemBadge");

let pollTimer = null;

async function fetchSystemInfo() {
  try {
    const res = await fetch(`${API_BASE}/system/info`);
    const data = await res.json();
    systemBadge.textContent = `${data.appName} • ${data.apiVersion}`;
  } catch (e) {
    console.error(e);
  }
}

async function loadVideos() {
  try {
    const res = await fetch(`${API_BASE}/media/videos`);
    const items = await res.json();
    if (!items.length) {
      videoList.innerHTML = `<p class="muted">Chưa có video nào. Hãy tải video ở trên.</p>`;
      return;
    }
    videoList.innerHTML = items.map(v => `
      <div class="video-item">
        <div class="video-info">
          <div class="video-name">${v.name}</div>
          <div class="video-size">${(v.sizeBytes / (1024 * 1024)).toFixed(2)} MB</div>
        </div>
        <button class="btn primary" style="flex:0" onclick="startJob('${v.name}')">Vietsub AI</button>
      </div>
    `).join("");
  } catch (e) {
    console.error(e);
  }
}

async function startDownload() {
  const url = elUrl.value.trim();
  if (!url) return;
  const threads = parseInt(elThreads.value, 10) || 6;

  wrapProgress.classList.remove("hidden");
  btnCancel.classList.remove("hidden");
  dlStatusText.textContent = "Đang khởi tạo...";
  dlProgressBar.style.width = "0%";

  await fetch(`${API_BASE}/media/download`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ url, threads })
  });

  if (pollTimer) clearInterval(pollTimer);
  pollTimer = setInterval(pollDownloadStatus, 400);
}

async function pollDownloadStatus() {
  try {
    const res = await fetch(`${API_BASE}/media/download/status`);
    const st = await res.json();
    dlStatusText.textContent = `[${st.platform}] ${st.status} (${st.progress}%)`;
    dlSpeedText.textContent = `${st.speedMbps} MB/s`;
    dlProgressBar.style.width = `${st.progress}%`;

    if (st.status === "completed" || st.status === "error" || st.status === "cancelled") {
      clearInterval(pollTimer);
      pollTimer = null;
      btnCancel.classList.add("hidden");
      if (st.status === "completed") {
        elUrl.value = "";
        const fileName = st.title || (st.fileUrl ? st.fileUrl.split("/").pop() : "");
        if (fileName) {
          window.location.href = `/editor?video=${encodeURIComponent(fileName)}`;
          return;
        }
        loadVideos();
      } else if (st.error) {
        dlStatusText.textContent = `Lỗi: ${st.error}`;
      }
    }
  } catch (e) {
    console.error(e);
  }
}

async function cancelDownload() {
  await fetch(`${API_BASE}/media/download/cancel`, { method: "POST" });
}

async function startJob(videoName) {
  const res = await fetch(`${API_BASE}/jobs/start`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ videoName, mode: "whisper_and_ocr", targetLanguage: "vi" })
  });
  const job = await res.json();
  window.location.href = `/editor?video=${encodeURIComponent(videoName)}&job=${encodeURIComponent(job.jobId)}`;
}

btnDownload.addEventListener("click", startDownload);
btnCancel.addEventListener("click", cancelDownload);

document.getElementById("localVideoInput").addEventListener("change", async (e) => {
  const file = e.target.files[0];
  if (!file) return;
  const form = new FormData();
  form.append("file", file);
  const res = await fetch(`${API_BASE}/media/upload`, { method: "POST", body: form });
  const data = await res.json();
  if (data.ok && data.fileName) {
    window.location.href = `/editor?video=${encodeURIComponent(data.fileName)}`;
  }
});

// Bottom Navigation Tab Switching
document.querySelectorAll(".nav-item").forEach(btn => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".nav-item").forEach(b => b.classList.remove("active"));
    document.querySelectorAll(".tab-panel").forEach(p => p.classList.remove("active"));
    btn.classList.add("active");
    document.getElementById(btn.dataset.tab).classList.add("active");
    if (btn.dataset.tab === "tab-library") loadVideos();
    if (btn.dataset.tab === "tab-queue") loadJobs();
  });
});

async function loadJobs() {
  try {
    const res = await fetch(`${API_BASE}/jobs/list`);
    const list = await res.json();
    const jobList = document.getElementById("jobList");
    if (!list.length) {
      jobList.innerHTML = `<p class="muted">Chưa có tác vụ nào đang chạy.</p>`;
      return;
    }
    jobList.innerHTML = list.map(j => `
      <div class="video-item">
        <div class="video-info">
          <div class="video-name">Job #${j.jobId} (${j.status})</div>
          <div class="video-size">${j.stage || ""} • ${j.progress}%</div>
        </div>
      </div>
    `).join("");
  } catch (e) { console.error(e); }
}

document.getElementById("btnFetchModels").addEventListener("click", async () => {
  const apiKey = document.getElementById("cfgGeminiKey").value.trim();
  if (!apiKey) {
    alert("Vui lòng nhập Gemini API Key trước!");
    return;
  }
  const sel = document.getElementById("cfgGeminiModel");
  sel.innerHTML = `<option value="">Đang tải danh sách model...</option>`;
  sel.disabled = true;

  const res = await fetch(`${API_BASE}/ai/gemini-models`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ apiKey })
  });
  const data = await res.json();
  if (data.models && data.models.length) {
    sel.innerHTML = data.models.map(m => `<option value="${m}">${m}</option>`).join("");
    sel.disabled = false;
  } else {
    sel.innerHTML = `<option value="">Không tìm thấy model (kiểm tra lại API Key)</option>`;
  }
});

document.getElementById("btnSaveConfig").addEventListener("click", async () => {
  const payload = {
    geminiApiKey: document.getElementById("cfgGeminiKey").value.trim(),
    geminiModel: document.getElementById("cfgGeminiModel").value,
    ttsVoice: document.getElementById("cfgTtsVoice").value
  };
  await fetch(`${API_BASE}/config`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  alert("Đã lưu cấu hình Vietsub AI!");
});

fetchSystemInfo();
loadVideos();
