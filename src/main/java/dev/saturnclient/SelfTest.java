package dev.saturnclient;

import dev.saturnclient.systems.modules.Module;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Headless self-test, enabled with -Dsaturn.selftest=1. After the client starts it enables and
 * disables every module on the render thread, then ticks each enabled module once, logging
 * SELFTEST OK/FAIL per module. Used to verify the 1.21.11 port without a GPU.
 */
public final class SelfTest {
    private static final Logger LOG = LoggerFactory.getLogger("saturnclient-selftest");

    private SelfTest() {
    }

    public static boolean active() {
        return Boolean.getBoolean("saturn.selftest") || "1".equals(System.getenv("SATURN_SELFTEST"));
    }

    public static void register() {
        ClientLifecycleEvents.CLIENT_STARTED.register(SelfTest::run);
    }

    private static void run(Minecraft client) {
        client.execute(() -> {
            int ok = 0, fail = 0;
            for (Module module : SaturnClient.MODULES.modules()) {
                String result;
                try {
                    module.setEnabled(true);
                    module.setEnabled(false);
                    result = "OK toggle";
                    ok++;
                } catch (Throwable t) {
                    result = "FAIL toggle: " + t;
                    fail++;
                }
                LOG.info("SELFTEST module={} result={}", module.name(), result);
            }
            for (Module module : SaturnClient.MODULES.modules()) {
                String result;
                try {
                    module.setEnabled(true);
                    module.tick(client);
                    module.tickInput(client);
                    module.setEnabled(false);
                    result = "OK tick";
                    ok++;
                } catch (Throwable t) {
                    try {
                        module.setEnabled(false);
                    } catch (Throwable ignored) {
                    }
                    result = "FAIL tick: " + t;
                    fail++;
                }
                LOG.info("SELFTEST-TICK module={} result={}", module.name(), result);
            }
            LOG.info("SELFTEST-DONE ok={} fail={}", ok, fail);
        });
    }
}
