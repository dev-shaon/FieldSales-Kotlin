package com.example.fieldsales.data

import io.github.jan.supabase.postgrest.from

class CatalogRepository(private val db: AppDb) {

    suspend fun refresh(): Boolean = try {
        val shops = Supabase.client.from("shops").select().decodeList<ShopDto>()
        val products = Supabase.client.from("products").select().decodeList<ProductDto>()
        android.util.Log.d("CATALOG", "shops=${shops.size} products=${products.size}")
        db.dao().upsertShops(shops.map { ShopEntity(it.id, it.name, it.address, it.lat, it.lng) })
        db.dao().upsertProducts(products.map { ProductEntity(it.id, it.name, it.price) })
        true
    } catch (e: Exception) {
        android.util.Log.e("CATALOG", "refresh failed", e)
        false
    }
}