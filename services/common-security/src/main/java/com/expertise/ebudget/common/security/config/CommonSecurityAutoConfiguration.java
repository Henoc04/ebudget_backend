package com.expertise.ebudget.common.security.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * Auto-configuration for common security components.
 * This configuration is automatically picked up by Spring Boot's auto-configuration mechanism.
 */
@AutoConfiguration
@ComponentScan(basePackages = "com.expertise.ebudget.common.security")
public class CommonSecurityAutoConfiguration {
}
