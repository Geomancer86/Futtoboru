package com.rndmodgames.futtoboru;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;

/**
 * Run limit of a {@link ReviewDump} class (JUnit 5.4 has no @Timeout): a watchdog starts before the class's
 * BeforeAll methods and interrupts the running thread when the bound is up; the class then fails in AfterAll if it
 * ran past the bound (a dump that ignores interrupts still fails, it just ends late).
 */
public class ReviewDumpExtension implements BeforeAllCallback, AfterAllCallback {

    private static final Namespace NS = Namespace.create(ReviewDumpExtension.class);

    @Override
    public void beforeAll(ExtensionContext ext) {
        Thread worker = Thread.currentThread();
        long minutes = boundMinutes(ext.getRequiredTestClass());
        Thread dog = new Thread(() -> {
            try {
                Thread.sleep(minutes * 60_000L);
                worker.interrupt();
            } catch (InterruptedException done) {
                // finished in time
            }
        }, "review-dump-watchdog");
        dog.setDaemon(true);
        dog.start();
        ext.getStore(NS).put("dog", dog);
        ext.getStore(NS).put("start", System.nanoTime());
    }

    @Override
    public void afterAll(ExtensionContext ext) {
        Thread dog = ext.getStore(NS).remove("dog", Thread.class);
        if (dog != null) {
            dog.interrupt();
        }
        Long start = ext.getStore(NS).remove("start", Long.class);
        if (start == null) {
            return;
        }
        long minutes = boundMinutes(ext.getRequiredTestClass());
        long took = (System.nanoTime() - start) / 60_000_000_000L;
        if (took >= minutes) {
            throw new AssertionError(ext.getRequiredTestClass().getSimpleName() + " ran " + took
                    + " min, over its review-dump bound of " + minutes
                    + " min (@ReviewDump(minutes=..) or -Dfuttoboru.dump.minutes)");
        }
    }

    static long boundMinutes(Class<?> cls) {
        String p = System.getProperty("futtoboru.dump.minutes");
        if (p != null && !p.isBlank()) {
            return Long.parseLong(p.trim());
        }
        ReviewDump a = cls.getAnnotation(ReviewDump.class);
        return a == null ? 60 : a.minutes();
    }
}
