package com.inventorypro.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/**
 * SERVLET — Logout (Session Invalidation Demo)
 *
 * URL: /servlet/logout
 *
 * Demonstrates HttpSession invalidation:
 *   session.invalidate() destroys the session and all stored attributes.
 *   The browser's JSESSIONID cookie becomes invalid after this.
 */
@WebServlet("/servlet/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        HttpSession session = req.getSession(false);  // false = don't create new if none
        if (session != null) {
            System.out.println("[LogoutServlet] Invalidating session for: "
                    + session.getAttribute("username"));
            session.invalidate();   // ← destroys the HttpSession
        }

        // Redirect to Spring Security login (clears SS context too)
        res.sendRedirect(req.getContextPath() + "/login?logout=true");
    }
}
