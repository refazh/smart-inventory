package com.extend.smart_inventory_cold_chain;

import android.content.Context;
import com.extend.smart_inventory_cold_chain.database.AppDatabase;
import com.extend.smart_inventory_cold_chain.database.DemoDataSeeder;
import com.extend.smart_inventory_cold_chain.repository.AuthRepository;
import com.extend.smart_inventory_cold_chain.repository.StockRepository;
import com.extend.smart_inventory_cold_chain.repository.TemperatureRepository;
import com.extend.smart_inventory_cold_chain.viewmodel.AppViewModelFactory;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Simple manual dependency injection container for repositories, Room database, and executors.
 */
public final class AppContainer {
    private static volatile AppContainer instance;

    private final AppDatabase database;
    private final ExecutorService ioExecutor;
    private final AuthRepository authRepository;
    private final TemperatureRepository temperatureRepository;
    private final StockRepository stockRepository;
    private final AppViewModelFactory viewModelFactory;

    private AppContainer(Context context) {
        Context appContext = context.getApplicationContext();
        this.database = AppDatabase.getInstance(appContext);
        this.ioExecutor = Executors.newSingleThreadExecutor();
        this.authRepository = new AuthRepository(appContext);
        this.temperatureRepository = new TemperatureRepository(appContext);
        this.stockRepository = new StockRepository(database, temperatureRepository);
        this.viewModelFactory = new AppViewModelFactory(this);

        ioExecutor.execute(() -> DemoDataSeeder.seedIfEmpty(database, System.currentTimeMillis()));
    }

    public static AppContainer getInstance(Context context) {
        if (instance == null) {
            synchronized (AppContainer.class) {
                if (instance == null) {
                    instance = new AppContainer(context);
                }
            }
        }
        return instance;
    }

    public ExecutorService getIoExecutor() { return ioExecutor; }
    public AuthRepository getAuthRepository() { return authRepository; }
    public TemperatureRepository getTemperatureRepository() { return temperatureRepository; }
    public StockRepository getStockRepository() { return stockRepository; }
    public AppViewModelFactory getViewModelFactory() { return viewModelFactory; }
}
