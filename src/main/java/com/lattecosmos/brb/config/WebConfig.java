package com.lattecosmos.brb.config;

import com.lattecosmos.brb.web.auth.OwnerAuthInterceptor;
import com.lattecosmos.brb.web.auth.ViewerAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final OwnerAuthInterceptor ownerAuth;
    private final ViewerAuthInterceptor viewerAuth;

    public WebConfig(OwnerAuthInterceptor ownerAuth, ViewerAuthInterceptor viewerAuth) {
        this.ownerAuth = ownerAuth;
        this.viewerAuth = viewerAuth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(ownerAuth).addPathPatterns("/api/owner/**");
        registry.addInterceptor(viewerAuth).addPathPatterns("/api/view/**");
    }
}
