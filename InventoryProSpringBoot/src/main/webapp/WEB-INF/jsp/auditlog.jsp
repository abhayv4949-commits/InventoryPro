<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, com.inventorypro.model.AuditLog" %>
<%
    String username = (String) session.getAttribute("username");
    if (username == null) { response.sendRedirect(request.getContextPath() + "/login"); return; }
    List<AuditLog> logs = (List<AuditLog>) request.getAttribute("logs");
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title>Audit Log — InventoryPro</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css"/>
</head>
<body>
<div class="topbar">
    <a href="<%= ctx %>/products" class="brand">&#9641; InventoryPro</a>
    <div class="nav-links">
        <a href="<%= ctx %>/products">    &#128230; Products</a>
        <a href="<%= ctx %>/transactions">&#128260; Transactions</a>
        <a href="<%= ctx %>/forecast">    &#128200; AI Forecast</a>
        <a href="<%= ctx %>/anomaly">     &#128683; Anomaly</a>
        <a href="<%= ctx %>/nlp">         &#128172; NLP Query</a>
        <a href="<%= ctx %>/csvimport">   &#128196; CSV Import</a>
        <a href="<%= ctx %>/visual-audit">&#128247; Visual Audit</a>
        <a href="<%= ctx %>/auditlog" class="active">&#128203; Audit Log</a>
    </div>
    <div class="user-info">
        Welcome, <strong><%= username %></strong>
        <a href="<%= ctx %>/logout" class="btn-logout">&#9211; Logout</a>
    </div>
</div>
<div class="container">
    <div class="page-title">&#128203; Audit Log</div>
    <div class="page-sub">Complete history of all system actions</div>
    <div class="card" style="margin-top:24px;">
        <table>
            <thead>
                <tr><th>ID</th><th>User</th><th>Action</th><th>Description</th><th>Timestamp</th></tr>
            </thead>
            <tbody>
            <% if (logs != null) { for (AuditLog log : logs) {
                String action = log.getAction() != null ? log.getAction() : "";
                String bc = action.startsWith("DELETE") ? "badge-red"
                          : action.startsWith("ADD")    ? "badge-green"
                          : action.contains("LOGIN")    ? "badge-blue"
                          : "badge-orange"; %>
                <tr>
                    <td><%= log.getId() %></td>
                    <td><strong><%= log.getUsername() %></strong></td>
                    <td><span class="badge <%= bc %>"><%= action %></span></td>
                    <td><%= log.getDescription() %></td>
                    <td style="font-size:11px;color:#94A3B8;">
                        <%= log.getTimestamp() != null
                            ? log.getTimestamp().toString().replace("T"," ").substring(0,19) : "" %>
                    </td>
                </tr>
            <% } } %>
            </tbody>
        </table>
    </div>
</div>
</body>
</html>
