package com.innov8labs.retailiq.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MerchantTenantWebConfiguration implements WebMvcConfigurer {
    private final MerchantTenantInterceptor merchantTenantInterceptor;

    public MerchantTenantWebConfiguration(MerchantTenantInterceptor merchantTenantInterceptor) {
        this.merchantTenantInterceptor = merchantTenantInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(merchantTenantInterceptor)
                .addPathPatterns("/api/v1/merchants/**");
    }
}
