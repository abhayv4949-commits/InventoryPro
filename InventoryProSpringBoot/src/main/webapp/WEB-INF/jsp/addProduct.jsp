<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="com.inventorypro.model.Product" %>
<%
    String username = (String) session.getAttribute("username");
    if (username == null) { response.sendRedirect(request.getContextPath() + "/login"); return; }
    Product p      = (Product) request.getAttribute("product");
    boolean isEdit = (p != null && p.getId() != 0);
    String ctx     = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title><%= isEdit ? "Edit" : "Add" %> Product — InventoryPro</title>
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
        <a href="<%= ctx %>/auditlog">    &#128203; Audit Log</a>
    </div>
    <div class="user-info">
        <a href="<%= ctx %>/logout" class="btn-logout">&#9211; Logout</a>
    </div>
</div>
<div class="container">
    <div class="page-title"><%= isEdit ? "&#9999;&#65039; Edit Product" : "&#10133; Add New Product" %></div>
    <div class="page-sub"><a href="<%= ctx %>/products" style="color:#6366F1;">&larr; Back to Products</a></div>

    <div class="card" style="max-width:520px;margin-top:24px;">
        <form method="post" action="<%= ctx %>/<%= isEdit ? "editProduct" : "addProduct" %>">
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
                <label>Price (&#8377;) *</label>
                <input type="number" name="price" class="form-control" required min="0" step="0.01"
                       value="<%= isEdit ? p.getPrice() : "" %>" placeholder="0.00"/>
            </div>
            <div style="display:flex;gap:10px;">
                <button type="submit" class="btn btn-primary">
                    <%= isEdit ? "Update Product" : "Add Product" %>
                </button>
                <a href="<%= ctx %>/products" class="btn btn-edit">Cancel</a>
            </div>
        </form>
    </div>
</div>
</body>
</html>
