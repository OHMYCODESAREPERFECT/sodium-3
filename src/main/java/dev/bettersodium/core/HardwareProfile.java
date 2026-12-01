package dev.bettersodium.core;

import java.lang.management.ManagementFactory;

/** Snapshot of the machine's capabilities. physicalRamMb is -1 when it cannot be read. */
public record HardwareProfile(int logicalCores, long maxHeapMb, long physicalRamMb, GpuInfo gpu) {

    public static HardwareProfile detect(GpuInfo gpu) {
        int cores = Math.max(1, Runtime.getRuntime().availableProcessors());
        long heapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L);
        long ramMb = -1;
        try {
            if (ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os) {
                ramMb = os.getTotalMemorySize() / (1024L * 1024L);
            }
        } catch (Throwable ignored) {
            // Unsupported JVM/OS: leave as unknown.
        }
        return new HardwareProfile(cores, heapMb, ramMb, gpu == null ? GpuInfo.UNKNOWN : gpu);
    }
}
