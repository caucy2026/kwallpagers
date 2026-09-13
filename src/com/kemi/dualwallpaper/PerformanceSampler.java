package com.kemi.dualwallpaper;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Debug;
import android.os.Process;
import android.os.SystemClock;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.Locale;

/** Event-driven /proc sampler. Call only from UI events or an existing draw pass. */
final class PerformanceSampler {
    static final class Sample {
        final long elapsedRealtimeMs;
        final float totalCpuPercent;
        final float[] coreCpuPercent;
        final float appCpuPercent;
        final long sampleIntervalMs;
        final long totalMemoryKb;
        final long availableMemoryKb;
        final int appPssKb;
        final long appRssKb;
        final long javaHeapKb;
        final long nativeHeapKb;

        Sample(long elapsedRealtimeMs, float totalCpuPercent, float[] coreCpuPercent,
               float appCpuPercent, long sampleIntervalMs,
               long totalMemoryKb, long availableMemoryKb, int appPssKb, long appRssKb,
               long javaHeapKb, long nativeHeapKb) {
            this.elapsedRealtimeMs = elapsedRealtimeMs;
            this.totalCpuPercent = totalCpuPercent;
            this.coreCpuPercent = coreCpuPercent;
            this.appCpuPercent = appCpuPercent;
            this.sampleIntervalMs = sampleIntervalMs;
            this.totalMemoryKb = totalMemoryKb;
            this.availableMemoryKb = availableMemoryKb;
            this.appPssKb = appPssKb;
            this.appRssKb = appRssKb;
            this.javaHeapKb = javaHeapKb;
            this.nativeHeapKb = nativeHeapKb;
        }
    }

    private static final int CPU_COUNT = 8;
    private static final long MIN_SAMPLE_INTERVAL_MS = 1000L;
    private final ActivityManager activityManager;
    private CpuTimes previousCpuTimes;
    private long previousProcessTicks = -1L;
    private long previousSampleMs;
    private Sample latest;

    PerformanceSampler(Context context) {
        activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
    }

    Sample sampleFromExistingDraw() {
        long now = SystemClock.elapsedRealtime();
        if (latest != null && now - previousSampleMs < MIN_SAMPLE_INTERVAL_MS) return latest;
        return sample(now);
    }

    Sample sampleNow() {
        return sample(SystemClock.elapsedRealtime());
    }

    Sample latest() { return latest; }

    private Sample sample(long now) {
        CpuTimes current = readCpuTimes();
        float total = Float.NaN;
        float appCpu = Float.NaN;
        long interval = previousSampleMs == 0L ? 0L : now - previousSampleMs;
        float[] cores = new float[CPU_COUNT];
        for (int i = 0; i < cores.length; i++) cores[i] = Float.NaN;
        if (current != null && previousCpuTimes != null) {
            total = usage(previousCpuTimes.total[0], previousCpuTimes.total[1],
                    current.total[0], current.total[1]);
            for (int i = 0; i < CPU_COUNT; i++) {
                cores[i] = usage(previousCpuTimes.cores[i][0], previousCpuTimes.cores[i][1],
                        current.cores[i][0], current.cores[i][1]);
            }
        }
        long processTicks = readProcessTicks();
        if (current != null && previousCpuTimes != null && previousProcessTicks >= 0L) {
            long systemDelta = current.total[0] - previousCpuTimes.total[0];
            if (systemDelta > 0L) {
                appCpu = 100f * CPU_COUNT * (processTicks - previousProcessTicks) / systemDelta;
                appCpu = Math.max(0f, appCpu);
            }
        }
        if (current != null) previousCpuTimes = current;
        previousProcessTicks = processTicks;

        ActivityManager.MemoryInfo systemMemory = new ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(systemMemory);
        Debug.MemoryInfo[] processMemory = activityManager.getProcessMemoryInfo(
                new int[] { Process.myPid() });
        Debug.MemoryInfo appMemory = processMemory.length == 0 ? null : processMemory[0];
        int pss = appMemory == null ? 0 : appMemory.getTotalPss();
        long rss = readStatusKb("VmRSS:");
        long javaHeap = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024L;
        long nativeHeap = Debug.getNativeHeapAllocatedSize() / 1024L;
        latest = new Sample(now, total, cores, appCpu, interval, systemMemory.totalMem / 1024L,
                systemMemory.availMem / 1024L, pss, rss, javaHeap, nativeHeap);
        previousSampleMs = now;
        return latest;
    }

    private static float usage(long previousTotal, long previousIdle, long total, long idle) {
        long totalDelta = total - previousTotal;
        long idleDelta = idle - previousIdle;
        if (totalDelta <= 0L) return Float.NaN;
        float percent = 100f * (totalDelta - idleDelta) / totalDelta;
        return Math.max(0f, Math.min(100f, percent));
    }

    private static CpuTimes readCpuTimes() {
        CpuTimes result = new CpuTimes();
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/stat"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("cpu ")) parseCpuLine(line, result.total);
                else if (line.matches("cpu[0-7]\\s+.*")) {
                    int index = line.charAt(3) - '0';
                    parseCpuLine(line, result.cores[index]);
                } else if (line.startsWith("intr ")) break;
            }
            return result;
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    private static void parseCpuLine(String line, long[] output) {
        String[] values = line.trim().split("\\s+");
        long total = 0L;
        long idle = 0L;
        for (int i = 1; i < values.length; i++) {
            long value = Long.parseLong(values[i]);
            total += value;
            if (i == 4 || i == 5) idle += value;
        }
        output[0] = total;
        output[1] = idle;
    }

    private static long readStatusKb(String field) {
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/self/status"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith(field)) continue;
                String digits = line.substring(field.length()).replaceAll("[^0-9]", "");
                return digits.isEmpty() ? 0L : Long.parseLong(digits);
            }
        } catch (IOException | RuntimeException ignored) { }
        return 0L;
    }

    private static long readProcessTicks() {
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/self/stat"))) {
            String line = reader.readLine();
            int commandEnd = line == null ? -1 : line.lastIndexOf(") ");
            if (commandEnd < 0) return 0L;
            String[] values = line.substring(commandEnd + 2).split("\\s+");
            return Long.parseLong(values[11]) + Long.parseLong(values[12]);
        } catch (IOException | RuntimeException ignored) {
            return 0L;
        }
    }

    static String percent(float value) {
        return Float.isNaN(value) ? "--" : String.format(Locale.US, "%.1f%%", value);
    }

    static String gib(long kb) {
        return String.format(Locale.US, "%.2f GB", kb / 1048576f);
    }

    private static final class CpuTimes {
        final long[] total = new long[2];
        final long[][] cores = new long[CPU_COUNT][2];
    }
}
