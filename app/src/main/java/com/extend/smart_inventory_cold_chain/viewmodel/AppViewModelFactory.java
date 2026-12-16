package com.extend.smart_inventory_cold_chain.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import com.extend.smart_inventory_cold_chain.AppContainer;

/**
 * Simple ViewModelProvider.Factory providing the two core feature-group ViewModels.
 */
public class AppViewModelFactory implements ViewModelProvider.Factory {
    private final AppContainer container;

    public AppViewModelFactory(AppContainer container) {
        this.container = container;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(StockViewModel.class)) {
            return (T) new StockViewModel(
                    container.getAuthRepository(),
                    container.getStockRepository(),
                    container.getTemperatureRepository(),
                    container.getIoExecutor()
            );
        }
        if (modelClass.isAssignableFrom(TemperatureViewModel.class)) {
            return (T) new TemperatureViewModel(
                    container.getAuthRepository(),
                    container.getTemperatureRepository(),
                    container.getIoExecutor()
            );
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
