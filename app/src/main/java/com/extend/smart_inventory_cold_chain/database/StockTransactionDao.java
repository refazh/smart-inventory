package com.extend.smart_inventory_cold_chain.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.extend.smart_inventory_cold_chain.model.StockTransaction;
import java.util.List;

@Dao
public interface StockTransactionDao {
    @Query("SELECT * FROM stock_transactions ORDER BY time DESC")
    LiveData<List<StockTransaction>> observeAll();

    @Query("SELECT * FROM stock_transactions WHERE id = :id LIMIT 1")
    StockTransaction getByIdSync(String id);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(StockTransaction tx);
}
