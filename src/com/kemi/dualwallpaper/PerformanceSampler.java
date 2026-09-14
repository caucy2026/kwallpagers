package com.kemi.dualwallpaper;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Debug;
import android.os.Process;
import android.os.SystemClock;
import android.system.Os;
import android.system.OsConstants;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Event-driven /proc sampler. Call only from UI events or an existing draw pass. */
final class PerformanceSampler {
    static final class AppUsage {
        final String name;
        final float cpuPercent;
        final long rssKb;
        AppUsage(String name,float cpuPercent,long rssKb) {
            this.name=name; this.cpuPercent=cpuPercent; this.rssKb=rssKb;
        }
    }
    static final class Sample {
        final long elapsedRealtimeMs;
        final float totalCpuPercent;
        final float[] coreCpuPercent;
        final long[] coreMaxFrequencyKhz;
        final float appCpuPercent;
        final long sampleIntervalMs;
        final long totalMemoryKb;
        final long availableMemoryKb;
        final int appPssKb;
        final long appRssKb;
        final long javaHeapKb;
        final long nativeHeapKb;
        final AppUsage[] apps;

        Sample(long elapsedRealtimeMs, float totalCpuPercent, float[] coreCpuPercent,
               long[] coreMaxFrequencyKhz,
               float appCpuPercent, long sampleIntervalMs,
               long totalMemoryKb, long availableMemoryKb, int appPssKb, long appRssKb,
               long javaHeapKb, long nativeHeapKb, AppUsage[] apps) {
            this.elapsedRealtimeMs = elapsedRealtimeMs;
            this.totalCpuPercent = totalCpuPercent;
            this.coreCpuPercent = coreCpuPercent;
            this.coreMaxFrequencyKhz = coreMaxFrequencyKhz;
            this.appCpuPercent = appCpuPercent;
            this.sampleIntervalMs = sampleIntervalMs;
            this.totalMemoryKb = totalMemoryKb;
            this.availableMemoryKb = availableMemoryKb;
            this.appPssKb = appPssKb;
            this.appRssKb = appRssKb;
            this.javaHeapKb = javaHeapKb;
            this.nativeHeapKb = nativeHeapKb;
            this.apps = apps;
        }
    }

    private static final int CPU_COUNT = 8;
    private static final long CLOCK_TICKS_PER_SECOND = Math.max(1L,Os.sysconf(OsConstants._SC_CLK_TCK));
    private static final long MIN_SAMPLE_INTERVAL_MS = 3000L;
    private final ActivityManager activityManager;
    private CpuTimes previousCpuTimes;
    private long previousProcessTicks = -1L;
    private long previousSampleMs;
    private final Map<Integer,Long> previousAppTicks = new HashMap<>();
    private long previousAppSampleMs;
    private Sample latest;

    PerformanceSampler(Context context) {
        activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
    }

    Sample sampleFromExistingDraw(boolean includeApps) {
        long now = SystemClock.elapsedRealtime();
        if (latest != null && now - previousSampleMs < MIN_SAMPLE_INTERVAL_MS
                && (!includeApps || latest.apps.length>0)) return latest;
        return sample(now,includeApps);
    }

    Sample sampleNow() {
        return sample(SystemClock.elapsedRealtime(),false);
    }

    Sample latest() { return latest; }

    private Sample sample(long now,boolean includeApps) {
        CpuTimes current = readCpuTimes();
        float total = Float.NaN;
        float appCpu = Float.NaN;
        long interval = previousSampleMs == 0L ? 0L : now - previousSampleMs;
        float[] cores = new float[CPU_COUNT];
        long[] coreMaxFrequencies = readCoreMaxFrequencies();
        for (int i = 0; i < cores.length; i++) cores[i] = Float.NaN;
        long systemDelta = current != null && previousCpuTimes != null
                ? current.total[0]-previousCpuTimes.total[0] : 0L;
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
            if (systemDelta > 0L) {
                appCpu = 100f * CPU_COUNT * (processTicks - previousProcessTicks) / systemDelta;
                appCpu = Math.max(0f, appCpu);
            }
        }
        AppUsage[] apps=includeApps ? readAppUsage(now) : new AppUsage[0];
        if(!includeApps) { previousAppTicks.clear(); previousAppSampleMs=0L; }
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
        latest = new Sample(now, total, cores, coreMaxFrequencies, appCpu, interval, systemMemory.totalMem / 1024L,
                systemMemory.availMem / 1024L, pss, rss, javaHeap, nativeHeap, apps);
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

