package com.extend.smart_inventory_cold_chain.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.Product;
import com.extend.smart_inventory_cold_chain.model.StockTransaction;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.repository.AuthRepository;
import com.extend.smart_inventory_cold_chain.repository.StockRepository;
import com.extend.smart_inventory_cold_chain.repository.TemperatureRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;

/**
 * Feature-group ViewModel for CRUD Stock, Stock Transactions, and Stock History.
 */
public class StockViewModel extends ViewModel {
    private final AuthRepository authRepository;
    private final StockRepository stockRepository;
    private final TemperatureRepository temperatureRepository;
    private final ExecutorService ioExecutor;

    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final MediatorLiveData<List<Product>> filteredProducts = new MediatorLiveData<>();
    private final MutableLiveData<Product> editingProduct = new MutableLiveData<>();
    private final MutableLiveData<ActionResult> actionResult = new MutableLiveData<>(ActionResult.idle());

    private List<Product> latestProducts = new ArrayList<>();
    private String pendingIdempotencyKey = UUID.randomUUID().toString();

    // Transaction form state kept in the ViewModel so rotation does not lose the selection.
    private boolean transactionIncoming = true;
    private String transactionProductId;
    private String transactionReason = "";
    private String transactionEventId;

    public StockViewModel(AuthRepository authRepository,
                          StockRepository stockRepository,
                          TemperatureRepository temperatureRepository,
                          ExecutorService ioExecutor) {
        this.authRepository = authRepository;
        this.stockRepository = stockRepository;
        this.temperatureRepository = temperatureRepository;
        this.ioExecutor = ioExecutor;

        filteredProducts.addSource(stockRepository.observeActiveProducts(), products -> {
            latestProducts = products == null ? new ArrayList<>() : products;
            applyFilter();
        });
        filteredProducts.addSource(searchQuery, q -> applyFilter());
    }

    private void applyFilter() {
        String q = searchQuery.getValue() == null ? "" : searchQuery.getValue().trim().toLowerCase(Locale.ROOT);
        List<Product> out = new ArrayList<>();
        for (Product p : latestProducts) {
            if (q.isEmpty()
                    || p.getName().toLowerCase(Locale.ROOT).contains(q)
                    || p.getCode().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(p);
            }
        }
        filteredProducts.setValue(out);
    }

    public User getCurrentUser() { return authRepository.getCurrentUser(); }
    public LiveData<List<Product>> getProducts() { return stockRepository.observeActiveProducts(); }
    public LiveData<List<Product>> getFilteredProducts() { return filteredProducts; }
    public LiveData<List<StockTransaction>> getTransactions() { return stockRepository.observeTransactions(); }
    public LiveData<Product> getEditingProduct() { return editingProduct; }
    public LiveData<ActionResult> getActionResult() { return actionResult; }
    public boolean isOffline() { return temperatureRepository.isOffline(); }

    public void setSearchQuery(String query) {
        searchQuery.setValue(query == null ? "" : query);
    }

    /** Starts a new transaction entry with a fresh idempotency key. */
    public void beginTransactionEntry(boolean incoming, String productId) {
        this.transactionIncoming = incoming;
        this.transactionProductId = productId;
        this.transactionReason = "";
        this.transactionEventId = null;
        this.pendingIdempotencyKey = UUID.randomUUID().toString();
    }

    public boolean isTransactionIncoming() { return transactionIncoming; }
    public String getTransactionProductId() { return transactionProductId; }
    public String getTransactionReason() { return transactionReason; }
    public String getTransactionEventId() { return transactionEventId; }

    public void setTransactionIncoming(boolean incoming) { this.transactionIncoming = incoming; }
    public void setTransactionProductId(String productId) { this.transactionProductId = productId; }
    public void setTransactionReason(String reason) { this.transactionReason = reason == null ? "" : reason; }
    public void setTransactionEventId(String eventId) { this.transactionEventId = eventId; }

    public void loadProduct(String productId) {
        // Clear the previous value so a stale product is not shown from another edit session.
        editingProduct.setValue(null);
        if (productId == null) {
            return;
        }
        ioExecutor.execute(() -> editingProduct.postValue(stockRepository.getProductById(productId)));
    }

