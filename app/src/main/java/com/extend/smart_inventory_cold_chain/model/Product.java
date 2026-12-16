package com.extend.smart_inventory_cold_chain.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Product model and Room entity. Stock and minimum threshold are scaled by 1000.
 */
@Entity(tableName = "products", indices = {@Index(value = "code")})
public class Product {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String name = "";

    @NonNull
    public String code = "";

    @NonNull
    public String unit = "";

    public long stock;
    public long min;
    public boolean archived;

    public Product() {}

    @Ignore
    public Product(@NonNull String id, @NonNull String name, @NonNull String code,
                   @NonNull String unit, long stock, long min, boolean archived) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.unit = unit;
        this.stock = stock;
        this.min = min;
        this.archived = archived;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public String getUnit() { return unit; }
    public long getStock() { return stock; }
    public long getMin() { return min; }
    public boolean isArchived() { return archived; }
    public boolean isLowStock() { return !archived && stock <= min; }
}
