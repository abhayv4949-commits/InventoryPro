<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, com.inventorypro.model.Product" %>
<%@ page isELIgnored="true" %>
<%!
    /** FIX #2 — XSS: escape product names for safe HTML/JS injection */
    private static String escHtml(String s) {
        if (s == null) return "";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
                .replace("\"","&quot;").replace("'","&#39;");
    }
    private static String escJs(String s) {
        if (s == null) return "";
        return s.replace("\\","\\\\").replace("\"","\\\"")
                .replace("</","<\\/").replace("\r","").replace("\n","\\n");
    }
    /** Safe slug for HTML id attributes */
    private static String slug(String s) {
        if (s == null) return "";
        return s.replaceAll("[^A-Za-z0-9\\-]", "-");
    }
%>
<%
    String username = (String) session.getAttribute("username");
    String role     = (String) session.getAttribute("role");
    if (username == null) { response.sendRedirect(request.getContextPath() + "/login"); return; }

    /* FIX #5 — Role gate: uncomment & adjust if Visual Audit is manager-only
    if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
        response.sendRedirect(request.getContextPath() + "/products"); return;
    } */

    String  ctx          = request.getContextPath();
    String  visionBase   = (String) request.getAttribute("visionBase");
    boolean visionOnline = Boolean.TRUE.equals(request.getAttribute("visionOnline"));
    List<Product> products = (List<Product>) request.getAttribute("products");

    /* FIX #11 — Guard against null visionBase to avoid "null/stream" in JS */
    if (visionBase == null) visionBase = "http://localhost:5001";
