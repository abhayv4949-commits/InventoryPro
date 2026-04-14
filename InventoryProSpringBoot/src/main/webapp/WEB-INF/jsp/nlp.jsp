<%@ page contentType="text/html;charset=UTF-8" %>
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
<title>NLP Query — InventoryPro</title>
<link rel="stylesheet" href="<%= ctx %>/css/style.css"/>
<style>
.nlp-layout { display: grid; grid-template-columns: 1fr 260px; gap: 20px; }
.search-bar { display: flex; gap: 10px; margin-bottom: 20px; }
.search-bar input { flex: 1; padding: 14px 18px; border: 2px solid #E2E8F0; border-radius: 10px;
    font-size: 15px; color: #374151; outline: none; transition: border-color .2s; }
.search-bar input:focus { border-color: #6366F1; }
.btn-ask { padding: 14px 28px; background: #6366F1; color: white; border: none;
    border-radius: 10px; font-size: 14px; font-weight: 700; cursor: pointer;
    white-space: nowrap; transition: opacity .15s; }
.btn-ask:hover { opacity: .88; }
.btn-ask:disabled { opacity: .5; cursor: not-allowed; }
.results-card { background: white; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    overflow: hidden; min-height: 400px; }
.results-header { padding: 14px 18px; border-bottom: 1px solid #F1F5F9;
    display: flex; justify-content: space-between; align-items: center; }
.results-title { font-size: 14px; font-weight: 700; color: #0F172A; }
.results-sub   { font-size: 12px; color: #94A3B8; }
.results-body { padding: 0; min-height: 300px; }
.loading-bar { height: 3px; background: linear-gradient(90deg, #6366F1 0%, #A5B4FC 50%, #6366F1 100%);
    background-size: 200%; animation: shimmer 1.5s infinite; display: none; }
@keyframes shimmer { 0%{background-position:200%} 100%{background-position:0%} }
.result-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.result-table th { padding: 10px 14px; background: #F8FAFC; color: #64748B;
    font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: .6px;
    text-align: left; border-bottom: 1px solid #F1F5F9; }
.result-table td { padding: 10px 14px; border-bottom: 1px solid #F8FAFC; color: #374151; }
.result-table tbody tr:hover { background: #FAFBFF; }
.empty-msg { text-align: center; padding: 60px 20px; color: #94A3B8; font-size: 14px; }
.sql-section { padding: 14px 18px; border-top: 1px solid #F1F5F9; }
.sql-label { font-size: 11px; font-weight: 700; color: #94A3B8; text-transform: uppercase;
    letter-spacing: .8px; margin-bottom: 8px; }
.sql-box { background: #F8FAFC; border: 1px solid #E2E8F0; border-radius: 8px;
    padding: 10px 14px; font-family: monospace; font-size: 12px; color: #374151;
    min-height: 40px; word-break: break-all; }
/* Examples panel */
.examples-card { background: white; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    overflow: hidden; }
.examples-head { padding: 12px 16px; font-size: 11px; font-weight: 700; color: #64748B;
    text-transform: uppercase; letter-spacing: 1px; border-bottom: 1px solid #F1F5F9; }
.examples-sub  { padding: 8px 16px 4px; font-size: 11px; color: #94A3B8; }
.example-item { padding: 10px 16px; font-size: 13px; color: #374151; cursor: pointer;
    border-bottom: 1px solid #F8FAFC; transition: background .15s; }
.example-item:hover { background: #F5F3FF; color: #6366F1; }
.example-item:last-child { border-bottom: none; }
.error-msg { padding: 20px; color: #DC2626; font-size: 13px; }
.offline-note { font-size: 11px; color: #94A3B8; padding: 8px 16px 12px; }
</style>
</head>
<body>
<div class="topbar">
  <a href="<%= ctx %>/products" class="brand">&#9641; InventoryPro</a>
  <div class="nav-links">
    <a href="<%= ctx %>/products">&#128230; Products</a>
    <a href="<%= ctx %>/transactions">&#128260; Transactions</a>
    <a href="<%= ctx %>/auditlog">&#128203; Audit Log</a>
    <a href="<%= ctx %>/nlp" class="active">&#128172; NLP Query</a>
    <a href="<%= ctx %>/forecast">&#128200; AI Forecast</a>
    <a href="<%= ctx %>/anomaly">&#128683; Anomaly</a>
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
  <div style="margin-bottom:18px;">
    <div class="page-title">&#128172; Natural Language Query</div>
    <div class="page-sub">Ask questions in plain English — powered by Ollama AI</div>
  </div>

  <div class="search-bar">
    <input type="text" id="nlpInput" placeholder="e.g. Show all low stock products..."
           onkeydown="if(event.key==='Enter') askAI()"/>
    <button class="btn-ask" id="askBtn" onclick="askAI()">&#128269; Ask AI</button>
  </div>

  <div class="nlp-layout">
    <div>
      <div class="results-card">
        <div class="results-header">
          <div class="results-title">Results <span class="results-sub" id="resultsSub">Enter a question above</span></div>
          <span id="rowCount" style="font-size:12px;color:#94A3B8;"></span>
        </div>
        <div class="loading-bar" id="loadingBar"></div>
        <div class="results-body" id="resultsBody">
          <div class="empty-msg">Results will appear here</div>
        </div>
        <div class="sql-section">
          <div class="sql-label">Generated SQL:</div>
          <div class="sql-box" id="sqlBox"></div>
        </div>
      </div>
    </div>

    <div class="examples-card">
      <div class="examples-head">&#128161; Example Questions</div>
      <div class="examples-sub">Click to use:</div>
      <div class="example-item" onclick="setQ('Show all low stock products')">Show all low stock products</div>
      <div class="example-item" onclick="setQ('Show all electronics products')">Show all electronics products</div>
      <div class="example-item" onclick="setQ('Products with price greater than 1000')">Products with price greater than 1000</div>
      <div class="example-item" onclick="setQ('Show last 10 transactions')">Show last 10 transactions</div>
      <div class="example-item" onclick="setQ('Count products by category')">Count products by category</div>
      <div class="example-item" onclick="setQ('Show products with quantity less than reorder level')">Show products with quantity less than reorder level</div>
      <div class="example-item" onclick="setQ('Total inventory value by category')">Total inventory value by category</div>
      <div class="example-item" onclick="setQ('Show all STOCK_OUT transactions')">Show all STOCK_OUT transactions</div>
      <div class="offline-note">&#9432; Requires Ollama running</div>
    </div>
  </div>
</div>

<script>
function setQ(q) {
  document.getElementById("nlpInput").value = q;
  askAI();
}

async function askAI() {
  var question = document.getElementById("nlpInput").value.trim();
  if (!question) return;

  document.getElementById("loadingBar").style.display = "block";
  document.getElementById("askBtn").disabled = true;
  document.getElementById("resultsSub").textContent = "Thinking...";
  document.getElementById("resultsBody").innerHTML = '<div class="empty-msg">&#128161; Generating SQL...</div>';
  document.getElementById("sqlBox").textContent = "";
  document.getElementById("rowCount").textContent = "";

  try {
    var resp = await fetch("<%= ctx %>/nlp/query", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ question: question })
    });
    var data = await resp.json();

    document.getElementById("sqlBox").textContent = data.sql || "";

    if (data.error) {
      document.getElementById("resultsBody").innerHTML =
        '<div class="error-msg">&#9888; ' + escHtml(data.error) + '</div>';
      document.getElementById("resultsSub").textContent = "Error";
    } else if (!data.rows || data.rows.length === 0) {
      document.getElementById("resultsBody").innerHTML =
        '<div class="empty-msg">No results found.</div>';
      document.getElementById("resultsSub").textContent = "0 results";
    } else {
      renderTable(data.columns, data.rows);
      document.getElementById("resultsSub").textContent = "";
      document.getElementById("rowCount").textContent = data.rows.length + " row" + (data.rows.length !== 1 ? "s" : "");
    }
  } catch(e) {
    document.getElementById("resultsBody").innerHTML =
      '<div class="error-msg">&#9888; Cannot reach server. Is Ollama running on port 11434?<br><small>' + e.message + '</small></div>';
    document.getElementById("resultsSub").textContent = "Connection error";
  } finally {
    document.getElementById("loadingBar").style.display = "none";
    document.getElementById("askBtn").disabled = false;
  }
}

function renderTable(cols, rows) {
  var html = '<table class="result-table"><thead><tr>';
  cols.forEach(function(c) { html += '<th>' + escHtml(c) + '</th>'; });
  html += '</tr></thead><tbody>';
  rows.forEach(function(row) {
    html += '<tr>';
    cols.forEach(function(c) {
      var v = row[c];
      html += '<td>' + (v !== null && v !== undefined ? escHtml(String(v)) : '<span style="color:#94A3B8;">NULL</span>') + '</td>';
    });
    html += '</tr>';
  });
  html += '</tbody></table>';
  document.getElementById("resultsBody").innerHTML = html;
}

function escHtml(s) {
  return String(s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;");
}
</script>
</body>
</html>
