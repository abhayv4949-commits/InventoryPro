<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page isELIgnored="true" %>
<%
    String username = (String) session.getAttribute("username");
    String role     = (String) session.getAttribute("role");
    if (username == null) { response.sendRedirect(request.getContextPath() + "/login"); return; }
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"/>
<title>Anomaly Detection — InventoryPro</title>
<link rel="stylesheet" href="<%= ctx %>/css/style.css"/>
<style>
.anomaly-layout { display: grid; grid-template-columns: 1fr 280px; gap: 20px; align-items: start; }
.header-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.flagged-badge { background: white; border-radius: 12px; padding: 16px 24px;
    box-shadow: 0 2px 8px rgba(0,0,0,0.06); text-align: center; min-width: 100px; }
.flagged-label { font-size: 10px; font-weight: 700; color: #94A3B8; text-transform: uppercase;
    letter-spacing: 1px; margin-bottom: 6px; }
.flagged-count { font-size: 36px; font-weight: 700; color: #EF4444; }
.btn-detect { padding: 12px 24px; background: #EF4444; color: white; border: none;
    border-radius: 10px; font-size: 14px; font-weight: 700; cursor: pointer; transition: opacity .15s; }
.btn-detect:hover { opacity: .88; }
.btn-detect:disabled { opacity: .5; cursor: not-allowed; }
.table-card { background: white; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    overflow: hidden; }
.table-card-header { padding: 14px 18px; border-bottom: 1px solid #F1F5F9; }
.table-card-title { font-size: 14px; font-weight: 700; color: #0F172A; }
.table-card-sub   { font-size: 12px; color: #94A3B8; margin-top: 2px; }
.loading-bar { height: 3px; background: linear-gradient(90deg,#EF4444 0%,#FCA5A5 50%,#EF4444 100%);
    background-size: 200%; animation: shimmer 1.5s infinite; display: none; }
@keyframes shimmer { 0%{background-position:200%} 100%{background-position:0%} }
.data-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.data-table th { padding: 10px 14px; background: #F8FAFC; color: #64748B;
    font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: .6px;
    text-align: left; border-bottom: 1px solid #F1F5F9; }
.data-table td { padding: 11px 14px; border-bottom: 1px solid #F8FAFC; color: #374151; }
.data-table tbody tr.anomaly { background: #FFF5F5; }
.data-table tbody tr.anomaly td { color: #DC2626; font-weight: 600; }
.type-in  { color: #16A34A; font-weight: 700; }
.type-out { color: #DC2626; font-weight: 700; }
.type-adj { color: #D97706; font-weight: 700; }
/* Report panel */
.report-card { background: white; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    overflow: hidden; min-height: 300px; }
.report-head { padding: 12px 16px; font-size: 11px; font-weight: 700; color: #64748B;
    text-transform: uppercase; letter-spacing: 1px; border-bottom: 1px solid #F1F5F9; }
.report-body { padding: 16px; }
.report-empty { color: #94A3B8; font-size: 13px; text-align: center; padding: 40px 16px; }
.anomaly-item { padding: 10px 12px; background: #FEF2F2; border-left: 3px solid #EF4444;
    border-radius: 6px; margin-bottom: 8px; }
.anomaly-item .ai-name  { font-size: 13px; font-weight: 700; color: #DC2626; }
.anomaly-item .ai-detail{ font-size: 11px; color: #94A3B8; margin-top: 3px; }
.clean-msg { padding: 12px; background: #F0FDF4; border-left: 3px solid #10B981;
    border-radius: 6px; font-size: 13px; color: #15803D; font-weight: 600; }
</style>
</head>
<body>
<div class="topbar">
  <a href="<%= ctx %>/products" class="brand">&#9641; InventoryPro</a>
  <div class="nav-links">
    <a href="<%= ctx %>/products">&#128230; Products</a>
    <a href="<%= ctx %>/transactions">&#128260; Transactions</a>
    <a href="<%= ctx %>/auditlog">&#128203; Audit Log</a>
    <a href="<%= ctx %>/nlp">&#128172; NLP Query</a>
    <a href="<%= ctx %>/forecast">&#128200; AI Forecast</a>
    <a href="<%= ctx %>/anomaly" class="active">&#128683; Anomaly</a>
    <a href="<%= ctx %>/csvimport">&#128196; CSV Import</a>
    <a href="<%= ctx %>/visual-audit">&#128247; Visual Audit</a>
  </div>
  <div class="user-info">
    Welcome, <strong><%= username %></strong>
    &nbsp;|&nbsp;<span style="color:#6366F1;"><%= role %></span>
    <a href="<%= ctx %>/logout" class="btn-logout">&#9211; Logout</a>
  </div>
</div>

<div class="container">
  <div class="header-row">
    <div>
      <div class="page-title">&#128683; Anomaly Detection</div>
      <div class="page-sub">Isolation Forest ML model detects suspicious transactions</div>
    </div>
    <div style="display:flex;align-items:center;gap:16px;">
      <div class="flagged-badge">
        <div class="flagged-label">Flagged</div>
        <div class="flagged-count" id="flaggedCount">0</div>
      </div>
      <button class="btn-detect" id="detectBtn" onclick="detectAnomalies()">
        &#128683; Detect Anomalies
      </button>
    </div>
  </div>

  <div class="anomaly-layout">
    <div class="table-card">
      <div class="table-card-header">
        <div class="table-card-title">All Transactions <span style="font-size:12px;color:#94A3B8;">(red = suspicious qty &gt; 100)</span></div>
        <div class="table-card-sub" id="tableSub">Showing all transactions. Click 'Detect Anomalies' to run AI scan.</div>
      </div>
      <div class="loading-bar" id="loadingBar"></div>
      <table class="data-table" id="txTable">
        <thead>
          <tr><th>ID</th><th>Product</th><th>Type</th><th>Qty</th><th>Date</th><th>Note</th></tr>
        </thead>
        <tbody id="txBody">
          <tr><td colspan="6" style="text-align:center;padding:30px;color:#94A3B8;">Loading transactions...</td></tr>
        </tbody>
      </table>
    </div>

    <div class="report-card">
      <div class="report-head">&#128202; AI Analysis Report</div>
      <div class="report-body" id="reportBody">
        <div class="report-empty">Click 'Detect Anomalies' to run analysis...</div>
      </div>
    </div>
  </div>
</div>

<script>
// Load transactions on page load
(async function() {
  try {
    var r = await fetch("<%= ctx %>/anomaly/transactions");
    var d = await r.json();
    renderTxTable(d.transactions || [], []);
  } catch(e) {
    document.getElementById("txBody").innerHTML =
      '<tr><td colspan="6" style="text-align:center;padding:20px;color:#94A3B8;">Could not load transactions.</td></tr>';
  }
})();

async function detectAnomalies() {
  document.getElementById("detectBtn").disabled = true;
  document.getElementById("loadingBar").style.display = "block";
  document.getElementById("tableSub").textContent = "Running Isolation Forest scan...";
  document.getElementById("reportBody").innerHTML = '<div class="report-empty">&#128161; Running AI analysis...</div>';

  try {
    var r = await fetch("<%= ctx %>/anomaly/detect", { method: "POST" });
    var d = await r.json();

    var anomalyIds = new Set((d.anomalies || []).map(function(a) { return a.id; }));
    renderTxTable(d.transactions || [], anomalyIds);
    renderReport(d.anomalies || [], d.method || "");

    document.getElementById("flaggedCount").textContent = (d.anomalies || []).length;
    document.getElementById("tableSub").textContent = "Scan complete. " + (d.anomalies || []).length + " anomalies flagged.";
  } catch(e) {
    document.getElementById("reportBody").innerHTML =
      '<div class="report-empty" style="color:#DC2626;">&#9888; Cannot reach ML service.<br><small>' + e.message + '</small><br><br>Rule-based fallback: transactions with qty &gt; 100 are flagged.</div>';
    // Fallback: rule-based
    try {
      var r2 = await fetch("<%= ctx %>/anomaly/transactions");
      var d2 = await r2.json();
      var txns = d2.transactions || [];
      var flagged = txns.filter(function(t) { return t.quantity > 100; });
      var ids = new Set(flagged.map(function(t) { return t.id; }));
      renderTxTable(txns, ids);
      document.getElementById("flaggedCount").textContent = flagged.length;
      renderReport(flagged, "Rule-based (qty > 100)");
      document.getElementById("tableSub").textContent = "Fallback scan complete. " + flagged.length + " flagged.";
    } catch(e2) {}
  } finally {
    document.getElementById("detectBtn").disabled = false;
    document.getElementById("loadingBar").style.display = "none";
  }
}

function renderTxTable(txns, anomalyIds) {
  if (!txns.length) {
    document.getElementById("txBody").innerHTML =
      '<tr><td colspan="6" style="text-align:center;padding:30px;color:#94A3B8;">No transactions found.</td></tr>';
    return;
  }
  var html = "";
  txns.forEach(function(t) {
    var isAnom = anomalyIds instanceof Set ? anomalyIds.has(t.id) : anomalyIds.indexOf(t.id) >= 0;
    var typeCls = t.type === "STOCK_IN" ? "type-in" : t.type === "STOCK_OUT" ? "type-out" : "type-adj";
    html += '<tr class="' + (isAnom ? "anomaly" : "") + '">'
         + '<td>' + t.id + '</td>'
         + '<td>' + escHtml(t.product || t.productName || "") + '</td>'
         + '<td class="' + typeCls + '">' + escHtml(t.type || "") + '</td>'
         + '<td>' + t.quantity + '</td>'
         + '<td style="font-size:12px;">' + escHtml(t.date || t.createdAt || "") + '</td>'
         + '<td style="color:#64748B;">' + escHtml(t.note || "") + '</td>'
         + '</tr>';
  });
  document.getElementById("txBody").innerHTML = html;
}

function renderReport(anomalies, method) {
  if (!anomalies.length) {
    document.getElementById("reportBody").innerHTML =
      '<div class="clean-msg">&#10003; No anomalies detected. All transactions look normal.</div>';
    return;
  }
  var html = '<div style="font-size:11px;color:#94A3B8;margin-bottom:10px;">Method: ' + escHtml(method) + '</div>';
  anomalies.forEach(function(a) {
    html += '<div class="anomaly-item">'
         + '<div class="ai-name">&#9888; ' + escHtml(a.product || a.productName || "Transaction #" + a.id) + '</div>'
         + '<div class="ai-detail">ID: ' + a.id + ' &nbsp;|&nbsp; Qty: ' + a.quantity + ' &nbsp;|&nbsp; ' + escHtml(a.type || "") + '</div>'
         + (a.note ? '<div class="ai-detail">' + escHtml(a.note) + '</div>' : '')
         + '</div>';
  });
  document.getElementById("reportBody").innerHTML = html;
}

function escHtml(s) {
  return String(s || "").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;");
}
</script>
</body>
</html>
