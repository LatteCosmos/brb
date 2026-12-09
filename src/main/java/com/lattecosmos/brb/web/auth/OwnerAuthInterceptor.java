package com.lattecosmos.brb.web.auth;

import com.lattecosmos.brb.config.Secrets;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/** Guards /api/owner/** — only requests with "Authorization: Bearer &lt;owner token&gt;" get through. */
@Component
public class OwnerAuthInterceptor implements HandlerInterceptor {

    private static final String PREFIX = "Bearer ";

    private final Secrets secrets;

    public OwnerAuthInterceptor(Secrets secrets) {
        this.secrets = secrets;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String header = request.getHeader("Authorization");
        String token = (header != null && header.startsWith(PREFIX)) ? header.substring(PREFIX.length()).trim() : null;
        if (secrets.isOwner(token)) {
            return true;
        }
        Unauthorized.write(response, "Owner token missing or wrong");
        return false;
    }
}
