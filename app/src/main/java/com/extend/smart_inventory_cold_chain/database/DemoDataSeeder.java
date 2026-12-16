package com.extend.smart_inventory_cold_chain.database;

import com.extend.smart_inventory_cold_chain.model.Product;
import com.extend.smart_inventory_cold_chain.model.StockTransaction;
import com.extend.smart_inventory_cold_chain.model.User;
import java.util.UUID;

/**
 * Seeds initial demo stock data into Room once when the database is empty.
 */
public final class DemoDataSeeder {
    private DemoDataSeeder() {}

    public static void seedIfEmpty(AppDatabase db, long now) {
        db.runInTransaction(() -> {
            if (db.productDao().countSync() > 0) {
                return;
            }

            Product p1 = new Product(UUID.randomUUID().toString(), "Nugget Ayam", "INV-001", "pak", 48_000L, 10_000L, false);
            Product p2 = new Product(UUID.randomUUID().toString(), "Sosis Sapi", "INV-002", "pak", 8_000L, 10_000L, false);
            Product p3 = new Product(UUID.randomUUID().toString(), "Kentang Beku", "INV-003", "kg", 26_000L, 5_000L, false);
            db.productDao().insert(p1);
            db.productDao().insert(p2);
            db.productDao().insert(p3);

            db.stockTransactionDao().insert(new StockTransaction("1", p3.id, p3.name, p3.unit, -4_000L, "Penjualan", "", null, User.ROLE_STAFF, now - 80_000_000L));
            db.stockTransactionDao().insert(new StockTransaction("2", p1.id, p1.name, p1.unit, 12_000L, StockTransaction.REASON_INCOMING, "", null, User.ROLE_STAFF, now - 5_100_000L));
            db.stockTransactionDao().insert(new StockTransaction("3", p2.id, p2.name, p2.unit, -3_000L, StockTransaction.REASON_DAMAGE, "", "KS-006", User.ROLE_STAFF, now - 900_000L));
        });
    }
}