    public void saveProduct(String productId, String name, String code, String unit,
                            String initialInput, String minInput) {
        User user = authRepository.getCurrentUser();
        if (user == null) {
            actionResult.setValue(ActionResult.error("Sesi berakhir, silakan masuk kembali"));
            return;
        }
        String cleanName = name == null ? "" : name.trim();
        String cleanCode = code == null ? "" : code.trim();
        String cleanUnit = unit == null ? "" : unit.trim();
        if (cleanName.isEmpty() || cleanCode.isEmpty() || cleanUnit.isEmpty()) {
            actionResult.setValue(ActionResult.error("Lengkapi nama, kode, dan satuan"));
            return;
        }

        final long initialScaled;
        final long minScaled;
        try {
            initialScaled = productId == null
                    ? (initialInput == null || initialInput.trim().isEmpty() ? 0L : ColdChainRules.parseAmount(initialInput, cleanUnit))
                    : 0L;
            minScaled = minInput == null || minInput.trim().isEmpty()
                    ? 0L
                    : ColdChainRules.parseAmount(minInput, cleanUnit);
        } catch (IllegalArgumentException ex) {
            actionResult.setValue(ActionResult.error(ex.getMessage()));
            return;
        }

        actionResult.setValue(ActionResult.loading());
        ioExecutor.execute(() -> {
            try {
                stockRepository.saveProduct(user.getRole(), productId, cleanName, cleanCode, cleanUnit, initialScaled, minScaled);
                actionResult.postValue(ActionResult.success("Barang berhasil disimpan"));
            } catch (IllegalArgumentException ex) {
                actionResult.postValue(ActionResult.error(ex.getMessage()));
            }
        });
    }

    public void archiveProduct(String productId) {
        User user = authRepository.getCurrentUser();
        if (user == null) {
            actionResult.setValue(ActionResult.error("Sesi berakhir, silakan masuk kembali"));
            return;
        }
        actionResult.setValue(ActionResult.loading());
        ioExecutor.execute(() -> {
            try {
                stockRepository.archiveProduct(user.getRole(), productId);
                actionResult.postValue(ActionResult.success("Barang diarsipkan"));
            } catch (IllegalArgumentException ex) {
                actionResult.postValue(ActionResult.error(ex.getMessage()));
            }
        });
    }

    public void submitTransaction(Product product, boolean incoming, String qtyInput,
                                  String reason, String note, String eventId) {
        User user = authRepository.getCurrentUser();
        if (user == null) {
            actionResult.setValue(ActionResult.error("Sesi berakhir, silakan masuk kembali"));
            return;
        }
        if (product == null) {
            actionResult.setValue(ActionResult.error("Pilih barang terlebih dahulu"));
            return;
        }
        if (temperatureRepository.isOffline()) {
            actionResult.setValue(ActionResult.error("Offline. Sambungkan kembali sebelum menyimpan."));
            return;
        }

        final long scaledQty;
        try {
            scaledQty = ColdChainRules.parseAmount(qtyInput, product.getUnit());
            ColdChainRules.require(scaledQty > 0, "Jumlah harus lebih dari 0");
        } catch (IllegalArgumentException ex) {
            actionResult.setValue(ActionResult.error(ex.getMessage()));
            return;
        }

        if (!incoming) {
            if (reason == null || reason.trim().isEmpty()) {
                actionResult.setValue(ActionResult.error("Pilih alasan keluar"));
                return;
            }
            if (StockTransaction.REASON_DAMAGE.equals(reason.trim()) && (eventId == null || eventId.trim().isEmpty())) {
                actionResult.setValue(ActionResult.error("Pilih kejadian suhu yang sesuai"));
                return;
            }
        }

        if (actionResult.getValue() != null && actionResult.getValue().getStatus() == ActionResult.Status.LOADING) {
            return;
        }

        final String key = pendingIdempotencyKey;
        final long now = System.currentTimeMillis();
        actionResult.setValue(ActionResult.loading());

        ioExecutor.execute(() -> {
            try {
                stockRepository.submitTransaction(
                        key, user.getRole(), product.getId(), incoming,
                        scaledQty, reason, note, eventId, now
                );
                actionResult.postValue(ActionResult.success("Transaksi berhasil disimpan"));
            } catch (IllegalArgumentException ex) {
                actionResult.postValue(ActionResult.error(ex.getMessage()));
            }
        });
    }
}
