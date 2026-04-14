package com.inventorypro.servlet;

import com.inventorypro.service.ProductService;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import java.io.IOException;

/**
 * SERVLET — Audit Log (running inside Spring Boot embedded Tomcat)
 * URL: /servlet/auditlog
 */
@WebServlet("/servlet/auditlog")
public class AuditServlet extends HttpServlet {

    private ProductService service;

    @Override
    public void init() throws ServletException {
        WebApplicationContext ctx =
            WebApplicationContextUtils.getRequiredWebApplicationContext(getServletContext());
        service = ctx.getBean(ProductService.class);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect(req.getContextPath() + "/servlet/login"); return;
        }

        req.setAttribute("logs", service.getAllAuditLogs());
        req.getRequestDispatcher("/WEB-INF/jsp/auditlog.jsp").forward(req, res);
    }
}
