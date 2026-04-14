<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title>InventoryPro ? Login</title>
    <link rel="stylesheet" href="css/style.css"/>
</head>
<body>
<div class="login-bg">
    <div class="login-card">
        <div class="login-logo">?</div>
        <h1 class="login-title">InventoryPro</h1>
        <p class="login-sub">AI-Enhanced Inventory Management</p>

        <%-- This will now actually show the error --%>
        <% String error = (String) request.getAttribute("error");
           if (error != null) { %>
            <div class="alert alert-error"><%= error %></div>
        <% } %>

        <form method="post" action="login">
            <div class="form-group">
                <label>Username</label>
                <input type="text" name="username" class="form-control"
                       placeholder="Enter username" required/>
            </div>
            <div class="form-group">
                <label>Password</label>
                <input type="password" name="password" class="form-control"
                       placeholder="Enter password" required/>
            </div>
            <button type="submit" class="login-btn">Sign In ?</button>
        </form>
        <div class="login-hint">
            <span class="hint-pill">admin / admin123</span>
            <span class="hint-pill">staff / staff123</span>
        </div>
    </div>
</div>
</body>
</html>