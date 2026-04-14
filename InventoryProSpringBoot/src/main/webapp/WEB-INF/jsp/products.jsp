<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, com.inventorypro.model.Product" %>
<%
    String username = (String) session.getAttribute("username");
    String role     = (String) session.getAttribute("role");
    if (username == null) { response.sendRedirect(request.getContextPath() + "/login"); return; }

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
    String keyword = (String) request.getAttribute("keyword");
    if (keyword == null) keyword = "";
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title>Products — InventoryPro</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css"/>
</head>
<body>

<div class="topbar">
    <a href="<%= ctx %>/products" class="brand">&#9641; InventoryPro</a>
    <div class="nav-links">
        <a href="<%= ctx %>/products"     class="active">&#128230; Products</a>
        <a href="<%= ctx %>/transactions">&#128260; Transactions</a>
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
    <div class="page-title">&#128230; Product Inventory</div>
    <div class="page-sub">Spring MVC + Hibernate (JPA)</div>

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
                &#8377;<%= String.format("%,.0f", totalValue) %>
            </div>
            <div class="kpi-sub">Total stock value</div>
            <div class="kpi-bar" style="background:#059669;"></div>
        </div>
        <div class="kpi-card">
            <div class="kpi-label">Access Level</div>
            <div class="kpi-value" style="font-size:24px;color:#6366F1;"><%= role %></div>
            <div class="kpi-sub">Logged in as <%= username %></div>
            <div class="kpi-bar" style="background:#6366F1;"></div>
        </div>
    </div>

    <div class="search-bar">
        <form method="get" action="<%= ctx %>/products" style="display:flex;gap:8px;">
            <input type="text" name="search"
                   placeholder="&#128269; Search by name or category..."
                   value="<%= keyword %>"/>
            <button type="submit" class="btn btn-primary">Search</button>
            <% if (!keyword.isEmpty()) { %>
                <a href="<%= ctx %>/products" class="btn btn-edit">Clear</a>
            <% } %>
        </form>
        <% if ("ADMIN".equals(role)) { %>
            <a href="<%= ctx %>/addProduct" class="btn btn-primary" style="margin-left:auto;">+ Add Product</a>
        <% } %>
    </div>

    <div class="card">
        <table>
            <thead>
                <tr>
                    <th>ID</th><th>Product Name</th><th>Category</th>
                    <th>Stock</th><th>Price (&#8377;)</th><th>Reorder Level</th>
                    <th>Status</th>
                    <% if ("ADMIN".equals(role)) { %><th>Actions</th><% } %>
                </tr>
            </thead>
            <tbody>
            <% if (products != null) {
                for (Product p : products) { %>
                <tr class="<%= p.isLowStock() ? "low-stock" : "" %>">
                    <td><%= p.getId() %></td>
                    <td><strong><%= p.getName() %></strong></td>
                    <td><%= p.getCategory() %></td>
                    <td><%= p.getQuantity() %></td>
                    <td>&#8377;<%= String.format("%,.2f", p.getPrice()) %></td>
                    <td><%= p.getReorderLevel() %></td>
                    <td>
                        <% if (p.isLowStock()) { %>
                            <span class="badge badge-red">&#9888; Low Stock</span>
                        <% } else { %>
                            <span class="badge badge-green">&#10003; OK</span>
                        <% } %>
                    </td>
                    <% if ("ADMIN".equals(role)) { %>
                    <td>
                        <a href="<%= ctx %>/editProduct?id=<%= p.getId() %>" class="btn btn-edit btn-sm">Edit</a>
                        &nbsp;
                        <form method="post" action="<%= ctx %>/deleteProduct" style="display:inline;">
                            <input type="hidden" name="id" value="<%= p.getId() %>"/>
                            <button type="submit" class="btn btn-danger btn-sm"
                                    onclick="return confirm('Delete <%= p.getName() %>?')">Delete</button>
                        </form>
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
