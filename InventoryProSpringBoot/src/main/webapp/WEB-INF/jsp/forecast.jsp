<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, com.inventorypro.model.Product" %>
<%@ page isELIgnored="true" %>
<%
    String username = (String) session.getAttribute("username");
    if (username == null) { response.sendRedirect(request.getContextPath() + "/login"); return; }
    String role = (String) session.getAttribute("role");
    String ctx  = request.getContextPath();
    List<Product> products = (List<Product>) request.getAttribute("products");
    if (products == null) products = new ArrayList<>();
%>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"/>
<title>AI Forecast — InventoryPro</title>
<link rel="stylesheet" href="<%= ctx %>/css/style.css"/>
<script src="https://cdnjs.cloudflare.com/ajax/libs/Chart.js/4.4.1/chart.umd.min.js"></script>
<style>
.forecast-layout { display: grid; grid-template-columns: 380px 1fr; gap: 20px; align-items: start; }
/* Left panel */
.left-card { background: white; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); overflow: hidden; }
.left-head { padding: 14px 18px; border-bottom: 1px solid #F1F5F9;
    font-size: 14px; font-weight: 700; color: #0F172A; }
.left-body { padding: 18px; }
.form-label { font-size: 11px; font-weight: 700; color: #94A3B8; text-transform: uppercase;
    letter-spacing: .7px; margin-bottom: 7px; display: block; }
.form-select { width: 100%; padding: 10px 12px; border: 1px solid #E2E8F0; border-radius: 8px;
    font-size: 14px; color: #374151; outline: none; margin-bottom: 14px; }
.form-select:focus { border-color: #6366F1; }
.btn-row { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-bottom: 16px; }
.btn-forecast { padding: 10px; background: #6366F1; color: white; border: none;
    border-radius: 8px; font-size: 13px; font-weight: 700; cursor: pointer; }
.btn-all { padding: 10px; background: white; color: #374151; border: 1px solid #E2E8F0;
    border-radius: 8px; font-size: 13px; font-weight: 600; cursor: pointer; }
.btn-forecast:hover, .btn-all:hover { opacity: .85; }
.btn-forecast:disabled { opacity: .5; cursor: not-allowed; }
.stat-row { margin-top: 10px; }
.stat-item { margin-bottom: 14px; }
.stat-label { font-size: 11px; color: #94A3B8; font-weight: 600; text-transform: uppercase;
    letter-spacing: .6px; margin-bottom: 5px; }
.stat-bar-wrap { height: 6px; background: #F1F5F9; border-radius: 3px; overflow: hidden; }
.stat-bar-fill { height: 100%; border-radius: 3px; transition: width .6s ease; }
.stat-value { font-size: 13px; font-weight: 700; color: #0F172A; margin-top: 3px; }
.forecast-hint { font-size: 12px; color: #94A3B8; text-align: center; margin-top: 10px; }
.chart-wrap { padding: 16px; min-height: 200px; position: relative; }
.chart-placeholder { display: flex; align-items: center; justify-content: center;
    height: 180px; color: #94A3B8; font-size: 13px; }
/* Right panel - products table */
.table-card { background: white; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    overflow: hidden; }
.table-head { padding: 14px 18px; border-bottom: 1px solid #F1F5F9;
    font-size: 14px; font-weight: 700; color: #0F172A; }
.ml-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.ml-table th { padding: 10px 12px; background: #F8FAFC; color: #64748B;
    font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: .5px;
    text-align: left; border-bottom: 1px solid #F1F5F9; }
.ml-table td { padding: 10px 12px; border-bottom: 1px solid #F8FAFC; color: #374151; }
.ml-table tbody tr:hover { background: #FAFBFF; cursor: pointer; }
.ml-table tbody tr.selected-row { background: #EFF6FF; }
.loading-bar { height: 3px; background: linear-gradient(90deg,#6366F1 0%,#A5B4FC 50%,#6366F1 100%);
    background-size: 200%; animation: shimmer 1.5s infinite; display: none; }
@keyframes shimmer { 0%{background-position:200%} 100%{background-position:0%} }
.xai-box { background: #F5F3FF; border: 1px solid #DDD6FE; border-radius: 8px;
    padding: 12px 14px; margin-top: 12px; font-size: 12px; color: #374151; line-height: 1.6; }
.xai-box strong { color: #6366F1; }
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
    <a href="<%= ctx %>/forecast" class="active">&#128200; AI Forecast</a>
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
    <div class="page-title">&#128200; AI Demand Forecast</div>
    <div class="page-sub">Prophet + XGBoost hybrid forecasting via Python ML service</div>
  </div>

  <div class="forecast-layout">
    <%-- Left: Forecast panel --%>
    <div>
      <div class="left-card">
        <div class="left-head">Single Product Forecast</div>
        <div class="left-body">
          <label class="form-label">Select Product</label>
          <select class="form-select" id="productSelect">
            <option value="">-- Select a product --</option>
            <% for (Product p : products) { %>
            <option value="<%= p.getId() %>"
                    data-qty="<%= p.getQuantity() %>"
                    data-reorder="<%= p.getReorderLevel() %>"
                    data-name="<%= p.getName().replace("\"","\\\"") %>">
              <%= p.getName() %>
            </option>
            <% } %>
          </select>
          <div class="btn-row">
            <button class="btn-forecast" id="forecastBtn" onclick="runForecast()">&#128200; Forecast</button>
            <button class="btn-all" onclick="forecastAll()">&#128202; All Products</button>
          </div>

          <div class="loading-bar" id="loadingBar"></div>

          <div class="stat-row" id="statRow" style="display:none;">
            <div class="stat-item">
              <div class="stat-label">7-Day Forecast</div>
              <div class="stat-bar-wrap">
                <div class="stat-bar-fill" id="forecastBar" style="width:0%;background:#6366F1;"></div>
              </div>
              <div class="stat-value" id="forecastVal">—</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">Days of Stock Remaining</div>
              <div class="stat-bar-wrap">
                <div class="stat-bar-fill" id="daysBar" style="width:0%;background:#10B981;"></div>
              </div>
              <div class="stat-value" id="daysVal">—</div>
            </div>
            <div class="xai-box" id="xaiBox"></div>
          </div>

          <div class="chart-wrap">
            <canvas id="forecastChart" style="display:none;"></canvas>
            <div class="chart-placeholder" id="chartPlaceholder">
              Select a product and click Forecast
            </div>
          </div>
        </div>
      </div>
    </div>

    <%-- Right: Products ML table --%>
    <div class="table-card">
      <div class="table-head">Products with ML Data</div>
      <div class="loading-bar" id="loadingBar2"></div>
      <table class="ml-table">
        <thead>
          <tr>
            <th>Product</th>
            <th>Category</th>
            <th>Stock</th>
            <th>Reorder</th>
            <th>Avg Wk Sales</th>
            <th>Price</th>
          </tr>
        </thead>
        <tbody id="mlTableBody">
          <% for (Product p : products) { %>
          <tr onclick="selectFromTable('<%= p.getId() %>')" id="mlrow-<%= p.getId() %>">
            <td><strong><%= p.getName() %></strong></td>
            <td style="color:#94A3B8;"><%= p.getCategory() != null ? p.getCategory() : "—" %></td>
            <td><%= p.getQuantity() %></td>
            <td><%= p.getReorderLevel() %></td>
            <td id="avgwk-<%= p.getId() %>" style="color:#94A3B8;">0.0</td>
            <td>&#8377;<%= p.getPrice() %></td>
          </tr>
          <% } %>
        </tbody>
      </table>
    </div>
  </div>
</div>

<script>
var forecastChartInst = null;

function selectFromTable(id) {
  document.getElementById("productSelect").value = id;
  document.querySelectorAll(".ml-table tbody tr").forEach(function(r) {
    r.classList.remove("selected-row");
  });
  var row = document.getElementById("mlrow-" + id);
  if (row) row.classList.add("selected-row");
}

async function runForecast() {
  var sel = document.getElementById("productSelect");
  var id  = sel.value;
  if (!id) { alert("Please select a product."); return; }

  var productName = sel.options[sel.selectedIndex].dataset.name;
  var currentQty  = parseInt(sel.options[sel.selectedIndex].dataset.qty) || 0;

  document.getElementById("forecastBtn").disabled = true;
  document.getElementById("loadingBar").style.display = "block";
  document.getElementById("statRow").style.display = "none";
  document.getElementById("chartPlaceholder").style.display = "none";

  try {
    var r = await fetch("<%= ctx %>/forecast/product", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ productId: id })
    });
    var d = await r.json();

    if (d.error) throw new Error(d.error);

    // Update stats
    var forecast7 = d.forecast_7day || 0;
    var avgWeekly = d.avg_weekly_sales || 0;
    var daysLeft  = avgWeekly > 0 ? Math.round((currentQty / avgWeekly) * 7) : 999;

    document.getElementById("forecastVal").textContent = forecast7.toFixed(1) + " units predicted (7 days)";
    document.getElementById("daysVal").textContent = daysLeft < 999 ? daysLeft + " days remaining" : "Sufficient stock";
    document.getElementById("forecastBar").style.width = Math.min(forecast7 / Math.max(currentQty, 1) * 100, 100) + "%";
    document.getElementById("daysBar").style.width = Math.min(daysLeft / 30 * 100, 100) + "%";
    document.getElementById("daysBar").style.background = daysLeft < 7 ? "#EF4444" : daysLeft < 14 ? "#F59E0B" : "#10B981";

    // XAI explanation
    document.getElementById("xaiBox").innerHTML =
      "<strong>Product:</strong> " + escHtml(productName) + "<br>" +
      "<strong>Current Stock:</strong> " + currentQty + " units<br>" +
      "<strong>Avg Weekly Sales:</strong> " + (avgWeekly).toFixed(1) + " units<br>" +
      "<strong>Formula:</strong> Days = (" + currentQty + " / " + avgWeekly.toFixed(1) + ") × 7 = " + daysLeft + " days<br>" +
      "<strong>Models:</strong> Prophet + XGBoost<br>" +
      "<strong>Recommendation:</strong> " + (daysLeft < 7 ? "&#128683; Reorder immediately!" : daysLeft < 14 ? "&#9888; Plan reorder soon." : "&#10003; Stock level adequate.");

    // Update avg weekly in table
    document.getElementById("avgwk-" + id).textContent = avgWeekly.toFixed(1);

    // Chart
    renderForecastChart(d.dates || [], d.predicted || [], productName);
    document.getElementById("statRow").style.display = "block";

  } catch(e) {
    // Fallback: simple rule-based forecast
    var sel2 = document.getElementById("productSelect");
    var qty2 = parseInt(sel2.options[sel2.selectedIndex].dataset.qty) || 0;
    document.getElementById("forecastVal").textContent = "ML service offline — estimate only";
    document.getElementById("daysVal").textContent = qty2 > 0 ? "~" + (qty2 * 2) + " days (estimated)" : "Unknown";
    document.getElementById("forecastBar").style.width = "40%";
    document.getElementById("daysBar").style.width = "50%";
    document.getElementById("xaiBox").innerHTML =
      "<strong>Note:</strong> Python ML service unavailable.<br>" +
      "Start <code>ml_service.py</code> on port 5000 for Prophet + XGBoost forecasting.<br><br>" +
      "<strong>Fallback estimate:</strong> Based on current stock of " + qty2 + " units.";
    document.getElementById("statRow").style.display = "block";
    document.getElementById("chartPlaceholder").style.display = "flex";
    document.getElementById("chartPlaceholder").textContent = "ML service offline";
  } finally {
    document.getElementById("forecastBtn").disabled = false;
    document.getElementById("loadingBar").style.display = "none";
  }
}

async function forecastAll() {
  document.getElementById("loadingBar2").style.display = "block";
  try {
    var r = await fetch("<%= ctx %>/forecast/all");
    var d = await r.json();
    (d.results || []).forEach(function(item) {
      var cell = document.getElementById("avgwk-" + item.productId);
      if (cell) cell.textContent = (item.avg_weekly_sales || 0).toFixed(1);
    });
  } catch(e) {
    alert("ML service offline. Start ml_service.py on port 5000.");
  } finally {
    document.getElementById("loadingBar2").style.display = "none";
  }
}

function renderForecastChart(dates, predicted, name) {
  if (forecastChartInst) { forecastChartInst.destroy(); forecastChartInst = null; }
  var canvas = document.getElementById("forecastChart");
  canvas.style.display = "block";
  document.getElementById("chartPlaceholder").style.display = "none";
  forecastChartInst = new Chart(canvas.getContext("2d"), {
    type: "line",
    data: {
      labels: dates,
      datasets: [{ label: name + " Forecast", data: predicted,
        borderColor: "#6366F1", backgroundColor: "rgba(99,102,241,0.1)",
        fill: true, tension: 0.4, pointRadius: 3 }]
    },
    options: {
      responsive: true,
      plugins: { legend: { display: false } },
      scales: {
        x: { ticks: { font: { size: 10 } } },
        y: { beginAtZero: true, ticks: { font: { size: 10 } } }
      }
    }
  });
}

function escHtml(s) {
  return String(s || "").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;");
}
</script>
</body>
</html>
