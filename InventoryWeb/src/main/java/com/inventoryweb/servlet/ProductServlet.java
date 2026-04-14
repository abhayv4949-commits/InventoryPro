package com.inventoryweb.servlet;

import com.inventoryweb.dao.ProductDAO;
import com.inventoryweb.model.Product;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.*;
import java.io.IOException;

@WebServlet("/products")
public class ProductServlet extends HttpServlet {

    private final ProductDAO dao = new ProductDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect("login"); return;
        }

        String action = req.getParameter("action");

        if ("delete".equals(action)) {
            int id = Integer.parseInt(req.getParameter("id"));
            String name = dao.getById(id) != null ? dao.getById(id).getName() : "Unknown";
            dao.deleteProduct(id);
            dao.logAudit((String) session.getAttribute("username"),
                         "DELETE_PRODUCT", "Deleted product: " + name);
            res.sendRedirect("products"); return;
        }

        if ("edit".equals(action)) {
            int id = Integer.parseInt(req.getParameter("id"));
            req.setAttribute("product", dao.getById(id));
            req.getRequestDispatcher("/addProduct.jsp").forward(req, res); return;
        }

        String keyword = req.getParameter("search");
        if (keyword != null && !keyword.isBlank()) {
            req.setAttribute("products", dao.searchProducts(keyword));
            req.setAttribute("keyword", keyword);
        } else {
            req.setAttribute("products", dao.getAllProducts());
        }

        req.getRequestDispatcher("/products.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect("login"); return;
        }

        String action = req.getParameter("action");
        Product p = new Product();
        if (!"add".equals(action)) p.setId(Integer.parseInt(req.getParameter("id")));
        p.setName(req.getParameter("name"));
        p.setCategory(req.getParameter("category"));
        p.setQuantity(Integer.parseInt(req.getParameter("quantity")));
        p.setPrice(Double.parseDouble(req.getParameter("price")));
        p.setReorderLevel(Integer.parseInt(req.getParameter("reorderLevel")));

        String username = (String) session.getAttribute("username");

        if ("add".equals(action)) {
            dao.addProduct(p);
            dao.logAudit(username, "ADD_PRODUCT", "Added: " + p.getName());
        } else {
            dao.updateProduct(p);
            dao.logAudit(username, "UPDATE_PRODUCT", "Updated: " + p.getName());
        }

        res.sendRedirect("products");
    }
}