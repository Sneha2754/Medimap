package com.medimap.web;

import java.lang.annotation.*;

/** Requires a valid Bearer token; optionally restricts access to the listed roles. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auth {
    String[] roles() default {};
}
