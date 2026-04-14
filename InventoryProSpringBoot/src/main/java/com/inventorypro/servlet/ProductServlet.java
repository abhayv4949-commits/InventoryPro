package com.inventorypro.servlet;

import com.inventorypro.model.Product;
import com.inventorypro.service.ProductService;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import java.io.IOException;

/**
 * SERVLET — Product CRUD (running inside Spring Boot embedded Tomcat)
 *
 * URL: /servlet/products
 *
 * Demonstrates full servlet lifecycle with session-based authentication.
 * Uses Spring's ProductService (fetched via WebApplicationContextUtils).
 */
@WebServlet("/servlet/products")
public class ProductServlet extends HttpServlet {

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

        // ── Session check ──────────────────────────────────
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect(req.getContextPath() + "/servlet/login");
            return;
        }

        String action = req.getParameter("action");

        if ("delete".equals(action)) {
            int    id   = Integer.parseInt(req.getParameter("id"));
            String name = service.getProductById(id).map(Product::getName).orElse("Unknown");
            service.deleteProduct(id);
            service.logAudit((String) session.getAttribute("username"),
                    "DELETE_PRODUCT", "Deleted via servlet: " + name);
            res.sendRedirect(req.getContextPath() + "/servlet/products");
            return;
        }

        if ("edit".equals(action)) {
            int id = Integer.parseInt(req.getParameter("id"));
            req.setAttribute("product", service.getProductById(id).orElse(null));
            req.getRequestDispatcher("/WEB-INF/jsp/addProduct.jsp").forward(req, res);
            return;
        }

        String keyword = req.getParameter("search");
        if (keyword != null && !keyword.isBlank()) {
            req.setAttribute("products", service.searchProducts(keyword));
            req.setAttribute("keyword",  keyword);
        } else {
            req.setAttribute("products", service.getAllProducts());
            req.setAttribute("keyword",  "");
        }

        req.getRequestDispatcher("/WEB-INF/jsp/products.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            res.sendRedirect(req.getContextPath() + "/servlet/login");
            return;
        }

        String action = req.getParameter("action");
        Product p     = new Product();

        if (!"add".equals(action)) p.setId(Integer.parseInt(req.getParameter("id")));
        p.setName(req.getParameter("name"));
        p.setCategory(req.getParameter("category"));
        p.setQuantity(Integer.parseInt(req.getParameter("quantity")));
        p.setPrice(Double.parseDouble(req.getParameter("price")));
        p.setReorderLevel(Integer.parseInt(req.getParameter("reorderLevel")));

        String username = (String) session.getAttribute("username");

        service.saveProduct(p);
        service.logAudit(username,
                "add".equals(action) ? "ADD_PRODUCT" : "UPDATE_PRODUCT",
                ("add".equals(action) ? "Added via servlet: " : "Updated via servlet: ") + p.getName());

        res.sendRedirect(req.getContextPath() + "/servlet/products");
    }
}
