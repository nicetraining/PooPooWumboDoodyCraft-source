package com.fartypoopy.sexmod.gametest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Minecraft 1.21.5 dropped the {@code @GameTest} annotation for registered test functions and test instances; the mod
 * keeps the annotation on its tests and {@link GameTestRegistration} registers them from it.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {
    String template() default "empty";

    int timeoutTicks() default 100;

    /** Tests of one batch run together; each batch gets an environment of its own, so batches run apart. */
    String batch() default "default";
}
