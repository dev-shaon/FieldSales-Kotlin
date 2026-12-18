package com.example.fieldsales.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class ShopDto(
    val id: String,
    val name: String,
    val address: String? = null,
    val lat: Double,
    val lng: Double
)

@Serializable
data class ProductDto(
    val id: String,
    val name: String,
    val price: Double
)

@Serializable
data class VisitDto(
    val id: String,
    @SerialName("rep_id") val repId: String,
    @SerialName("shop_id") val shopId: String,
    val lat: Double,
    val lng: Double,
    @SerialName("distance_m") val distanceM: Double,
    val flagged: Boolean,
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("captured_at") val capturedAt: String
)

@Serializable
data class OrderDto(
    val id: String,
    @SerialName("rep_id") val repId: String,
    @SerialName("shop_id") val shopId: String,
    @SerialName("visit_id") val visitId: String? = null,
    @SerialName("created_at") val createdAt: String,
    val total: Double
)

@Serializable
data class OrderItemDto(
    val id: String,
    @SerialName("order_id") val orderId: String,
    @SerialName("product_id") val productId: String,
    val qty: Int,
    @SerialName("client_price") val clientPrice: Double
)

private fun Long.iso(): String = Instant.ofEpochMilli(this).toString()

fun VisitEntity.toDto(repId: String, photoPath: String?) = VisitDto(
    id, repId, shopId, lat, lng, distanceM, flagged, photoPath, capturedAt.iso()
)

fun OrderEntity.toDto(repId: String) = OrderDto(
    id, repId, shopId, visitId, createdAt.iso(), total
)

fun OrderItemEntity.toDto() = OrderItemDto(id, orderId, productId, qty, clientPrice)