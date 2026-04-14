<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="com.inventoryweb.model.Product" %>
<%
    if (session.getAttribute("username") == null) {
        response.sendRedirect("login"); return;
    }
    Product p   = (Product) request.getAttribute("product");
    boolean isEdit = (p != null);
    String action  = isEdit ? "update" : "add";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title><%= isEdit ? "Edit" : "Add" %> Product — InventoryPro</title>
    <link rel="stylesheet" href="css/style.css"/>
</head>
<body>

<div class="topbar">
    <a href="products" class="brand">⬡ InventoryPro</a>
    <div class="nav-links">
        <a href="products">📦 Products</a>
        <a href="transactions">🔄 Transactions</a>
        <a href="auditlog">📋 Audit Log</a>
    </div>
    <div class="user-info">
        <a href="logout" class="btn-logout">⏻ Logout</a>
    </div>
</div>

<div class="container">
    <div class="page-title"><%= isEdit ? "✏️ Edit Product" : "➕ Add New Product" %></div>
    <div class="page-sub"><a href="products" style="color:#6366F1;">← Back to Products</a></div>

    <div class="card" style="max-width:520px;margin-top:24px;">
        <form method="post" action="products">
            <input type="hidden" name="action" value="<%= action %>"/>
            <% if (isEdit) { %>
                <input type="hidden" name="id" value="<%= p.getId() %>"/>
            <% } %>

            <div class="form-group">
                <label>Product Name *</label>
                <input type="text" name="name" class="form-control" required
                       value="<%= isEdit ? p.getName() : "" %>" placeholder="Enter product name"/>
            </div>

            <div class="form-group">
                <label>Category</label>
                <input type="text" name="category" class="form-control"
                       value="<%= isEdit ? p.getCategory() : "" %>" placeholder="e.g. Electronics"/>
            </div>

            <div class="form-row">
                <div class="form-group">
                    <label>Quantity *</label>
                    <input type="number" name="quantity" class="form-control" required min="0"
                           value="<%= isEdit ? p.getQuantity() : "" %>" placeholder="0"/>
                </div>
                <div class="form-group">
                    <label>Reorder Level *</label>
                    <input type="number" name="reorderLevel" class="form-control" required min="0"
                           value="<%= isEdit ? p.getReorderLevel() : "10" %>" placeholder="10"/>
                </div>
            </div>

            <div class="form-group">
                <label>Price (₹) *</label>
                <input type="number" name="price" class="form-control" required
                       min="0" step="0.01"
                       value="<%= isEdit ? p.getPrice() : "" %>" placeholder="0.00"/>
            </div>

            <div style="display:flex;gap:10px;">
                <button type="submit" class="btn btn-primary">
                    <%= isEdit ? "Update Product" : "Add Product" %>
                </button>
                <a href="products" class="btn btn-edit">Cancel</a>
            </div>
        </form>
    </div>
</div>
</body>
</html>