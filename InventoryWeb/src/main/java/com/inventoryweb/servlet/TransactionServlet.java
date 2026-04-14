package com.inventoryweb.servlet;

import com.inventoryweb.dao.ProductDAO;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.*;
import java.io.IOException;

@WebServlet("/transactions")
public class TransactionServlet extends HttpServlet {

    private final ProductDAO dao = new ProductDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect("login"); return;
        }
        req.setAttribute("transactions", dao.getAllTransactions());
        req.setAttribute("products", dao.getAllProducts());
        req.getRequestDispatcher("/transactions.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect("login"); return;
        }
        int productId  = Integer.parseInt(req.getParameter("productId"));
        String type    = req.getParameter("type");
        int qty        = Integer.parseInt(req.getParameter("quantity"));
        String note    = req.getParameter("note");
        String user    = (String) session.getAttribute("username");

        dao.addTransaction(productId, type, qty, user, note);
        dao.logAudit(user, "TRANSACTION", type + " " + qty + " units — " + note);
        res.sendRedirect("transactions");
    }
}