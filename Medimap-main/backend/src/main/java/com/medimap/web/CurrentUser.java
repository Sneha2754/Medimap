package com.medimap.web;

import java.lang.annotation.*;

/** Injects the authenticated {@link com.medimap.model.User} (use together with {@link Auth}). */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUser {
}
