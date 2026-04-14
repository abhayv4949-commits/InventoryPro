<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, com.inventoryweb.model.Product" %>
<%
    if (session.getAttribute("username") == null) {
        response.sendRedirect("login"); return;
    }
    String username = (String) session.getAttribute("username");
    String role     = (String) session.getAttribute("role");
    List<Product> products = (List<Product>) request.getAttribute("products");
    int total = products != null ? products.size() : 0;
    int lowStock = 0;
    double totalValue = 0;
    if (products != null) {
        for (Product p : products) {
            if (p.isLowStock()) lowStock++;
            totalValue += p.getPrice() * p.getQuantity();
        }
    }
    String keyword = request.getParameter("search") != null ? request.getParameter("search") : "";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title>Products — InventoryPro</title>
    <link rel="stylesheet" href="css/style.css"/>
</head>
<body>

<!-- TOPBAR -->
<div class="topbar">
    <a href="products" class="brand">⬡ InventoryPro</a>
    <div class="nav-links">
        <a href="products" class="active">📦 Products</a>
        <a href="transactions">🔄 Transactions</a>
        <a href="auditlog">📋 Audit Log</a>
    </div>
    <div class="user-info">
        Welcome, <span><%= username %></span>
        &nbsp;|&nbsp; <span style="color:#6366F1;"><%= role %></span>
        <a href="logout" class="btn-logout">⏻ Logout</a>
    </div>
</div>

<div class="container">
    <div class="page-title">📦 Product Inventory</div>
    <div class="page-sub">Manage your product catalog</div>

    <!-- KPI Cards -->
    <div class="kpi-row">
        <div class="kpi-card">
            <div class="kpi-label">Total Products</div>
            <div class="kpi-value"><%= total %></div>
            <div class="kpi-sub">Products in system</div>
            <div class="kpi-bar" style="background:#6366F1;"></div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Low Stock Alerts</div>
            <div class="kpi-value" style="color:#EF4444;"><%= lowStock %></div>
            <div class="kpi-sub">Needs reorder</div>
            <div class="kpi-bar" style="background:#EF4444;"></div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Inventory Value</div>
            <div class="kpi-value" style="color:#059669;font-size:24px;">
                ₹<%= String.format("%,.0f", totalValue) %>
            </div>
            <div class="kpi-sub">Total stock value</div>
            <div class="kpi-bar" style="background:#059669;"></div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Status</div>
            <div class="kpi-value" style="font-size:24px;color:#6366F1;"><%= role %></div>
            <div class="kpi-sub">Access level</div>
            <div class="kpi-bar" style="background:#6366F1;"></div>
        </div>
    </div>

    <!-- Search + Add -->
    <div class="search-bar">
        <form method="get" action="products" style="display:flex;gap:8px;">
            <input type="text" name="search" placeholder="🔍 Search by name or category..."
                   value="<%= keyword %>"/>
            <button type="submit" class="btn btn-primary">Search</button>
            <% if (!keyword.isEmpty()) { %>
                <a href="products" class="btn btn-edit">Clear</a>
            <% } %>
        </form>
        <% if ("ADMIN".equals(role)) { %>
            <a href="addProduct.jsp" class="btn btn-primary" style="margin-left:auto;">+ Add Product</a>
        <% } %>
    </div>

    <!-- Table -->
    <div class="card">
        <table>
            <thead>
                <tr>
                    <th>ID</th>
                    <th>Product Name</th>
                    <th>Category</th>
                    <th>Stock</th>
                    <th>Price (₹)</th>
                    <th>Reorder Level</th>
                    <th>Status</th>
                    <% if ("ADMIN".equals(role)) { %><th>Actions</th><% } %>
                </tr>
            </thead>
            <tbody>
            <% if (products != null) {
                for (Product p : products) {
                    String rowClass = p.isLowStock() ? "low-stock" : ""; %>
                <tr class="<%= rowClass %>">
                    <td><%= p.getId() %></td>
                    <td><strong><%= p.getName() %></strong></td>
                    <td><%= p.getCategory() %></td>
                    <td><%= p.getQuantity() %></td>
                    <td>₹<%= String.format("%,.2f", p.getPrice()) %></td>
                    <td><%= p.getReorderLevel() %></td>
                    <td>
                        <% if (p.isLowStock()) { %>
                            <span class="badge badge-red">⚠ Low Stock</span>
                        <% } else { %>
                            <span class="badge badge-green">✓ OK</span>
                        <% } %>
                    </td>
                    <% if ("ADMIN".equals(role)) { %>
                    <td>
                        <a href="products?action=edit&id=<%= p.getId() %>"
                           class="btn btn-edit btn-sm">Edit</a>
                        &nbsp;
                        <a href="products?action=delete&id=<%= p.getId() %>"
                           class="btn btn-danger btn-sm"
                           onclick="return confirm('Delete <%= p.getName() %>?')">Delete</a>
                    </td>
                    <% } %>
                </tr>
            <% } } %>
            </tbody>
        </table>
    </div>
</div>
</body>
</html>