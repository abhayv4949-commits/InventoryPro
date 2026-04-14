package com.inventorypro.servlet;

import com.inventorypro.service.ProductService;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import java.io.IOException;

/**
 * SERVLET — Transactions (running inside Spring Boot embedded Tomcat)
 * URL: /servlet/transactions
 */
@WebServlet("/servlet/transactions")
public class TransactionServlet extends HttpServlet {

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

        req.setAttribute("transactions", service.getAllTransactions());
        req.setAttribute("products",     service.getAllProducts());
        req.getRequestDispatcher("/WEB-INF/jsp/transactions.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect(req.getContextPath() + "/servlet/login"); return;
        }

        int    productId = Integer.parseInt(req.getParameter("productId"));
        String type      = req.getParameter("type");
        int    qty       = Integer.parseInt(req.getParameter("quantity"));
        String note      = req.getParameter("note");
        String user      = (String) session.getAttribute("username");

        service.addTransaction(productId, type, qty, user, note);
        service.logAudit(user, "TRANSACTION", type + " " + qty + " units via servlet — " + note);

        res.sendRedirect(req.getContextPath() + "/servlet/transactions");
    }
}
