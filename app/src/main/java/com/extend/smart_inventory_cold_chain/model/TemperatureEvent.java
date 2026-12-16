package com.extend.smart_inventory_cold_chain.model;

/**
 * Temperature excursion event model.
 */
public class TemperatureEvent {
    public final String id;
    public final long start;
    public long end;
    public int stage;
    public int peak;
    public int rh;
    public String cause;
    public long checked;
    public String checkedBy;
    public boolean active;

    public TemperatureEvent(String id, long start, long end, int stage, int peak, int rh,
                            String cause, long checked, String checkedBy, boolean active) {
        this.id = id;
        this.start = start;
        this.end = end;
        this.stage = stage;
        this.peak = peak;
        this.rh = rh;
        this.cause = cause == null ? "" : cause;
        this.checked = checked;
        this.checkedBy = checkedBy;
        this.active = active;
    }

    public String getId() { return id; }
    public long getStart() { return start; }
    public long getEnd() { return end; }
    public int getStage() { return stage; }
    public int getPeak() { return peak; }
    public int getRh() { return rh; }
    public String getCause() { return cause; }
    public long getChecked() { return checked; }
    public String getCheckedBy() { return checkedBy; }
    public boolean isActive() { return active; }
    public boolean isChecked() { return checked > 0; }
}
