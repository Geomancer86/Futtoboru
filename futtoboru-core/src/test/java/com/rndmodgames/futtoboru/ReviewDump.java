package com.rndmodgames.futtoboru;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * V-DUMP (FUT-07): marks a review dump (a report written under target/, not a check). It is tagged "long", so the fast,
 * slow and soak tiers never run it (pom test.excludedGroups; only -Plong on Jenkins/Toshiba or -Dtest=Name by hand),
 * and it is bounded: {@link ReviewDumpExtension} fails it after {@link #minutes()} minutes (override for every dump with
 * {@code -Dfuttoboru.dump.minutes=N}). Every class named *ReviewTest / *DumpTest must carry it (ReviewDumpGuardTest).
 */
@Documented
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Tag("long")
@ExtendWith(ReviewDumpExtension.class)
public @interface ReviewDump {

    /** Run limit of the whole class (the whole class) in minutes. */
    int minutes() default 60;
}
