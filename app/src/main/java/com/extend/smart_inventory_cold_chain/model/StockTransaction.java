package com.extend.smart_inventory_cold_chain.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Immutable stock movement record (incoming or outgoing). Delta is scaled by 1000.
 */
@Entity(
        tableName = "stock_transactions",
        foreignKeys = @ForeignKey(
                entity = Product.class,
                parentColumns = "id",
                childColumns = "productId",
                onDelete = ForeignKey.RESTRICT
        ),
        indices = {@Index("productId"), @Index("time")}
)
public class StockTransaction {
    public static final String REASON_INCOMING = "Penerimaan barang";
    public static final String REASON_DAMAGE = "Rusak karena suhu";

    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String productId = "";

    @NonNull
    public String productName = "";

    @NonNull
    public String unit = "";

    public long delta;

    @NonNull
    public String reason = "";

    @NonNull
    public String note = "";

    public String eventId;

    @NonNull
    public String user = "";

    public long time;

    public StockTransaction() {}

    @Ignore
    public StockTransaction(@NonNull String id, @NonNull String productId, @NonNull String productName,
                            @NonNull String unit, long delta, String reason, String note,
                            String eventId, @NonNull String user, long time) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.unit = unit;
        this.delta = delta;
        this.reason = reason == null ? "" : reason;
        this.note = note == null ? "" : note;
        this.eventId = eventId;
        this.user = user;
        this.time = time;
    }

    public String getId() { return id; }
    public String getProductId() { return productId; }
    public String getProductName() { return productName; }
    public String getUnit() { return unit; }
    public long getDelta() { return delta; }
    public String getReason() { return reason; }
    public String getNote() { return note; }
    public String getEventId() { return eventId; }
    public String getUser() { return user; }
    public long getTime() { return time; }
}
