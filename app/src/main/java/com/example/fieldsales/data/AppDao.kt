package com.example.fieldsales.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AppDao {

    // Catalog
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertShops(shops: List<ShopEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertProducts(products: List<ProductEntity>)

    // Live list: Flow, tai suspend noy
    @Query("SELECT * FROM shops ORDER BY name")
    abstract fun shops(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM products ORDER BY name")
    abstract fun products(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM shops WHERE id = :id")
    abstract suspend fun getShop(id: String): ShopEntity?

    // Visits
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertVisit(visit: VisitEntity)

    @Query("SELECT * FROM visits WHERE synced = 0")
    abstract suspend fun unsyncedVisits(): List<VisitEntity>

    @Query("UPDATE visits SET synced = 1 WHERE id = :id")
    abstract suspend fun markVisitSynced(id: String)

    @Query("UPDATE visits SET photoUploaded = 1 WHERE id = :id")
    abstract suspend fun markPhotoUploaded(id: String)

    @Query("SELECT * FROM visits WHERE capturedAt >= :since ORDER BY capturedAt DESC")
    abstract suspend fun visitsSince(since: Long): List<VisitEntity>

    // Orders
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Transaction
    open suspend fun insertOrderWithItems(order: OrderEntity, items: List<OrderItemEntity>) {
        insertOrder(order)
        insertOrderItems(items)
    }

    @Query("SELECT * FROM orders WHERE synced = 0")
    abstract suspend fun unsyncedOrders(): List<OrderEntity>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    abstract suspend fun itemsForOrder(orderId: String): List<OrderItemEntity>

    @Query("UPDATE orders SET synced = 1 WHERE id = :id")
    abstract suspend fun markOrderSynced(id: String)

    @Query("SELECT * FROM orders WHERE createdAt >= :since ORDER BY createdAt DESC")
    abstract suspend fun ordersSince(since: Long): List<OrderEntity>

    // Home screen er "N item(s) waiting to sync" banner er jonno
    @Query(
        "SELECT (SELECT COUNT(*) FROM visits WHERE synced = 0) + " +
                "(SELECT COUNT(*) FROM orders WHERE synced = 0)"
    )
    abstract fun pendingCount(): Flow<Int>
}