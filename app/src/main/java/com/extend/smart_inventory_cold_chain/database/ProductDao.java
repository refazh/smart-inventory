package com.extend.smart_inventory_cold_chain.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.extend.smart_inventory_cold_chain.model.Product;
import java.util.List;

@Dao
public interface ProductDao {
    @Query("SELECT * FROM products WHERE archived = 0 ORDER BY name COLLATE NOCASE ASC")
    LiveData<List<Product>> observeActiveProducts();

    @Query("SELECT * FROM products WHERE archived = 0 AND stock <= min ORDER BY name COLLATE NOCASE ASC")
    LiveData<List<Product>> observeLowStockProducts();

    @Query("SELECT * FROM products")
    List<Product> getAllSync();

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    Product getByIdSync(String id);

    @Query("SELECT * FROM products WHERE LOWER(code) = LOWER(:code) LIMIT 1")
    Product findByCodeSync(String code);

    @Query("SELECT COUNT(*) FROM products")
    int countSync();

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insert(Product product);

    @Update
    void update(Product product);
}
