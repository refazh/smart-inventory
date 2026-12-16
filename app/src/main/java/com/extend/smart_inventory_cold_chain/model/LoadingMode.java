package com.extend.smart_inventory_cold_chain.model;

/**
 * Warehouse loading/unloading door tolerance mode state.
 */
public class LoadingMode {
    private final boolean active;
    private final long startTime;
    private final long endTime;
    private final int durationMinutes;
    private final String startedBy;

    public LoadingMode(boolean active, long startTime, long endTime, int durationMinutes, String startedBy) {
        this.active = active;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.startedBy = startedBy == null ? "" : startedBy;
    }

    public static LoadingMode inactive() {
        return new LoadingMode(false, 0L, 0L, 15, "");
    }

    public boolean isActiveAt(long now) { return active && endTime > now; }
    public boolean isActive() { return active; }
    public long getStartTime() { return startTime; }
    public long getEndTime() { return endTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getStartedBy() { return startedBy; }
}
