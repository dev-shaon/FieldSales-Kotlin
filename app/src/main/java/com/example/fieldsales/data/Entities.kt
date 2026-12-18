package com.example.fieldsales.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String?,
    val lat: Double,
    val lng: Double
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double
)

@Entity(tableName = "visits")
data class VisitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val shopId: String,
    val lat: Double,
    val lng: Double,
    val distanceM: Double,
    val flagged: Boolean,
    val photoLocalPath: String,
    val capturedAt: Long,
    val photoUploaded: Boolean = false,
    val synced: Boolean = false
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val shopId: String,
    val visitId: String?,
    val createdAt: Long,
    val total: Double,
    val synced: Boolean = false
)

@Entity(tableName = "order_items")
data class OrderItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val orderId: String,
    val productId: String,
    val productName: String,
    val qty: Int,
    val clientPrice: Double
)