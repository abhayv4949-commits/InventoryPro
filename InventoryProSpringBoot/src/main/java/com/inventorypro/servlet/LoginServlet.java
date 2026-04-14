package com.inventorypro.servlet;

import com.inventorypro.service.ProductService;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import java.io.IOException;

/**
 * SERVLET (Session Management Demo)
 *
 * This is a traditional Jakarta Servlet running INSIDE Spring Boot's embedded Tomcat.
 * @WebServlet is scanned by @ServletComponentScan in InventoryProApplication.
 *
 * URL: /servlet/login
 *
 * Demonstrates:
 *   - HttpSession creation and attribute storage
 *   - Servlet lifecycle (init, doGet, doPost, destroy)
 *   - Accessing Spring beans (ProductService) from a plain Servlet
 *     via WebApplicationContextUtils
 */
@WebServlet("/servlet/login")
public class LoginServlet extends HttpServlet {

    // We get ProductService from Spring context (not @Autowired — servlets aren't Spring beans)
    private ProductService service;

    @Override
    public void init() throws ServletException {
        // Fetch Spring application context and get the service bean
        WebApplicationContext ctx =
            WebApplicationContextUtils.getRequiredWebApplicationContext(getServletContext());
        service = ctx.getBean(ProductService.class);
        System.out.println("[LoginServlet] Initialized — running inside embedded Tomcat");
    }

    /** GET /servlet/login → show login form JSP */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, res);
    }

    /**
     * POST /servlet/login → validate credentials → create HttpSession
     *
     * Session Management:
     *   req.getSession()               → creates a new session (or returns existing)
     *   session.setAttribute(key, val) → stores data server-side
     *   session.setMaxInactiveInterval → sets timeout (seconds)
     *   session.invalidate()           → destroys session on logout
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        String username = req.getParameter("username");
        String password = req.getParameter("password");

        var userOpt = service.validateUser(username, password);

        if (userOpt.isPresent()) {
            // ── Session Management ─────────────────────────────
            HttpSession session = req.getSession(true);        // create new session
            session.setAttribute("username", username);
            session.setAttribute("role",     userOpt.get().getRole());
            session.setMaxInactiveInterval(30 * 60);           // 30-minute timeout
            // ───────────────────────────────────────────────────

            service.logAudit(username, "SERVLET_LOGIN", "Logged in via LoginServlet");
            res.sendRedirect(req.getContextPath() + "/servlet/products");
        } else {
            req.setAttribute("error", "Invalid username or password!");
            req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, res);
        }
    }

    @Override
    public void destroy() {
        System.out.println("[LoginServlet] Destroyed");
    }
}
