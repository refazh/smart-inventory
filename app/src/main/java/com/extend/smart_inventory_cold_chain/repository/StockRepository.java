package com.extend.smart_inventory_cold_chain.repository;

import androidx.lifecycle.LiveData;
import com.extend.smart_inventory_cold_chain.database.AppDatabase;
import com.extend.smart_inventory_cold_chain.database.ProductDao;
import com.extend.smart_inventory_cold_chain.database.StockTransactionDao;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.Product;
import com.extend.smart_inventory_cold_chain.model.StockTransaction;
import java.util.List;
import java.util.UUID;

/**
 * Repository for product inventory and atomic Room stock transactions.
 */
public class StockRepository {
    private final AppDatabase db;
    private final ProductDao productDao;
    private final StockTransactionDao transactionDao;
    private final TemperatureRepository temperatureRepository;

    public StockRepository(AppDatabase db, TemperatureRepository temperatureRepository) {
        this.db = db;
        this.productDao = db.productDao();
        this.transactionDao = db.stockTransactionDao();
        this.temperatureRepository = temperatureRepository;
    }

    public LiveData<List<Product>> observeActiveProducts() {
        return productDao.observeActiveProducts();
    }

    public LiveData<List<Product>> observeLowStockProducts() {
        return productDao.observeLowStockProducts();
    }

    public LiveData<List<StockTransaction>> observeTransactions() {
        return transactionDao.observeAll();
    }

    public Product getProductById(String id) {
        return id == null ? null : productDao.getByIdSync(id);
    }

    public void saveProduct(String userRole, String id, String name, String code,
                            String unit, long initialStock, long minStock) {
        ColdChainRules.requireRole(userRole, id != null);
        String cleanName = name == null ? "" : name.trim();
        String cleanCode = code == null ? "" : code.trim();
        String cleanUnit = unit == null ? "" : unit.trim();
        ColdChainRules.require(!cleanName.isEmpty() && !cleanCode.isEmpty() && !cleanUnit.isEmpty(),
                "Lengkapi nama, kode, dan satuan");
        ColdChainRules.require(minStock >= 0 && initialStock >= 0, "Jumlah tidak boleh negatif");

        db.runInTransaction(() -> {
            Product existingByCode = productDao.findByCodeSync(cleanCode);
            ColdChainRules.require(existingByCode == null || existingByCode.id.equals(id),
                    "Kode sudah digunakan");

            if (id == null) {
                productDao.insert(new Product(
                        UUID.randomUUID().toString(),
                        cleanName, cleanCode, cleanUnit, initialStock, minStock, false
                ));
            } else {
                Product target = productDao.getByIdSync(id);
                ColdChainRules.require(target != null, "Barang tidak ditemukan");
                ColdChainRules.require(target.stock == 0 || cleanUnit.equalsIgnoreCase(target.unit),
                        "Kosongkan saldo sebelum mengganti satuan");
                target.name = cleanName;
                target.code = cleanCode;
                target.unit = cleanUnit;
                target.min = minStock;
                productDao.update(target);
            }
        });
    }

    public void archiveProduct(String userRole, String id) {
        ColdChainRules.requireRole(userRole, true);
        db.runInTransaction(() -> {
            Product target = productDao.getByIdSync(id);
            ColdChainRules.require(target != null, "Barang tidak ditemukan");
            ColdChainRules.require(target.stock == 0, "Kosongkan saldo sebelum mengarsipkan");
            target.archived = true;
            productDao.update(target);
        });
    }

    public void submitTransaction(String idempotencyKey, String userRole, String productId,
                                  boolean incoming, long qty, String reason, String note,
                                  String eventId, long now) {
        ColdChainRules.requireRole(userRole, false);
        ColdChainRules.require(idempotencyKey != null && !idempotencyKey.trim().isEmpty(),
                "Kunci transaksi tidak valid");
        ColdChainRules.require(!temperatureRepository.isOffline(),
                "Offline. Sambungkan kembali sebelum menyimpan.");

        db.runInTransaction(() -> {
            if (transactionDao.getByIdSync(idempotencyKey) != null) {
                return;
            }
            Product product = productDao.getByIdSync(productId);
            ColdChainRules.require(product != null, "Barang tidak ditemukan");
            ColdChainRules.require(!product.archived, "Barang sudah diarsipkan");
            ColdChainRules.require(qty > 0 && (ColdChainRules.isFractionalUnit(product.unit) || qty % 1000 == 0),
                    "Periksa jumlah dan satuan");
            ColdChainRules.require(incoming || qty <= product.stock, "Jumlah melebihi stok tersedia");
            ColdChainRules.require(!incoming || qty <= Long.MAX_VALUE - product.stock, "Jumlah terlalu besar");

            String cleanReason = incoming ? StockTransaction.REASON_INCOMING : (reason == null ? "" : reason.trim());
            ColdChainRules.require(!cleanReason.isEmpty(), "Pilih alasan keluar");

            String linkedEventId = null;
            if (!incoming && StockTransaction.REASON_DAMAGE.equals(cleanReason)) {
                ColdChainRules.require(eventId != null && temperatureRepository.getEventById(eventId) != null,
                        "Pilih kejadian suhu yang sesuai");
                linkedEventId = eventId;
            }

            long delta = incoming ? qty : -qty;
            product.stock += delta;
            productDao.update(product);

            transactionDao.insert(new StockTransaction(
                    idempotencyKey, product.id, product.name, product.unit,
                    delta, cleanReason, note, linkedEventId, userRole, now
            ));
        });
    }
}
