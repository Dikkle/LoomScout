package com.devotedtex.crm.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class SecurityConfig implements WebMvcConfigurer, HandlerInterceptor {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws java.io.IOException {
        String host = request.getServerName();
        String origin = request.getHeader("Origin");
        String fetchSite = request.getHeader("Sec-Fetch-Site");
        boolean localHost = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
        boolean sameOrigin = origin == null || origin.equals("http://" + request.getHeader("Host"));
        boolean localNavigation = fetchSite == null || fetchSite.equals("same-origin") || fetchSite.equals("none");
        if (localHost && sameOrigin && localNavigation) {
            return true;
        }
        response.sendError(HttpServletResponse.SC_FORBIDDEN, "LoomScout only accepts local requests.");
        return false;
    }
}
