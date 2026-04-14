<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*" %>
<%
    if (session.getAttribute("username") == null) {
        response.sendRedirect("login"); return;
    }
    String username = (String) session.getAttribute("username");
    List<Map<String, String>> logs =
        (List<Map<String, String>>) request.getAttribute("logs");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title>Audit Log — InventoryPro</title>
    <link rel="stylesheet" href="css/style.css"/>
</head>
<body>

<div class="topbar">
    <a href="products" class="brand">⬡ InventoryPro</a>
    <div class="nav-links">
        <a href="products">📦 Products</a>
        <a href="transactions">🔄 Transactions</a>
        <a href="auditlog" class="active">📋 Audit Log</a>
    </div>
    <div class="user-info">
        Welcome, <span><%= username %></span>
        <a href="logout" class="btn-logout">⏻ Logout</a>
    </div>
</div>

<div class="container">
    <div class="page-title">📋 Audit Log</div>
    <div class="page-sub">Complete history of all system actions</div>

    <div class="card" style="margin-top:24px;">
        <table>
            <thead>
                <tr>
                    <th>ID</th><th>User</th><th>Action</th>
                    <th>Description</th><th>Timestamp</th>
                </tr>
            </thead>
            <tbody>
            <% if (logs != null) { for (Map<String,String> log : logs) {
                String action = log.get("action") != null ? log.get("action") : "";
                String badgeClass = action.startsWith("DELETE") ? "badge-red"
                                  : action.startsWith("ADD")    ? "badge-green"
                                  : action.equals("LOGIN")      ? "badge-blue"
                                  : "badge-orange"; %>
                <tr>
                    <td><%= log.get("id") %></td>
                    <td><strong><%= log.get("username") %></strong></td>
                    <td><span class="badge <%= badgeClass %>"><%= action %></span></td>
                    <td><%= log.get("description") %></td>
                    <td style="font-size:11px;color:#94A3B8;"><%= log.get("timestamp") %></td>
                </tr>
            <% } } %>
            </tbody>
        </table>
    </div>
</div>
</body>
</html>
