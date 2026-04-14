package com.expertise.ebudget.common.security.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method for automatic audit logging.
 * Methods annotated with @Auditable will have their execution logged
 * including user context, request/response data, and success/failure status.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditable {

    /**
     * The action being performed (e.g., "CREATE", "UPDATE", "DELETE", "APPROVE")
     */
    String action();

    /**
     * The resource being acted upon (e.g., "BUDGET", "CENTER", "ORDER")
     */
    String resource();

    /**
     * Whether to log request payload (default: true)
     */
    boolean logRequest() default true;

    /**
     * Whether to log response payload (default: false to avoid large responses)
     */
    boolean logResponse() default false;

    /**
     * Description of the audited operation
     */
    String description() default "";
}
