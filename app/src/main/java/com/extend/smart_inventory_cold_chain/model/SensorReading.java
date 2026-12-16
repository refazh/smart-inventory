package com.extend.smart_inventory_cold_chain.model;

/**
 * Cold-storage sensor reading model.
 */
public class SensorReading {
    private final long id;
    private final long time;
    private final int temp;
    private final int rh;
    private final boolean valid;

    public SensorReading(long id, long time, int temp, int rh, boolean valid) {
        this.id = id;
        this.time = time;
        this.temp = temp;
        this.rh = rh;
        this.valid = valid;
    }

    public long getId() { return id; }
    public long getTime() { return time; }
    public int getTemp() { return temp; }
    public int getRh() { return rh; }
    public boolean isValid() { return valid; }
}
