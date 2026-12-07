package com.leathershop.filter;

import com.leathershop.config.AppConfig;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Gắn header X-Served-By để dễ dàng kiểm chứng Load Balancing giữa các Tomcat node.
 */
@WebFilter(filterName = "InstanceHeaderFilter", urlPatterns = "/*")
public class InstanceHeaderFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String instanceId = AppConfig.getInstanceId();
        if (response instanceof HttpServletResponse httpResp) {
            httpResp.setHeader("X-Served-By", instanceId);
        }
        request.setAttribute("instanceId", instanceId);
        chain.doFilter(request, response);
    }
}
