"""
InventoryPro — Visual Audit Live Stream Server
File: vision_server.py  |  Port: 5001

This is the REAL server you run on your local machine.
It captures your webcam, runs YOLOv8 frame-by-frame, and serves
results to your Spring Boot web app via REST + SSE.

SETUP:
    pip install flask flask-cors ultralytics opencv-python pillow numpy

RUN:
    python vision_server.py

Then open: http://localhost:5001/demo  (standalone demo page)
Or connect from Spring Boot: http://localhost:5001/stream  (MJPEG)
"""

import cv2
import base64
import io
import json
import time
import threading
import traceback
from collections import defaultdict, deque
from datetime import datetime
from flask import Flask, Response, jsonify, request, render_template_string
from flask_cors import CORS
from PIL import Image
import numpy as np

app = Flask(__name__)
CORS(app)  # Allow Spring Boot (9090) to call us (5001)

# ─────────────────────────────────────────────────────────────────────────────
# YOLO Model
# ─────────────────────────────────────────────────────────────────────────────
print("[vision_server] Loading YOLOv8n model...")
from ultralytics import YOLO
model = YOLO("yolov8n.pt")
COCO_NAMES = model.names
print(f"[vision_server] YOLOv8n ready. {len(COCO_NAMES)} classes.")

# Map COCO class names → your inventory product names
PRODUCT_MAP = {
    "laptop":       "Laptop",
    "keyboard":     "Keyboard",
    "mouse":        "Mouse",
    "cell phone":   "Headphones",
    "tv":           "Monitor",
    "remote":       "Monitor",
    "chair":        "Desk Chair",
    "book":         "Notebook",
    "backpack":     "Pen Drive",
    "cup":          "Pen Drive",
    "bottle":       "Pen Drive",
    "scissors":     "Keyboard",
    "clock":        "Laptop",
}

# ─────────────────────────────────────────────────────────────────────────────
# Global State
# ─────────────────────────────────────────────────────────────────────────────
class AuditState:
    def __init__(self):
        self.lock         = threading.Lock()
        self.running      = False
        self.cap          = None
        self.latest_frame = None          # JPEG bytes, annotated
        self.latest_raw   = None          # JPEG bytes, clean
        self.detections   = []            # list of {label, confidence, bbox, product}
        self.counts       = defaultdict(int)  # product_name → count
        self.fps          = 0.0
        self.frame_num    = 0
        self.history      = deque(maxlen=30)  # last 30 frame count dicts (for smoothing)
        self.db_products  = []            # injected from Spring Boot /api/products
        self.last_audit   = None          # last full audit result
        self.conf_thresh  = 0.40

state = AuditState()

# ─────────────────────────────────────────────────────────────────────────────
# Capture + Inference Thread
# ─────────────────────────────────────────────────────────────────────────────
def capture_loop():
    """Runs in background thread. Captures frames, runs YOLO, updates state."""
    state.cap = cv2.VideoCapture(0)
    if not state.cap.isOpened():
        print("[vision_server] ERROR: Cannot open webcam (camera index 0)")
        state.running = False
        return

    state.cap.set(cv2.CAP_PROP_FRAME_WIDTH,  1280)
    state.cap.set(cv2.CAP_PROP_FRAME_HEIGHT, 720)
    state.cap.set(cv2.CAP_PROP_FPS, 30)

    t_last = time.time()
    frame_count = 0

    print("[vision_server] Webcam opened. Starting detection loop...")

    while state.running:
        ret, frame = state.cap.read()
        if not ret:
            time.sleep(0.05)
            continue

        # ── Run YOLO every frame ──────────────────────────────────────────
        results = model(frame, conf=state.conf_thresh, verbose=False, stream=False)

        detections = []
        frame_counts = defaultdict(int)

        for r in results:
            for box in r.boxes:
                cls_id = int(box.cls[0])
                label  = COCO_NAMES[cls_id]
                conf   = float(box.conf[0])
                x1, y1, x2, y2 = map(int, box.xyxy[0].tolist())

                product = PRODUCT_MAP.get(label, None)
                detections.append({
                    "label":      label,
                    "product":    product,
                    "confidence": round(conf, 3),
                    "bbox":       [x1, y1, x2, y2],
                })
                if product:
                    frame_counts[product] += 1

            # Get annotated frame from YOLO (draws boxes + labels)
            annotated = r.plot(
                conf=True,
                line_width=2,
                font_size=0.6,
                labels=True,
            )

        # Encode annotated frame to JPEG
        _, ann_buf = cv2.imencode(".jpg", annotated, [cv2.IMWRITE_JPEG_QUALITY, 80])
        _, raw_buf = cv2.imencode(".jpg", frame,     [cv2.IMWRITE_JPEG_QUALITY, 75])

        # ── Update state ──────────────────────────────────────────────────
        frame_count += 1
        t_now = time.time()
        if t_now - t_last >= 1.0:
            state.fps  = frame_count / (t_now - t_last)
            frame_count = 0
            t_last      = t_now

        state.history.append(dict(frame_counts))

        # Smoothed counts = max seen in last N frames (more stable than per-frame)
        smoothed = defaultdict(int)
        for h in state.history:
            for k, v in h.items():
                smoothed[k] = max(smoothed[k], v)

        with state.lock:
            state.latest_frame = ann_buf.tobytes()
            state.latest_raw   = raw_buf.tobytes()
            state.detections   = detections
            state.counts       = dict(smoothed)
            state.frame_num   += 1

    if state.cap:
        state.cap.release()
    print("[vision_server] Capture loop stopped.")


