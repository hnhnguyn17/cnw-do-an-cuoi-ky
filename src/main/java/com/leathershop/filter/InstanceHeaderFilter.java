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
@WebFilter("/*")
public class InstanceHeaderFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (response instanceof HttpServletResponse httpResp) {
            httpResp.setHeader("X-Served-By", AppConfig.getInstanceId());
        }
        request.setAttribute("instanceId", AppConfig.getInstanceId());
        chain.doFilter(request, response);
    }
}
