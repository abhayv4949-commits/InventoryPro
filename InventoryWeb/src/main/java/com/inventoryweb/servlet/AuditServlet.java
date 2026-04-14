package com.inventoryweb.servlet;

import com.inventoryweb.dao.ProductDAO;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.*;
import java.io.IOException;

@WebServlet("/auditlog")
public class AuditServlet extends HttpServlet {

    private final ProductDAO dao = new ProductDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect("login"); return;
        }
        req.setAttribute("logs", dao.getAllAuditLogs());
        req.getRequestDispatcher("/auditlog.jsp").forward(req, res);
    }
}