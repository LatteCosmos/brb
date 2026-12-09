package com.lattecosmos.brb.web.auth;

import com.lattecosmos.brb.config.Secrets;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * Guards /api/view/** — the key comes from the shared link (?k=...).
 * A query parameter is used because the browser's EventSource (SSE) can't send custom headers.
 */
@Component
public class ViewerAuthInterceptor implements HandlerInterceptor {

    private final Secrets secrets;

    public ViewerAuthInterceptor(Secrets secrets) {
        this.secrets = secrets;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String key = request.getParameter("k");
        if (key == null) {
            key = request.getHeader("X-Viewer-Key");
        }
        if (secrets.isViewer(key)) {
            return true;
        }
        Unauthorized.write(response, "This link isn't valid");
        return false;
    }
}
