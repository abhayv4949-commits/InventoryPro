<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page isELIgnored="true" %>
<%
    String username = (String) session.getAttribute("username");
    String role     = (String) session.getAttribute("role");
    if (username == null) { response.sendRedirect(request.getContextPath() + "/login"); return; }
    if (!"ADMIN".equals(role)) { response.sendRedirect(request.getContextPath() + "/products"); return; }
    String ctx = request.getContextPath();
    String importMsg = (String) request.getAttribute("importMsg");
    String importErr = (String) request.getAttribute("importErr");
%>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"/>
<title>CSV Import — InventoryPro</title>
<link rel="stylesheet" href="<%= ctx %>/css/style.css"/>
<style>
.import-card { background: white; border-radius: 14px; box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    overflow: hidden; max-width: 960px; }
.drop-zone { border: 2px dashed #C7D2FE; border-radius: 12px; padding: 48px 32px;
    text-align: center; cursor: pointer; transition: border-color .2s, background .2s;
    margin: 20px; background: #FAFAFF; }
.drop-zone:hover, .drop-zone.dragover { border-color: #6366F1; background: #EEF2FF; }
.drop-icon { font-size: 48px; margin-bottom: 12px; }
.drop-title { font-size: 16px; font-weight: 600; color: #374151; margin-bottom: 6px; }
.drop-sub   { font-size: 13px; color: #94A3B8; margin-bottom: 18px; }
.btn-choose { padding: 10px 22px; background: #6366F1; color: white; border: none;
    border-radius: 8px; font-size: 14px; font-weight: 600; cursor: pointer; }
.btn-choose:hover { opacity: .85; }
.file-status { display: flex; justify-content: space-between; align-items: center;
    padding: 8px 20px; font-size: 13px; color: #64748B; border-top: 1px solid #F1F5F9; }
.import-actions { padding: 12px 20px 16px; display: flex; justify-content: flex-end;
    align-items: center; gap: 12px; border-top: 1px solid #F1F5F9; }
.record-count { font-size: 13px; color: #94A3B8; }
.record-count strong { color: #6366F1; }
.btn-import { padding: 10px 28px; background: #10B981; color: white; border: none;
    border-radius: 8px; font-size: 14px; font-weight: 700; cursor: pointer; }
.btn-import:hover { opacity: .85; }
.btn-import:disabled { opacity: .4; cursor: not-allowed; }
/* Preview table */
.preview-section { padding: 0 20px 20px; }
.preview-title { font-size: 14px; font-weight: 700; color: #0F172A; margin-bottom: 10px;
    padding-top: 14px; border-top: 1px solid #F1F5F9; }
.preview-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.preview-table th { padding: 9px 12px; background: #F8FAFC; color: #64748B;
    font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: .6px;
    text-align: left; border-bottom: 1px solid #F1F5F9; }
.preview-table td { padding: 9px 12px; border-bottom: 1px solid #F8FAFC; color: #374151; }
.preview-empty { text-align: center; padding: 30px; color: #94A3B8; font-size: 13px; }
/* Alerts */
.alert { padding: 12px 18px; border-radius: 8px; margin-bottom: 16px; font-size: 13px; font-weight: 600; }
.alert-success { background: #DCFCE7; color: #15803D; }
.alert-error   { background: #FEF2F2; color: #DC2626; }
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
    <a href="<%= ctx %>/anomaly">&#128683; Anomaly</a>
    <a href="<%= ctx %>/csvimport" class="active">&#128196; CSV Import</a>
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
    <div class="page-title">&#128196; CSV Import</div>
    <div class="page-sub">Upload a CSV file to bulk-import products</div>
  </div>

  <% if (importMsg != null) { %>
  <div class="alert alert-success">&#10003; <%= importMsg %></div>
  <% } %>
  <% if (importErr != null) { %>
  <div class="alert alert-error">&#9888; <%= importErr %></div>
  <% } %>

  <div class="import-card">
    <%-- Drop zone --%>
    <div class="drop-zone" id="dropZone" onclick="document.getElementById('csvFile').click()"
         ondragover="event.preventDefault();this.classList.add('dragover')"
         ondragleave="this.classList.remove('dragover')"
         ondrop="handleDrop(event)">
      <div class="drop-icon">&#128196;</div>
      <div class="drop-title">Select a CSV file to preview and import</div>
      <div class="drop-sub">Required columns: <strong>name</strong>, <strong>quantity</strong> &nbsp;—&nbsp;
           Optional: category, price, reorder_level</div>
      <button class="btn-choose" type="button">&#128196; Choose File</button>
      <input type="file" id="csvFile" accept=".csv" style="display:none;" onchange="handleFile(this.files[0])"/>
    </div>

    <%-- Status bar --%>
    <div class="file-status">
      <span id="fileStatus">No file loaded</span>
      <span class="record-count">Records to import: <strong id="recordCount">0</strong></span>
    </div>

    <%-- Import button --%>
    <div class="import-actions">
      <form method="post" action="<%= ctx %>/csvimport" enctype="multipart/form-data" id="importForm">
        <input type="file" name="csvFile" id="hiddenFile" style="display:none;" accept=".csv"/>
        <button type="submit" class="btn-import" id="importBtn" disabled onclick="prepareImport(event)">
          &#8593; Import to Database
        </button>
      </form>
    </div>

    <%-- Preview table --%>
    <div class="preview-section">
      <div class="preview-title">Preview</div>
      <table class="preview-table">
        <thead>
          <tr>
            <th>Name</th><th>Category</th><th>Quantity</th><th>Price</th><th>Reorder</th>
          </tr>
        </thead>
        <tbody id="previewBody">
          <tr><td colspan="5" class="preview-empty">Choose a CSV file to preview</td></tr>
        </tbody>
      </table>
    </div>
  </div>
</div>

<script>
var parsedRows = [];
var selectedFile = null;

function handleDrop(event) {
  event.preventDefault();
  document.getElementById("dropZone").classList.remove("dragover");
  var files = event.dataTransfer.files;
  if (files.length > 0) handleFile(files[0]);
}

function handleFile(file) {
  if (!file || !file.name.endsWith(".csv")) {
    alert("Please select a .csv file.");
    return;
  }
  selectedFile = file;
  document.getElementById("fileStatus").textContent = file.name + " (" + (file.size / 1024).toFixed(1) + " KB)";

  var reader = new FileReader();
  reader.onload = function(e) {
    parseCSV(e.target.result);
  };
  reader.readAsText(file);
}

function parseCSV(text) {
  var lines = text.trim().split("\n");
  if (lines.length < 2) { alert("CSV must have a header row and at least one data row."); return; }

  var headers = lines[0].split(",").map(function(h) { return h.trim().replace(/^"|"$/g,"").toLowerCase(); });
  var nameIdx     = headers.indexOf("name");
  var qtyIdx      = headers.indexOf("quantity");
  var catIdx      = headers.indexOf("category");
  var priceIdx    = headers.indexOf("price");
  var reorderIdx  = headers.indexOf("reorder_level");

  if (nameIdx < 0 || qtyIdx < 0) {
    alert("CSV must have 'name' and 'quantity' columns.");
    return;
  }

  parsedRows = [];
  for (var i = 1; i < lines.length; i++) {
    if (!lines[i].trim()) continue;
    var cols = splitCSVLine(lines[i]);
    var row = {
      name:    (cols[nameIdx]    || "").trim().replace(/^"|"$/g,""),
      quantity: parseInt((cols[qtyIdx] || "0").replace(/^"|"$/g,"")) || 0,
      category: catIdx >= 0    ? (cols[catIdx]    || "").trim().replace(/^"|"$/g,"") : "",
      price:    priceIdx >= 0  ? parseFloat((cols[priceIdx] || "0").replace(/^"|"$/g,"")) || 0 : 0,
      reorder:  reorderIdx >= 0? parseInt((cols[reorderIdx] || "10").replace(/^"|"$/g,"")) || 10 : 10
    };
    if (row.name) parsedRows.push(row);
  }

  renderPreview(parsedRows);
  document.getElementById("recordCount").textContent = parsedRows.length;
  document.getElementById("importBtn").disabled = parsedRows.length === 0;
}

function splitCSVLine(line) {
  var result = [], cur = "", inQ = false;
  for (var i = 0; i < line.length; i++) {
    var c = line[i];
    if (c === '"') { inQ = !inQ; }
    else if (c === ',' && !inQ) { result.push(cur); cur = ""; }
    else { cur += c; }
  }
  result.push(cur);
  return result;
}

function renderPreview(rows) {
  if (!rows.length) {
    document.getElementById("previewBody").innerHTML =
      '<tr><td colspan="5" class="preview-empty">No valid rows found.</td></tr>';
    return;
  }
  var max = Math.min(rows.length, 50);
  var html = "";
  for (var i = 0; i < max; i++) {
    var r = rows[i];
    html += '<tr>'
         + '<td><strong>' + escHtml(r.name) + '</strong></td>'
         + '<td style="color:#94A3B8;">' + escHtml(r.category || "—") + '</td>'
         + '<td>' + r.quantity + '</td>'
         + '<td>' + (r.price ? '&#8377;' + r.price.toFixed(2) : "—") + '</td>'
         + '<td>' + r.reorder + '</td>'
         + '</tr>';
  }
  if (rows.length > 50) {
    html += '<tr><td colspan="5" style="text-align:center;color:#94A3B8;padding:8px;font-size:12px;">'
         + '... and ' + (rows.length - 50) + ' more rows</td></tr>';
  }
  document.getElementById("previewBody").innerHTML = html;
}

function prepareImport(event) {
  if (!selectedFile || parsedRows.length === 0) {
    event.preventDefault();
    alert("Please select a CSV file with valid data first.");
    return;
  }
  if (!confirm("Import " + parsedRows.length + " products into the database?")) {
    event.preventDefault();
    return;
  }
  // Transfer file to the form's hidden input
  var dt = new DataTransfer();
  dt.items.add(selectedFile);
  document.getElementById("hiddenFile").files = dt.files;
}

function escHtml(s) {
  return String(s || "").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;");
}
</script>
</body>
</html>