    private static long[] readCoreMaxFrequencies() {
        long[] result = new long[CPU_COUNT];
        for (int i = 0; i < CPU_COUNT; i++) {
            result[i] = readLongFile("/sys/devices/system/cpu/cpu" + i
                    + "/cpufreq/cpuinfo_max_freq");
            if (result[i] <= 0L) {
                result[i] = readLongFile("/sys/devices/system/cpu/cpu" + i
                        + "/cpufreq/scaling_max_freq");
            }
        }
        return result;
    }

    private static long readLongFile(String path) {
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String value = reader.readLine();
            return value == null ? 0L : Long.parseLong(value.trim());
        } catch (IOException | RuntimeException ignored) {
            return 0L;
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
        return readProcessTicks(Process.myPid());
    }

    private static long readProcessTicks(int pid) {
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/"+pid+"/stat"))) {
            String line = reader.readLine();
            int commandEnd = line == null ? -1 : line.lastIndexOf(") ");
            if (commandEnd < 0) return 0L;
            String[] values = line.substring(commandEnd + 2).split("\\s+");
            return Long.parseLong(values[11]) + Long.parseLong(values[12]);
        } catch (IOException | RuntimeException ignored) {
            return 0L;
        }
    }

    private AppUsage[] readAppUsage(long now) {
        long intervalMs=previousAppSampleMs==0L?0L:now-previousAppSampleMs;
        Map<Integer,Long> currentTicks=new HashMap<>();
        List<AppUsage> result=new ArrayList<>();
        File[] entries=new File("/proc").listFiles();
        if(entries==null) entries=new File[0];
        for(File entry:entries) {
            String entryName=entry.getName();
            if(!entryName.matches("[0-9]+")) continue;
            int pid;
            try { pid=Integer.parseInt(entryName); } catch(NumberFormatException ignored) { continue; }
            long ticks=readProcessTicks(pid); currentTicks.put(pid,ticks);
            Long before=previousAppTicks.get(pid);
            float cpu=Float.NaN;
            if(before!=null && intervalMs>0L)
                cpu=Math.max(0f,100000f*(ticks-before)/(CLOCK_TICKS_PER_SECOND*intervalMs));
            String name=readProcessName(pid);
            if(name.length()==0) name="pid "+pid;
            long rssKb=readStatusKb(pid,"VmRSS:");
            if(rssKb>0L || (!Float.isNaN(cpu) && cpu>0f)) result.add(new AppUsage(name,cpu,rssKb));
        }
        previousAppTicks.clear(); previousAppTicks.putAll(currentTicks);
        previousAppSampleMs=now;
        Collections.sort(result,new Comparator<AppUsage>() {
            @Override public int compare(AppUsage a,AppUsage b) {
                float ac=Float.isNaN(a.cpuPercent)?-1f:a.cpuPercent;
                float bc=Float.isNaN(b.cpuPercent)?-1f:b.cpuPercent;
                int cpu=Float.compare(bc,ac);
                return cpu!=0?cpu:Long.compare(b.rssKb,a.rssKb);
            }
        });
        return result.toArray(new AppUsage[0]);
    }

    private static long readStatusKb(int pid,String field) {
        try (BufferedReader reader=new BufferedReader(new FileReader("/proc/"+pid+"/status"))) {
            String line;
            while((line=reader.readLine())!=null) {
                if(!line.startsWith(field)) continue;
                String digits=line.substring(field.length()).replaceAll("[^0-9]","");
                return digits.isEmpty()?0L:Long.parseLong(digits);
            }
        } catch(IOException|RuntimeException ignored) { }
        return 0L;
    }

    private static String readProcessName(int pid) {
        try(BufferedReader reader=new BufferedReader(new FileReader("/proc/"+pid+"/cmdline"))) {
            String value=reader.readLine();
            if(value!=null) {
                value=value.replace('\u0000',' ').trim();
                if(value.length()>0) return value;
            }
        } catch(IOException|RuntimeException ignored) { }
        try(BufferedReader reader=new BufferedReader(new FileReader("/proc/"+pid+"/comm"))) {
            String value=reader.readLine();
            return value==null?"":("["+value.trim()+"]");
        } catch(IOException|RuntimeException ignored) { return ""; }
    }

    static String mib(long kb) { return String.format(Locale.US,"%.1fM",kb/1024f); }

    static String ghz(long khz) {
        return khz <= 0L ? "--" : String.format(Locale.US,"%.2fG",khz/1000000f);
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