# ─────────────────────────────────────────────────────────────────────────────
# Flask Routes
# ─────────────────────────────────────────────────────────────────────────────

@app.route("/health")
def health():
    return jsonify({
        "status":   "ok",
        "running":  state.running,
        "fps":      round(state.fps, 1),
        "model":    "YOLOv8n",
        "classes":  len(COCO_NAMES),
    })


@app.route("/start", methods=["POST"])
def start():
    if state.running:
        return jsonify({"status": "already_running"})
    state.running = True
    t = threading.Thread(target=capture_loop, daemon=True)
    t.start()
    return jsonify({"status": "started"})


@app.route("/stop", methods=["POST"])
def stop():
    state.running = False
    return jsonify({"status": "stopped"})


@app.route("/stream")
def stream():
    """MJPEG stream — embed as <img src='http://localhost:5001/stream'>"""
    def generate():
        while True:
            with state.lock:
                frame = state.latest_frame
            if frame:
                yield (b"--frame\r\n"
                       b"Content-Type: image/jpeg\r\n\r\n" + frame + b"\r\n")
            time.sleep(1 / 25)  # 25 fps max
    return Response(
        generate(),
        mimetype="multipart/x-mixed-replace; boundary=frame"
    )


@app.route("/snapshot")
def snapshot():
    """Returns current frame as base64 JPEG + detection data."""
    with state.lock:
        frame    = state.latest_frame
        dets     = list(state.detections)
        counts   = dict(state.counts)
        fps      = state.fps
        frame_n  = state.frame_num

    if not frame:
        return jsonify({"error": "No frame available. Call /start first."}), 503

    return jsonify({
        "image_b64":   base64.b64encode(frame).decode(),
        "detections":  dets,
        "counts":      counts,
        "fps":         round(fps, 1),
        "frame":       frame_n,
        "timestamp":   datetime.now().isoformat(),
    })


@app.route("/counts")
def counts():
    """Lightweight endpoint — just counts + fps, no image. Poll this fast."""
    with state.lock:
        return jsonify({
            "counts":      dict(state.counts),
            "fps":         round(state.fps, 1),
            "frame":       state.frame_num,
            "detections":  len(state.detections),
            "running":     state.running,
        })


