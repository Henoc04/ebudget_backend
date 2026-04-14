package com.expertise.ebudget.payementorders.config;

import com.expertise.ebudget.common.security.constants.SecurityConstants;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignClientConfig {

    @Bean
    public RequestInterceptor requestInterceptor() {
        return template -> {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();

                // Propagate all security headers to downstream services
                propagateHeader(request, template, SecurityConstants.HEADER_AUTHORIZATION);
                propagateHeader(request, template, SecurityConstants.HEADER_USER_ID);
                propagateHeader(request, template, SecurityConstants.HEADER_USERNAME);
                propagateHeader(request, template, SecurityConstants.HEADER_USER_EMAIL);
                propagateHeader(request, template, SecurityConstants.HEADER_TENANT_ID);
                propagateHeader(request, template, SecurityConstants.HEADER_ROLES);
                propagateHeader(request, template, SecurityConstants.HEADER_ACCESSIBLE_CENTERS);
            }
        };
    }

    private void propagateHeader(HttpServletRequest request, RequestTemplate template, String headerName) {
        String headerValue = request.getHeader(headerName);
        if (headerValue != null && !headerValue.isBlank()) {
            template.header(headerName, headerValue);
        }
    }
}
