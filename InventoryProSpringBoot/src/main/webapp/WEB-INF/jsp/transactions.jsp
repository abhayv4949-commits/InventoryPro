<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, com.inventorypro.model.*" %>
<%
    String username = (String) session.getAttribute("username");
    String role     = (String) session.getAttribute("role");
    if (username == null) { response.sendRedirect(request.getContextPath() + "/login"); return; }
    List<Transaction> transactions = (List<Transaction>) request.getAttribute("transactions");
    List<Product>     products     = (List<Product>)     request.getAttribute("products");
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title>Transactions — InventoryPro</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css"/>
</head>
<body>
<div class="topbar">
    <a href="<%= ctx %>/products" class="brand">&#9641; InventoryPro</a>
    <div class="nav-links">
        <a href="<%= ctx %>/products">    &#128230; Products</a>
        <a href="<%= ctx %>/transactions" class="active">&#128260; Transactions</a>
        <a href="<%= ctx %>/forecast">    &#128200; AI Forecast</a>
        <a href="<%= ctx %>/anomaly">     &#128683; Anomaly</a>
        <a href="<%= ctx %>/nlp">         &#128172; NLP Query</a>
        <a href="<%= ctx %>/csvimport">   &#128196; CSV Import</a>
        <a href="<%= ctx %>/visual-audit">&#128247; Visual Audit</a>
        <a href="<%= ctx %>/auditlog">    &#128203; Audit Log</a>
    </div>
    <div class="user-info">
        Welcome, <strong><%= username %></strong>
        &nbsp;|&nbsp;<span style="color:#6366F1;"><%= role %></span>
        <a href="<%= ctx %>/logout" class="btn-logout">&#9211; Logout</a>
    </div>
</div>
<div class="container">
    <div class="page-title">&#128260; Stock Transactions</div>
    <div class="page-sub">Record stock IN / OUT movements</div>

    <% if ("ADMIN".equals(role)) { %>
    <div class="card" style="max-width:600px;margin-top:24px;margin-bottom:24px;">
        <div class="card-title">&#10133; New Transaction</div>
        <form method="post" action="<%= ctx %>/transactions">
            <div class="form-row">
                <div class="form-group">
                    <label>Product *</label>
                    <select name="productId" class="form-control" required>
                        <option value="">-- Select Product --</option>
                        <% if (products != null) { for (Product p : products) { %>
                            <option value="<%= p.getId() %>"><%= p.getName() %></option>
                        <% } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label>Type *</label>
                    <select name="type" class="form-control" required>
                        <option value="IN">&#128229; Stock IN</option>
                        <option value="OUT">&#128228; Stock OUT</option>
                    </select>
                </div>
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label>Quantity *</label>
                    <input type="number" name="quantity" class="form-control" required min="1" placeholder="0"/>
                </div>
                <div class="form-group">
                    <label>Note</label>
                    <input type="text" name="note" class="form-control" placeholder="Optional note"/>
                </div>
            </div>
            <button type="submit" class="btn btn-primary">Record Transaction</button>
        </form>
    </div>
    <% } %>

    <div class="card">
        <div class="card-title">Recent Transactions</div>
        <table>
            <thead>
                <tr>
                    <th>ID</th><th>Product</th><th>Type</th>
                    <th>Qty</th><th>By</th><th>Note</th><th>Date</th>
                </tr>
            </thead>
            <tbody>
            <% if (transactions != null) { for (Transaction t : transactions) { %>
                <tr>
                    <td><%= t.getId() %></td>
                    <td><strong><%
                        String pName = "—";
                        if (products != null) {
                            for (Product p : products) {
                                if (p.getId() == t.getProductId()) { pName = p.getName(); break; }
                            }
                        }
                        out.print(pName);
                    %></strong></td>
                    <td>
                        <span class="badge <%= "IN".equals(t.getType()) ? "badge-green" : "badge-red" %>">
                            <%= t.getType() %>
                        </span>
                    </td>
                    <td><%= t.getQuantity() %></td>
                    <td><%= t.getPerformedBy() %></td>
                    <td><%= t.getNote() != null ? t.getNote() : "" %></td>
                    <td style="font-size:11px;color:#94A3B8;">
                        <%= t.getCreatedAt() != null ? t.getCreatedAt().toString().replace("T"," ").substring(0,19) : "" %>
                    </td>
                </tr>
            <% } } %>
            </tbody>
        </table>
    </div>
</div>
</body>
</html>