@app.route("/audit", methods=["POST"])
def audit():
    """
    Freeze current visual counts and compare against DB records.
    Body (optional): {"db_products": [{"name":..., "quantity":...}, ...]}
    If not provided, uses last-injected db_products.
    """
    body = request.get_json(silent=True) or {}
    db_products = body.get("db_products") or state.db_products

    with state.lock:
        visual_counts = dict(state.counts)
        frame_b64     = base64.b64encode(state.latest_frame).decode() if state.latest_frame else ""

    # ── Compare ───────────────────────────────────────────────────────────────
    db_by_name = {p["name"]: p for p in db_products}
    discrepancies = []
    matched = []

    for product, visual_count in visual_counts.items():
        if product in db_by_name:
            db_qty = db_by_name[product]["quantity"]
            diff   = visual_count - db_qty
            status = "MATCH" if diff == 0 else ("SURPLUS" if diff > 0 else "DEFICIT")
            entry  = {
                "product":       product,
                "visual_count":  visual_count,
                "db_quantity":   db_qty,
                "difference":    diff,
                "status":        status,
                "severity":      "HIGH" if abs(diff) > 5 else ("MEDIUM" if abs(diff) > 1 else "LOW"),
            }
            (matched if status == "MATCH" else discrepancies).append(entry)
        else:
            discrepancies.append({
                "product":      product,
                "visual_count": visual_count,
                "db_quantity":  0,
                "difference":   visual_count,
                "status":       "PHANTOM",
                "severity":     "HIGH",
            })

    accuracy = len(matched) / max(len(visual_counts), 1) * 100

    result = {
        "visual_counts":  visual_counts,
        "discrepancies":  discrepancies,
        "matched":        matched,
        "accuracy_pct":   round(accuracy, 1),
        "total_detected": sum(visual_counts.values()),
        "total_issues":   len(discrepancies),
        "annotated_frame": frame_b64,
        "timestamp":      datetime.now().isoformat(),
        "status":         "CLEAN" if not discrepancies else "ISSUES_FOUND",
    }
    state.last_audit = result
    return jsonify(result)


@app.route("/db_products", methods=["POST"])
def set_db_products():
    """Spring Boot posts current inventory here so /audit can compare."""
    body = request.get_json()
    state.db_products = body.get("products", [])
    return jsonify({"stored": len(state.db_products)})


@app.route("/conf", methods=["POST"])
def set_conf():
    """Adjust confidence threshold on the fly."""
    body = request.get_json()
    state.conf_thresh = float(body.get("threshold", 0.40))
    return jsonify({"threshold": state.conf_thresh})


