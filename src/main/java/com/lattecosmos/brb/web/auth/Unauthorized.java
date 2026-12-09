package com.lattecosmos.brb.web.auth;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

final class Unauthorized {

    private Unauthorized() {
    }

    static void write(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
