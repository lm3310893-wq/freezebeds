package de.freezebeds;

/** Schätzt die Server-TPS: Der Server schickt regelmäßig seine Weltzeit (in Ticks). */
public final class Tps {
    private static long lastWorldTime = -1;
    private static long lastNanos;
    private static double tps = -1;

    public static void onWorldTime(long worldTime) {
        long now = System.nanoTime();
        if (lastWorldTime >= 0) {
            long ticks = worldTime - lastWorldTime;
            double seconds = (now - lastNanos) / 1e9;
            // Sprünge durch Befehle oder Weltwechsel ignorieren
            if (ticks > 0 && ticks <= 100 && seconds > 0.05) {
                double sample = Math.min(20.0, ticks / seconds);
                tps = tps < 0 ? sample : tps * 0.7 + sample * 0.3;
            }
        }
        lastWorldTime = worldTime;
        lastNanos = now;
    }

    public static double get() {
        return tps;
    }

    public static void reset() {
        lastWorldTime = -1;
        tps = -1;
    }
}