# ─────────────────────────────────────────────────────────────────────────────
# Standalone Demo Page (no Spring Boot needed)
# ─────────────────────────────────────────────────────────────────────────────
DEMO_HTML = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>InventoryPro — Live Visual Audit</title>
<style>
* { margin:0; padding:0; box-sizing:border-box; }
body { font-family: 'Segoe UI', sans-serif; background: #0F172A; color: #E2E8F0; }
header { background: #1E293B; padding: 16px 28px; display: flex;
         justify-content: space-between; align-items: center;
         border-bottom: 1px solid #334155; }
header .brand { font-size: 18px; font-weight: 700; color: #6366F1; }
header .status-dot { width: 10px; height: 10px; border-radius: 50%;
                     background: #EF4444; display: inline-block; margin-right: 6px; }
header .status-dot.live { background: #10B981; animation: pulse 1.5s infinite; }
@keyframes pulse { 0%,100%{opacity:1} 50%{opacity:.4} }
.layout { display: grid; grid-template-columns: 1fr 380px; height: calc(100vh - 61px); }
.video-panel { position: relative; background: #000; overflow: hidden; }
.video-panel img { width: 100%; height: 100%; object-fit: contain; }
.video-overlay { position: absolute; bottom: 16px; left: 16px; right: 16px;
                 display: flex; gap: 12px; }
.fps-badge { background: rgba(0,0,0,0.75); color: #10B981; padding: 4px 10px;
             border-radius: 6px; font-size: 12px; font-weight: 700;
             font-family: monospace; backdrop-filter: blur(4px); }
.frame-badge { background: rgba(0,0,0,0.75); color: #94A3B8; padding: 4px 10px;
               border-radius: 6px; font-size: 12px; font-family: monospace; }
.side-panel { background: #1E293B; border-left: 1px solid #334155;
              display: flex; flex-direction: column; overflow: hidden; }
.controls { padding: 16px; border-bottom: 1px solid #334155; display: flex; gap: 8px; flex-wrap: wrap; }
.btn { padding: 8px 16px; border-radius: 7px; border: none; font-size: 13px;
       font-weight: 600; cursor: pointer; transition: opacity .15s; }
.btn:hover { opacity: .85; }
.btn-green  { background: #10B981; color: #fff; }
.btn-red    { background: #EF4444; color: #fff; }
.btn-indigo { background: #6366F1; color: #fff; }
.btn-slate  { background: #334155; color: #E2E8F0; }
.conf-row { padding: 0 16px 12px; display: flex; align-items: center; gap: 10px; }
.conf-row label { font-size: 12px; color: #94A3B8; min-width: 100px; }
.conf-row input[type=range] { flex: 1; }
.conf-row span { font-size: 12px; color: #6366F1; font-weight: 700; min-width: 36px; }
.counts-area { flex: 1; overflow-y: auto; padding: 12px 16px; }
.counts-area h3 { font-size: 11px; font-weight: 700; color: #64748B;
                  text-transform: uppercase; letter-spacing: 1px; margin-bottom: 10px; }
.count-item { display: flex; align-items: center; gap: 10px; padding: 8px 12px;
              background: #0F172A; border-radius: 8px; margin-bottom: 6px;
              border-left: 3px solid #6366F1; }
.count-item .name { flex: 1; font-size: 13px; font-weight: 600; color: #E2E8F0; }
.count-item .badge { font-size: 20px; font-weight: 700; color: #6366F1; min-width: 28px; text-align: right; }
.count-item .delta { font-size: 11px; padding: 2px 6px; border-radius: 10px; }
.delta-up   { background: #FEF3C7; color: #D97706; }
.delta-down { background: #FEF2F2; color: #EF4444; }
.delta-ok   { background: #DCFCE7; color: #16A34A; }
.audit-area { border-top: 1px solid #334155; padding: 14px 16px; max-height: 280px; overflow-y: auto; }
.audit-area h3 { font-size: 11px; font-weight: 700; color: #64748B;
                 text-transform: uppercase; letter-spacing: 1px; margin-bottom: 8px; }
.disc-item { padding: 8px 12px; border-radius: 7px; margin-bottom: 6px; font-size: 12px; }
.disc-match   { background: #0F2D1A; border-left: 3px solid #10B981; color: #6EE7B7; }
.disc-deficit { background: #2D0F0F; border-left: 3px solid #EF4444; color: #FCA5A5; }
.disc-surplus { background: #2D200F; border-left: 3px solid #F59E0B; color: #FCD34D; }
.disc-phantom { background: #1F0F2D; border-left: 3px solid #A855F7; color: #D8B4FE; }
.disc-row { display: flex; justify-content: space-between; }
.kpi-row { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; padding: 12px 16px; border-top: 1px solid #334155; }
.kpi { background: #0F172A; border-radius: 8px; padding: 10px 12px; }
.kpi-label { font-size: 9px; color: #64748B; text-transform: uppercase; letter-spacing: 1px; }
.kpi-val   { font-size: 22px; font-weight: 700; color: #E2E8F0; margin-top: 2px; }
.kpi-val.green  { color: #10B981; }
.kpi-val.red    { color: #EF4444; }
.kpi-val.indigo { color: #6366F1; }
.no-stream { display: flex; flex-direction: column; align-items: center;
             justify-content: center; height: 100%; gap: 16px; color: #475569; }
.no-stream .icon { font-size: 64px; }
.toast { position: fixed; bottom: 24px; right: 24px; padding: 12px 20px;
         background: #1E293B; border: 1px solid #334155; border-radius: 8px;
         font-size: 13px; color: #E2E8F0; opacity: 0; transition: opacity .3s;
         pointer-events: none; max-width: 300px; }
.toast.show { opacity: 1; }
</style>
</head>
<body>
<header>
  <div class="brand">&#9641; InventoryPro — Live Visual Audit</div>
  <div style="display:flex;align-items:center;gap:16px;">
    <div id="statusText" style="font-size:13px;color:#64748B;">
      <span class="status-dot" id="dot"></span>
      <span id="statusLabel">Stopped</span>
    </div>
    <div style="font-size:12px;color:#475569;">YOLOv8n · COCO</div>
  </div>
</header>

<div class="layout">
  <div class="video-panel" id="videoPanel">
    <div class="no-stream" id="noStream">
      <div class="icon">&#128247;</div>
      <div style="font-size:16px;font-weight:600;">Live Webcam Feed</div>
      <div>Click <strong>Start Camera</strong> to begin detection</div>
    </div>
    <img id="streamImg" style="display:none;" alt="Live stream" />
    <div class="video-overlay">
      <div class="fps-badge" id="fpsBadge">0.0 FPS</div>
      <div class="frame-badge" id="frameBadge">Frame 0</div>
    </div>
  </div>

  <div class="side-panel">
    <div class="controls">
      <button class="btn btn-green"  onclick="startStream()">&#9654; Start Camera</button>
      <button class="btn btn-red"    onclick="stopStream()">&#9646;&#9646; Stop</button>
      <button class="btn btn-indigo" onclick="runAudit()">&#128683; Run Audit</button>
      <button class="btn btn-slate"  onclick="clearAudit()">&#10006; Clear</button>
    </div>
    <div class="conf-row">
      <label>Confidence: </label>
      <input type="range" min="10" max="90" value="40" id="confSlider"
             oninput="updateConf(this.value)" />
      <span id="confVal">40%</span>
    </div>

    <div class="kpi-row">
      <div class="kpi">
        <div class="kpi-label">Items Detected</div>
        <div class="kpi-val indigo" id="kpiDetected">0</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">Product Types</div>
        <div class="kpi-val" id="kpiTypes">0</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">Issues Found</div>
        <div class="kpi-val red" id="kpiIssues">—</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">Accuracy</div>
        <div class="kpi-val green" id="kpiAccuracy">—</div>
      </div>
    </div>

    <div class="counts-area">
      <h3>&#128270; Live Detections</h3>
      <div id="countsList">
        <div style="color:#475569;font-size:13px;text-align:center;padding:20px;">
          Start camera to see detections
        </div>
      </div>
    </div>

    <div class="audit-area" id="auditArea" style="display:none;">
      <h3>&#9888; Discrepancy Report</h3>
      <div id="discList"></div>
    </div>
  </div>
</div>

<div class="toast" id="toast"></div>

<script>
const BASE = "";  // same origin
let polling = null;
let prevCounts = {};

// ── Mock DB (simulates your Spring Boot inventory) ────────────────────────
// In real integration, Spring Boot posts this to /db_products
const MOCK_DB = [
  { name: "Laptop",    quantity: 3 },
  { name: "Mouse",     quantity: 5 },
  { name: "Keyboard",  quantity: 2 },
  { name: "Monitor",   quantity: 4 },
  { name: "Desk Chair",quantity: 2 },
  { name: "Notebook",  quantity: 8 },
  { name: "Headphones",quantity: 3 },
  { name: "Pen Drive", quantity: 6 },
];

async function startStream() {
  try {
    const r = await fetch(`${BASE}/start`, { method: "POST" });
    const d = await r.json();
    if (d.status === "started" || d.status === "already_running") {
      document.getElementById("noStream").style.display = "none";
      const img = document.getElementById("streamImg");
      img.style.display = "block";
      img.src = `${BASE}/stream?t=${Date.now()}`;
      document.getElementById("dot").classList.add("live");
      document.getElementById("statusLabel").textContent = "LIVE";
      startPolling();
      showToast("✅ Camera started — YOLOv8n running");
      // Push mock DB to server
      await fetch(`${BASE}/db_products`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ products: MOCK_DB })
      });
    }
  } catch(e) { showToast("❌ Cannot reach vision_server.py at :5001"); }
}

async function stopStream() {
  if (polling) { clearInterval(polling); polling = null; }
  await fetch(`${BASE}/stop`, { method: "POST" }).catch(() => {});
  document.getElementById("streamImg").style.display = "none";
  document.getElementById("noStream").style.display  = "flex";
  document.getElementById("dot").classList.remove("live");
  document.getElementById("statusLabel").textContent = "Stopped";
  showToast("⏹ Camera stopped");
}

function startPolling() {
  if (polling) clearInterval(polling);
  polling = setInterval(async () => {
    try {
      const r = await fetch(`${BASE}/counts`);
      const d = await r.json();
      updateCounts(d.counts, d.fps, d.frame);
    } catch(e) {}
  }, 300);  // poll 3× per second
}

function updateCounts(counts, fps, frame) {
  document.getElementById("fpsBadge").textContent   = fps.toFixed(1) + " FPS";
  document.getElementById("frameBadge").textContent = "Frame " + frame;
  document.getElementById("kpiDetected").textContent = Object.values(counts).reduce((a,b)=>a+b,0);
  document.getElementById("kpiTypes").textContent    = Object.keys(counts).length;

  const list = document.getElementById("countsList");
  const entries = Object.entries(counts).sort((a,b) => b[1]-a[1]);
  if (!entries.length) {
    list.innerHTML = '<div style="color:#475569;font-size:13px;text-align:center;padding:20px;">No products detected in frame</div>';
    return;
  }
  list.innerHTML = entries.map(([name, count]) => {
    const db = MOCK_DB.find(p => p.name === name);
    const dbQty = db ? db.quantity : null;
    let deltaHtml = "";
    if (dbQty !== null) {
      const diff = count - dbQty;
      if (diff === 0)       deltaHtml = `<span class="delta delta-ok">✓ Match</span>`;
      else if (diff > 0)    deltaHtml = `<span class="delta delta-up">+${diff} surplus</span>`;
      else                  deltaHtml = `<span class="delta delta-down">${diff} deficit</span>`;
    }
    const prev = prevCounts[name] || 0;
    const trend = count > prev ? "↑" : count < prev ? "↓" : "";
    return `<div class="count-item">
      <div class="name">${name} <span style="color:#475569;font-size:11px;">${trend}</span></div>
      ${deltaHtml}
      <div class="badge">${count}</div>
    </div>`;
  }).join("");
  prevCounts = {...counts};
}

async function runAudit() {
  showToast("🔍 Running audit...");
  try {
    const r = await fetch(`${BASE}/audit`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ db_products: MOCK_DB })
    });
    const d = await r.json();
    renderAudit(d);
    document.getElementById("kpiIssues").textContent   = d.total_issues;
    document.getElementById("kpiAccuracy").textContent = d.accuracy_pct + "%";
    showToast(d.status === "CLEAN" ? "✅ Audit complete — no issues!" : `⚠️ ${d.total_issues} discrepancies found`);
  } catch(e) {
    showToast("❌ Audit failed — is camera running?");
  }
}

function renderAudit(d) {
  const area = document.getElementById("auditArea");
  area.style.display = "block";
  const allItems = [...d.discrepancies, ...d.matched];
  if (!allItems.length) {
    document.getElementById("discList").innerHTML =
      '<div style="color:#10B981;font-size:13px;padding:8px;">No items detected in frame.</div>';
    return;
  }
  document.getElementById("discList").innerHTML = allItems.map(item => {
    let cls = "disc-match";
    if (item.status === "DEFICIT")  cls = "disc-deficit";
    if (item.status === "SURPLUS")  cls = "disc-surplus";
    if (item.status === "PHANTOM")  cls = "disc-phantom";
    const icon = {MATCH:"✓",DEFICIT:"▼",SURPLUS:"▲",PHANTOM:"?"}[item.status] || "?";
    return `<div class="disc-item ${cls}">
      <div class="disc-row">
        <strong>${icon} ${item.product}</strong>
        <span>${item.status}</span>
      </div>
      <div class="disc-row" style="margin-top:3px;font-size:11px;opacity:.8;">
        <span>Visual: ${item.visual_count} &nbsp;|&nbsp; DB: ${item.db_quantity}</span>
        <span>${item.difference > 0 ? "+" : ""}${item.difference}</span>
      </div>
    </div>`;
  }).join("");
}

function clearAudit() {
  document.getElementById("auditArea").style.display = "none";
  document.getElementById("kpiIssues").textContent   = "—";
  document.getElementById("kpiAccuracy").textContent = "—";
}

async function updateConf(val) {
  document.getElementById("confVal").textContent = val + "%";
  await fetch(`${BASE}/conf`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ threshold: val / 100 })
  }).catch(() => {});
}

function showToast(msg) {
  const t = document.getElementById("toast");
  t.textContent = msg;
  t.classList.add("show");
  setTimeout(() => t.classList.remove("show"), 3000);
}

// Auto-check server on load
fetch("/health").then(r => r.json())
  .then(d => showToast("✅ vision_server ready — YOLOv8n loaded"))
  .catch(() => showToast("⚠️ Start vision_server.py first"));
</script>
</body>
</html>
"""

@app.route("/demo")
def demo():
    return DEMO_HTML


if __name__ == "__main__":
    print("=" * 60)
    print("  InventoryPro — Visual Audit Server")
    print("  Demo:    http://localhost:5001/demo")
    print("  Stream:  http://localhost:5001/stream")
    print("  API:     http://localhost:5001/counts")
    print("=" * 60)
    app.run(host="0.0.0.0", port=5001, debug=False, threaded=True)