%>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"/>
<title>Visual Audit — InventoryPro</title>
<link rel="stylesheet" href="<%= ctx %>/css/style.css"/>
<style>
/* ── Layout ────────────────────────────────────────────────────────────── */
.va-layout {
    display: grid;
    grid-template-columns: 1fr 400px;
    gap: 20px;
    height: calc(100vh - 160px);
}
/* ── Video panel ─────────────────────────────────────────────────────── */
.video-card {
    background: #0F172A;
    border-radius: 14px;
    overflow: hidden;
    position: relative;
    display: flex;
    flex-direction: column;
}
.video-card .stream-wrap {
    flex: 1;
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    min-height: 0;
}
.video-card img#streamImg {
    width: 100%;
    height: 100%;
    object-fit: contain;
    display: none;
}
.video-card .no-stream {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
    color: #475569;
    padding: 40px;
    text-align: center;
}
.video-card .no-stream-icon { font-size: 56px; }
.video-footer {
    background: rgba(0,0,0,0.6);
    padding: 10px 16px;
    display: flex;
    align-items: center;
    gap: 12px;
    border-top: 1px solid #1E293B;
}
.live-pill {
    background: #10B981; color: #fff;
    padding: 3px 10px; border-radius: 20px;
    font-size: 11px; font-weight: 700;
    display: none;
}
.live-pill.visible { display: inline-block; animation: blink 1.5s infinite; }
@keyframes blink { 0%,100%{opacity:1} 50%{opacity:.5} }
.fps-tag {
    font-size: 12px; font-weight: 700; color: #10B981;
    font-family: monospace;
    background: rgba(0,0,0,0.5); padding: 3px 8px; border-radius: 5px;
}
.frame-tag {
    font-size: 11px; color: #475569;
    font-family: monospace;
}
.model-tag {
    margin-left: auto;
    font-size: 11px; color: #334155;
    background: #1E293B; padding: 3px 8px; border-radius: 5px;
}
/* ── Right panel ─────────────────────────────────────────────────────── */
.right-panel {
    display: flex;
    flex-direction: column;
    gap: 14px;
    min-height: 0;
    overflow-y: auto;
}
.panel-card {
    background: white;
    border-radius: 12px;
    box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    overflow: hidden;
    flex-shrink: 0;
}
.panel-header {
    padding: 12px 16px 8px;
    font-size: 11px; font-weight: 700;
    color: #94A3B8;
    text-transform: uppercase; letter-spacing: 1px;
    border-bottom: 1px solid #F1F5F9;
}
/* Controls */
.controls-grid {
    padding: 12px 14px;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
}
.btn-va {
    padding: 9px 0;
    border-radius: 8px; border: none;
    font-size: 13px; font-weight: 600;
    cursor: pointer; transition: opacity .15s;
    text-align: center;
}
.btn-va:hover { opacity: .85; }
.btn-va:disabled { opacity: .4; cursor: not-allowed; }
.btn-start  { background: #10B981; color: #fff; }
.btn-stop   { background: #EF4444; color: #fff; }
.btn-audit  { background: #6366F1; color: #fff; grid-column: 1 / -1; }
.btn-clear  { background: #F1F5F9; color: #475569; }
/* Confidence slider */
.conf-row {
    padding: 4px 14px 12px;
    display: flex; align-items: center; gap: 10px;
}
.conf-row label { font-size: 12px; color: #94A3B8; min-width: 90px; }
.conf-row input { flex: 1; accent-color: #6366F1; }
.conf-row span { font-size: 12px; font-weight: 700; color: #6366F1; min-width: 36px; }
/* KPI mini row */
.kpi-mini {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    padding: 10px 14px;
    gap: 8px;
    border-bottom: 1px solid #F1F5F9;
}
.kpi-mini-item { text-align: center; }
.kpi-mini-label { font-size: 9px; color: #94A3B8; text-transform: uppercase;
                  letter-spacing: .8px; margin-bottom: 3px; }
.kpi-mini-val   { font-size: 20px; font-weight: 700; color: #0F172A; }
.kpi-mini-val.green  { color: #10B981; }
.kpi-mini-val.red    { color: #EF4444; }
.kpi-mini-val.indigo { color: #6366F1; }
/* Detections list */
.detections-scroll {
    max-height: 200px; overflow-y: auto;
    padding: 8px 14px 12px;
}
.det-item {
    display: flex; align-items: center; gap: 10px;
    padding: 7px 10px; border-radius: 8px;
    margin-bottom: 5px; background: #F8FAFC;
    border-left: 3px solid #6366F1;
}
.det-name  { flex: 1; font-size: 13px; font-weight: 600; color: #0F172A; }
.det-count { font-size: 20px; font-weight: 700; color: #6366F1; min-width: 28px; text-align: right; }
.det-delta {
    font-size: 11px; padding: 2px 7px; border-radius: 10px; font-weight: 600;
}
.delta-ok      { background: #DCFCE7; color: #15803D; }
.delta-surplus { background: #FEF3C7; color: #B45309; }
.delta-deficit { background: #FEF2F2; color: #DC2626; }
/* Audit / discrepancy report */
.disc-scroll { max-height: 280px; overflow-y: auto; padding: 10px 14px; }
.disc-row {
    padding: 9px 12px; border-radius: 8px; margin-bottom: 6px;
    font-size: 12px;
}
.disc-match   { background: #F0FDF4; border-left: 3px solid #10B981; }
.disc-deficit { background: #FEF2F2; border-left: 3px solid #EF4444; }
.disc-surplus { background: #FFFBEB; border-left: 3px solid #F59E0B; }
.disc-phantom { background: #FAF5FF; border-left: 3px solid #A855F7; }
.disc-head { display: flex; justify-content: space-between; font-weight: 600; }
.disc-sub  { display: flex; justify-content: space-between; margin-top: 3px;
             font-size: 11px; opacity: .75; }
/* Status banner */
.status-banner {
    margin: 0 14px 12px;
    padding: 10px 14px;
    border-radius: 8px;
    font-size: 13px; font-weight: 600;
    display: none;
}
.status-banner.show { display: block; }
.banner-clean  { background: #DCFCE7; color: #15803D; }
.banner-issues { background: #FEF2F2; color: #DC2626; }
/* Offline warning */
.offline-banner {
    background: #FEF3C7; color: #92400E;
    padding: 10px 16px; font-size: 13px; font-weight: 600;
    border-radius: 0 0 12px 12px;
    display: <%= visionOnline ? "none" : "block" %>;
}
/* DB table */
.db-table { width: 100%; font-size: 12px; border-collapse: collapse; }
.db-table th { padding: 7px 10px; background: #F8FAFC; color: #64748B;
               font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: .5px; }
.db-table td { padding: 7px 10px; border-bottom: 1px solid #F8FAFC; color: #374151; }
.db-table tr:last-child td { border-bottom: none; }
.db-table tr.mismatch td { color: #DC2626; font-weight: 600; }

/* FIX #12 — Badge classes (referenced in renderAudit but were missing here) */
.badge {
    font-size: 10px; font-weight: 700; padding: 2px 8px;
    border-radius: 10px; text-transform: uppercase; letter-spacing: .5px;
}
.badge-green { background: #DCFCE7; color: #15803D; }
.badge-red   { background: #FEF2F2; color: #DC2626; }
.badge-blue  { background: #EFF6FF; color: #1D4ED8; }

/* FIX #10 — Server status pill CSS classes (replaces inline styles on serverStatus div) */
.server-status-pill {
    font-size: 12px; padding: 5px 12px; border-radius: 20px; font-weight: 600;
}
.server-online  { background: #DCFCE7; color: #15803D; }
.server-offline { background: #FEF2F2; color: #DC2626; }
</style>
</head>
<body>

<%-- ── Topbar ────────────────────────────────────────────────────────────── --%>
<div class="topbar">
  <a href="<%= ctx %>/products" class="brand">&#9641; InventoryPro</a>
  <div class="nav-links">
    <a href="<%= ctx %>/products">&#128230; Products</a>
    <a href="<%= ctx %>/transactions">&#128260; Transactions</a>
    <a href="<%= ctx %>/auditlog">&#128203; Audit Log</a>
    <a href="<%= ctx %>/nlp">&#128172; NLP Query</a>
    <a href="<%= ctx %>/forecast">&#128200; Forecast</a>
    <a href="<%= ctx %>/anomaly">&#128683; Anomaly</a>
    <a href="<%= ctx %>/csvimport">&#128196; CSV Import</a>
    <a href="<%= ctx %>/visual-audit" class="active">&#128247; Visual Audit</a>
  </div>
  <div class="user-info">
    Welcome, <strong><%= escHtml(username) %></strong>
    &nbsp;|&nbsp;<span style="color:#6366F1;"><%= escHtml(role) %></span>
    <a href="<%= ctx %>/logout" class="btn-logout">&#9211; Logout</a>
  </div>
</div>

<%-- ── Page heading ─────────────────────────────────────────────────────── --%>
<div class="container" style="padding-bottom:0;">
  <div style="display:flex;justify-content:space-between;align-items:flex-start;margin-bottom:18px;">
    <div>
      <div class="page-title">&#128247; Visual Inventory Audit</div>
      <div class="page-sub">YOLOv8n live detection — webcam stream → real-time count vs database comparison</div>
    </div>
    <div style="display:flex;align-items:center;gap:10px;">
      <%-- FIX #10 — Use CSS classes instead of inline styles for server status --%>
      <div id="serverStatus" class="server-status-pill <%= visionOnline ? "server-online" : "server-offline" %>">
        <%= visionOnline ? "&#9679; Vision Server Online" : "&#9679; Vision Server Offline" %>
      </div>
    </div>
  </div>
</div>

<%-- ── Main layout ─────────────────────────────────────────────────────── --%>
<div class="container" style="padding-top:0;">
  <div class="va-layout">

    <%-- ── Left: Video ──────────────────────────────────────────────────── --%>
    <div class="video-card">
      <div class="offline-banner" id="offlineBanner">
        &#9888;&nbsp; vision_server.py is not running. Start it with: <code>python vision_server.py</code>
      </div>
      <div class="stream-wrap">
        <div class="no-stream" id="noStream">
          <div class="no-stream-icon">&#128247;</div>
          <div style="font-size:16px;font-weight:600;color:#64748B;">Live Webcam Feed</div>
          <div style="font-size:13px;color:#475569;">Click <strong>Start Camera</strong> to begin YOLOv8 detection</div>
          <div style="font-size:11px;color:#334155;margin-top:8px;">
            Objects detected in real-time &amp; compared against your inventory database
          </div>
        </div>
        <%-- MJPEG stream served directly from Flask ─────────────────────── --%>
        <img id="streamImg" src="" alt="Live YOLOv8 stream" />
      </div>
      <div class="video-footer">
        <span class="live-pill" id="livePill">&#9679; LIVE</span>
        <span class="fps-tag"   id="fpsBadge">0.0 FPS</span>
        <span class="frame-tag" id="frameBadge">Frame 0</span>
        <span class="model-tag">YOLOv8n · COCO-80</span>
      </div>
    </div>

    <%-- ── Right: Controls + Data ───────────────────────────────────────── --%>
    <div class="right-panel">

      <%-- Controls card --%>
      <div class="panel-card">
        <div class="panel-header">&#127918; Camera Controls</div>
        <div class="controls-grid">
          <button class="btn-va btn-start" id="btnStart" onclick="startAudit()">
            &#9654; Start Camera
          </button>
          <button class="btn-va btn-stop"  id="btnStop"  onclick="stopAudit()" disabled>
            &#9646;&#9646; Stop
          </button>
          <button class="btn-va btn-audit" id="btnAudit" onclick="runAudit()" disabled>
            &#128683; Freeze &amp; Run Audit
          </button>
          <button class="btn-va btn-clear" onclick="clearResults()">
            &#10006; Clear Results
          </button>
        </div>
        <div class="conf-row">
          <label>Confidence:</label>
          <input type="range" min="10" max="90" value="40" id="confSlider"
                 oninput="updateConf(this.value)"/>
          <span id="confVal">40%</span>
        </div>
      </div>

      <%-- KPI mini bar --%>
      <div class="panel-card">
        <div class="kpi-mini">
          <div class="kpi-mini-item">
            <div class="kpi-mini-label">Detected</div>
            <div class="kpi-mini-val indigo" id="kpiDetected">0</div>
          </div>
          <div class="kpi-mini-item">
            <div class="kpi-mini-label">Types</div>
            <div class="kpi-mini-val" id="kpiTypes">0</div>
          </div>
          <div class="kpi-mini-item">
            <div class="kpi-mini-label">Issues</div>
            <div class="kpi-mini-val red" id="kpiIssues">—</div>
          </div>
          <div class="kpi-mini-item">
            <div class="kpi-mini-label">Accuracy</div>
            <div class="kpi-mini-val green" id="kpiAccuracy">—</div>
          </div>
        </div>

        <%-- Status banner --%>
        <div class="status-banner" id="statusBanner"></div>

        <%-- Live detections list --%>
        <div class="panel-header" style="border-top:1px solid #F1F5F9;">
          &#128270; Live Detections
          <span style="float:right;font-size:10px;color:#CBD5E1;font-weight:400;text-transform:none;">
            updates every 300ms
          </span>
        </div>
        <div class="detections-scroll" id="detectionsList">
          <div style="color:#94A3B8;font-size:13px;text-align:center;padding:20px;">
            Start camera to see live detections
          </div>
        </div>
      </div>

      <%-- Audit / discrepancy report --%>
      <div class="panel-card" id="auditCard" style="display:none;">
        <div class="panel-header">
          &#9888; Discrepancy Report
          <span id="auditTimestamp" style="float:right;font-size:10px;color:#CBD5E1;font-weight:400;text-transform:none;"></span>
        </div>
        <div class="disc-scroll" id="discList"></div>
      </div>

      <%-- DB reference table (collapsible) --%>
      <div class="panel-card">
        <div class="panel-header" style="cursor:pointer;" onclick="toggleDB()">
          &#128230; Database Reference
          <span id="dbToggle" style="float:right;font-weight:400;text-transform:none;font-size:12px;">
            show &#9660;
          </span>
        </div>
        <div id="dbTableWrap" style="display:none;overflow:auto;max-height:200px;">
          <table class="db-table" id="dbTable">
            <thead>
              <tr><th>Product</th><th>Category</th><th>DB Qty</th><th>Visual</th></tr>
            </thead>
            <tbody>
              <%-- FIX #2 — Use escHtml() for all product field output --%>
              <% if (products != null) { for (Product p : products) { %>
              <tr id="dbrow-<%= slug(p.getName()) %>">
                <td><strong><%= escHtml(p.getName()) %></strong></td>
                <td style="color:#94A3B8;"><%= escHtml(p.getCategory()) %></td>
                <td><%= p.getQuantity() %></td>
                <td id="vis-<%= slug(p.getName()) %>" style="color:#94A3B8;">—</td>
              </tr>
              <% } } %>
            </tbody>
          </table>
        </div>
      </div>

    </div><%-- end right-panel --%>
  </div><%-- end va-layout --%>
</div>

<%-- ── JavaScript ──────────────────────────────────────────────────────── --%>
<script>
const CTX        = "<%= escJs(ctx) %>";
const VISION_URL = "<%= escJs(visionBase) %>";  // http://localhost:5001

let polling    = null;
let isRunning  = false;
let prevCounts = {};
let lastCounts = {};

// ── DB inventory from server (FIX #2 — safely escaped via escJs()) ────
const DB_PRODUCTS = [
  <% if (products != null) { for (int i=0; i<products.size(); i++) { Product p = products.get(i); %>
  { name: "<%= escJs(p.getName()) %>", quantity: <%= p.getQuantity() %>, category: "<%= escJs(p.getCategory()) %>", slug: "<%= slug(p.getName()) %>" }<%= i < products.size()-1 ? "," : "" %>
  <% } } %>
];

// ── Start ──────────────────────────────────────────────────────────────
async function startAudit() {
  setBtn(true);
  try {
    const r = await fetch(`${CTX}/visual-audit/start`, { method: "POST" });
    const d = await r.json();
    if (d.error) { alert("Error: " + d.error + "\n\nHint: " + (d.hint||"")); setBtn(false); return; }

    // Show MJPEG stream — directly from Flask (bypasses Spring Boot for performance)
    document.getElementById("noStream").style.display  = "none";
    const img = document.getElementById("streamImg");
    img.style.display = "block";
    img.src = `${VISION_URL}/stream?t=${Date.now()}`;

    document.getElementById("livePill").classList.add("visible");
    document.getElementById("btnAudit").disabled = false;
    document.getElementById("offlineBanner").style.display = "none";

    // FIX #10 — Use CSS class toggle instead of inline style manipulation
    const statusEl = document.getElementById("serverStatus");
    statusEl.className = "server-status-pill server-online";
    statusEl.innerHTML = "&#9679; Vision Server Online";

    isRunning = true;
    startPolling();
  } catch(e) {
    alert("Cannot reach vision_server.py at port 5001.\nMake sure it is running.");
    setBtn(false);
  }
}

// ── Stop ───────────────────────────────────────────────────────────────
async function stopAudit() {
  stopPolling();
  await fetch(`${CTX}/visual-audit/stop`, { method: "POST" }).catch(()=>{});
  document.getElementById("streamImg").style.display = "none";
  document.getElementById("noStream").style.display  = "flex";
  document.getElementById("livePill").classList.remove("visible");
  document.getElementById("fpsBadge").textContent    = "0.0 FPS";
  document.getElementById("frameBadge").textContent  = "Frame 0";
  // FIX #7 — Explicitly disable Audit button when camera stops
  document.getElementById("btnAudit").disabled = true;
  isRunning = false;
  setBtn(false);
}

// ── Polling (counts, not the stream — stream is direct MJPEG) ─────────
function startPolling() {
  if (polling) clearInterval(polling);
  polling = setInterval(async () => {
    try {
      const r = await fetch(`${CTX}/visual-audit/counts`);
      const d = await r.json();
      if (d.error) return;
      lastCounts = d.counts || {};
      updateDetections(lastCounts, d.fps, d.frame);
    } catch(e) {}
  }, 300);
}
function stopPolling() {
  if (polling) { clearInterval(polling); polling = null; }
}

// ── Update live detection list ─────────────────────────────────────────
// FIX #2 — Use p.slug (pre-computed server-side) for DOM id lookups
function updateDetections(counts, fps, frame) {
  if (fps !== undefined)   document.getElementById("fpsBadge").textContent   = fps.toFixed(1) + " FPS";
  if (frame !== undefined) document.getElementById("frameBadge").textContent = "Frame " + frame;

  const total = Object.values(counts).reduce((a,b)=>a+b, 0);
  document.getElementById("kpiDetected").textContent = total;
  document.getElementById("kpiTypes").textContent    = Object.keys(counts).length;

  // Update DB table visual column
  for (const p of DB_PRODUCTS) {
    const cell = document.getElementById("vis-" + p.slug);
    if (cell) {
      const v = counts[p.name] || 0;
      cell.textContent = v || "—";
      cell.style.color = v === 0 ? "#94A3B8" : v === p.quantity ? "#10B981" : "#EF4444";
      const row = document.getElementById("dbrow-" + p.slug);
      if (row) row.className = (v > 0 && v !== p.quantity) ? "mismatch" : "";
    }
  }

  const list = document.getElementById("detectionsList");
  const entries = Object.entries(counts).sort((a,b) => b[1]-a[1]);
  if (!entries.length) {
    list.innerHTML = '<div style="color:#94A3B8;font-size:13px;text-align:center;padding:16px;">No products in frame</div>';
    return;
  }

  list.innerHTML = entries.map(([name, count]) => {
    const db = DB_PRODUCTS.find(p => p.name === name);
    const dbQty = db ? db.quantity : null;
    let deltaHtml = "";
    if (dbQty !== null) {
      const diff = count - dbQty;
      if (diff === 0)      deltaHtml = `<span class="det-delta delta-ok">&#10003; Match</span>`;
      else if (diff > 0)   deltaHtml = `<span class="det-delta delta-surplus">+${diff}</span>`;
      else                 deltaHtml = `<span class="det-delta delta-deficit">${diff}</span>`;
    }
    const prev  = prevCounts[name] || 0;
    const trend = count > prev ? " ↑" : count < prev ? " ↓" : "";
    const color = dbQty !== null && count !== dbQty ? "#EF4444" : "#6366F1";
    // FIX #2 — name is from server-sourced DB_PRODUCTS; safe for display (already escaped)
    return `<div class="det-item" style="border-left-color:${color};">
      <div class="det-name">${escText(name)}<span style="color:#94A3B8;font-size:10px;font-weight:400;">${trend}</span></div>
      ${deltaHtml}
      <div class="det-count" style="color:${color};">${count}</div>
    </div>`;
  }).join("");
  prevCounts = {...counts};
}

// ── Run Audit ──────────────────────────────────────────────────────────
async function runAudit() {
  document.getElementById("btnAudit").textContent = "&#128683; Auditing...";
  document.getElementById("btnAudit").disabled = true;
  try {
    const r = await fetch(`${CTX}/visual-audit/audit`, { method: "POST" });
    const d = await r.json();
    if (d.error) { alert("Audit error: " + d.error); return; }
    renderAudit(d);
  } catch(e) {
    alert("Audit failed. Make sure camera is running.");
  } finally {
    document.getElementById("btnAudit").textContent = "&#128683; Freeze &amp; Run Audit";
    // FIX #8 — Only re-enable if camera is still actually running
    document.getElementById("btnAudit").disabled = !isRunning;
  }
}

function renderAudit(d) {
  const card = document.getElementById("auditCard");
  card.style.display = "block";

  document.getElementById("kpiIssues").textContent   = d.total_issues;
  document.getElementById("kpiAccuracy").textContent = d.accuracy_pct + "%";
  document.getElementById("auditTimestamp").textContent =
    new Date(d.timestamp).toLocaleTimeString();

  const banner = document.getElementById("statusBanner");
  if (d.status === "CLEAN") {
    banner.className = "status-banner show banner-clean";
    banner.innerHTML = "&#10003; All detected items match the database.";
  } else {
    banner.className = "status-banner show banner-issues";
    banner.innerHTML = "&#9888; " + d.total_issues + " discrepanc" + (d.total_issues === 1 ? "y" : "ies") + " found.";
  }

  const allItems = [...(d.discrepancies||[]), ...(d.matched||[])];
  if (!allItems.length) {
    document.getElementById("discList").innerHTML =
      '<div style="color:#94A3B8;font-size:13px;padding:12px;">No items detected in frame to compare.</div>';
    return;
  }

  const icons = { MATCH:"&#10003;", DEFICIT:"&#9660;", SURPLUS:"&#9650;", PHANTOM:"?" };
  const cls   = { MATCH:"disc-match", DEFICIT:"disc-deficit", SURPLUS:"disc-surplus", PHANTOM:"disc-phantom" };

  // FIX — Avoid nested backticks and complex ternaries inside template literal
  //        attributes (both cause JSP parser / NetBeans errors). Use plain
  //        string concatenation instead.
  document.getElementById("discList").innerHTML = allItems.map(function(item) {
    var rowCls   = cls[item.status]   || "disc-match";
    var icon     = icons[item.status] || "?";
    var badgeCls = item.status === "MATCH"   ? "badge-green"
                 : item.status === "PHANTOM" ? "badge-blue"
                 :                             "badge-red";
    var diffSign = item.difference > 0 ? "+" : "";
    var severity = (item.severity && item.severity !== "LOW")
                 ? '<div style="font-size:10px;margin-top:3px;opacity:.7;">Severity: '
                     + escText(item.severity) + '</div>'
                 : "";
    return '<div class="disc-row ' + rowCls + '">'
         +   '<div class="disc-head">'
         +     '<span>' + icon + ' ' + escText(item.product) + '</span>'
         +     '<span class="badge ' + badgeCls + '">' + escText(item.status) + '</span>'
         +   '</div>'
         +   '<div class="disc-sub">'
         +     '<span>Visual: <strong>' + item.visual_count + '</strong>'
         +       '&nbsp;&nbsp;DB: <strong>' + item.db_quantity + '</strong></span>'
         +     '<span style="font-weight:700;">' + diffSign + item.difference + '</span>'
         +   '</div>'
         +   severity
         + '</div>';
  }).join("");
}

// FIX #3 — clearResults now also resets Detected and Types KPIs
function clearResults() {
  document.getElementById("auditCard").style.display  = "none";
  document.getElementById("statusBanner").className   = "status-banner";
  document.getElementById("kpiIssues").textContent    = "—";
  document.getElementById("kpiAccuracy").textContent  = "—";
  document.getElementById("kpiDetected").textContent  = "0";
  document.getElementById("kpiTypes").textContent     = "0";
  document.getElementById("discList").innerHTML        = "";
  prevCounts = {};
}

// ── DB table toggle ────────────────────────────────────────────────────
function toggleDB() {
  const wrap   = document.getElementById("dbTableWrap");
  const toggle = document.getElementById("dbToggle");
  const open   = wrap.style.display === "none";
  wrap.style.display  = open ? "block" : "none";
  toggle.innerHTML    = open ? "hide &#9650;" : "show &#9660;";
}

// ── Confidence ─────────────────────────────────────────────────────────
// FIX #6 — Clamp value server-side via validation; also clamp client-side
async function updateConf(val) {
  const clamped = Math.min(90, Math.max(10, parseInt(val, 10)));
  document.getElementById("confVal").textContent = clamped + "%";
  fetch(`${CTX}/visual-audit/conf`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ threshold: clamped / 100 })
  }).catch(()=>{});
}

// ── Helper ─────────────────────────────────────────────────────────────
function setBtn(started) {
  document.getElementById("btnStart").disabled = started;
  document.getElementById("btnStop").disabled  = !started;
}

/** FIX #2 — Escape user-derived strings before inserting into innerHTML */
function escText(s) {
  if (s == null) return "";
  return String(s)
    .replace(/&/g,"&amp;").replace(/</g,"&lt;")
    .replace(/>/g,"&gt;").replace(/"/g,"&quot;");
}
</script>
</body>
</html>
