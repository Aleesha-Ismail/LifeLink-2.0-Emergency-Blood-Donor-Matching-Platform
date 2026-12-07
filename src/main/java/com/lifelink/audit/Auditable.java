package com.lifelink.audit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a service method whose successful execution should be written to the
 * audit log. The entity id is taken from the returned {@code Identifiable},
 * a {@code Long} return value, or the first {@code Long} argument.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditable {
    String action();

    String entityType();
}
