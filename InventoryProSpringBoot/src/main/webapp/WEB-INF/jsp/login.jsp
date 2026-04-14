<%@ page contentType="text/html;charset=UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"/>
    <title>InventoryPro — Login</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css"/>
</head>
<body>
<div class="login-bg">
    <div class="login-card">
        <div class="login-logo">&#9649;</div>
        <h1 class="login-title">InventoryPro</h1>
        <p class="login-sub">Spring Boot + Hibernate Inventory System</p>

        <% String error = (String) request.getAttribute("error"); %>
        <% if (error != null) { %>
            <div class="alert alert-error"><%= error %></div>
        <% } %>

        <% String msg = (String) request.getAttribute("message"); %>
        <% if (msg != null) { %>
            <div class="alert alert-success"><%= msg %></div>
        <% } %>

        <form method="post" action="${pageContext.request.contextPath}/doLogin">
            <div class="form-group">
                <label>Username</label>
                <input type="text" name="username" class="form-control"
                       placeholder="Enter username" required autofocus/>
            </div>
            <div class="form-group">
                <label>Password</label>
                <input type="password" name="password" class="form-control"
                       placeholder="Enter password" required/>
            </div>
            <button type="submit" class="login-btn">Sign In &#10148;</button>
        </form>

        <div class="login-hint">
            <span class="hint-pill">admin / admin123</span>
            <span class="hint-pill">staff / staff123</span>
        </div>
    </div>
</div>
</body>
</html>
