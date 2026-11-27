package dev.esorder.util;

import dev.esorder.ESOrderPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

public final class SchedulerUtil {

    private static final boolean FOLIA;

    static {
        boolean folia;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            folia = true;
        } catch (ClassNotFoundException e) {
            folia = false;
        }
        FOLIA = folia;
    }

    private SchedulerUtil() {}

    public static boolean isFolia() { return FOLIA; }

    public static void runAsync(Runnable task) {
        if (FOLIA) {
            try {
                Object asyncScheduler = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);
                Method runNow = asyncScheduler.getClass().getMethod("runNow",
                        Class.forName("org.bukkit.plugin.Plugin"),
                        Class.forName("java.util.function.Consumer"));
                runNow.invoke(asyncScheduler, ESOrderPlugin.getInstance(),
                        (java.util.function.Consumer<Object>) t -> task.run());
            } catch (Exception e) {
                Bukkit.getScheduler().runTaskAsynchronously(ESOrderPlugin.getInstance(), task);
            }
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(ESOrderPlugin.getInstance(), task);
        }
    }

    public static void runSync(Runnable task) {
        if (FOLIA) {
            try {
                Object regionScheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
                Method run = regionScheduler.getClass().getMethod("run",
                        Class.forName("org.bukkit.plugin.Plugin"),
                        Class.forName("java.util.function.Consumer"));
                run.invoke(regionScheduler, ESOrderPlugin.getInstance(),
                        (java.util.function.Consumer<Object>) t -> task.run());
            } catch (Exception e) {
                Bukkit.getScheduler().runTask(ESOrderPlugin.getInstance(), task);
            }
        } else {
            Bukkit.getScheduler().runTask(ESOrderPlugin.getInstance(), task);
        }
    }

    public static void runSyncDelayed(Runnable task, long delayTicks) {
        if (FOLIA) {
            try {
                Object regionScheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
                Method runDelayed = null;
                for (Method m : regionScheduler.getClass().getMethods()) {
                    if (m.getName().equals("runDelayed") && m.getParameterCount() == 3) {
                        runDelayed = m;
                        break;
                    }
                }
                if (runDelayed != null) {
                    runDelayed.invoke(regionScheduler, ESOrderPlugin.getInstance(),
                            (java.util.function.Consumer<Object>) t -> task.run(), delayTicks);
                } else {
                    Bukkit.getScheduler().runTaskLater(ESOrderPlugin.getInstance(), task, delayTicks);
                }
            } catch (Exception e) {
                Bukkit.getScheduler().runTaskLater(ESOrderPlugin.getInstance(), task, delayTicks);
            }
        } else {
            Bukkit.getScheduler().runTaskLater(ESOrderPlugin.getInstance(), task, delayTicks);
        }
    }

    public static void runSyncDelayedForEntity(Entity entity, Runnable task, long delayTicks) {
        if (FOLIA) {
            try {
                Object entityScheduler = entity.getClass().getMethod("getScheduler").invoke(entity);
                Method runDelayed = null;
                for (Method m : entityScheduler.getClass().getMethods()) {
                    if (m.getName().equals("runDelayed") && m.getParameterCount() == 4) {
                        runDelayed = m;
                        break;
                    }
                }
                if (runDelayed != null) {
                    runDelayed.invoke(entityScheduler, ESOrderPlugin.getInstance(),
                            (java.util.function.Consumer<Object>) t -> task.run(), null, delayTicks);
                } else {
                    Bukkit.getScheduler().runTaskLater(ESOrderPlugin.getInstance(), task, delayTicks);
                }
            } catch (Exception e) {
                Bukkit.getScheduler().runTaskLater(ESOrderPlugin.getInstance(), task, delayTicks);
            }
        } else {
            Bukkit.getScheduler().runTaskLater(ESOrderPlugin.getInstance(), task, delayTicks);
        }
    }

    public static void runTimerAsync(Runnable task, long delayTicks, long periodTicks) {
        if (FOLIA) {
            try {
                Object asyncScheduler = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);
                Method runAtFixedRate = null;
                for (Method m : asyncScheduler.getClass().getMethods()) {
                    if (m.getName().equals("runAtFixedRate") && m.getParameterCount() == 4) {
                        runAtFixedRate = m;
                        break;
                    }
                }
                if (runAtFixedRate != null) {
                    runAtFixedRate.invoke(asyncScheduler, ESOrderPlugin.getInstance(),
                            (java.util.function.Consumer<Object>) t -> task.run(),
                            delayTicks * 50L, periodTicks * 50L, TimeUnit.MILLISECONDS);
                } else {
                    Bukkit.getScheduler().runTaskTimerAsynchronously(ESOrderPlugin.getInstance(), task, delayTicks, periodTicks);
                }
            } catch (Exception e) {
                Bukkit.getScheduler().runTaskTimerAsynchronously(ESOrderPlugin.getInstance(), task, delayTicks, periodTicks);
            }
        } else {
            Bukkit.getScheduler().runTaskTimerAsynchronously(ESOrderPlugin.getInstance(), task, delayTicks, periodTicks);
        }
    }
}
