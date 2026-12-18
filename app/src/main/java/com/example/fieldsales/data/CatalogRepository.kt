package com.example.fieldsales.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from

class CatalogRepository(private val db: AppDb) {

    suspend fun refresh(): String = try {
        Supabase.client.auth.awaitInitialization()
        val user = Supabase.client.auth.currentUserOrNull()
        val shops = Supabase.client.from("shops").select().decodeList<ShopDto>()
        val products = Supabase.client.from("products").select().decodeList<ProductDto>()
        db.dao().upsertShops(shops.map { ShopEntity(it.id, it.name, it.address, it.lat, it.lng) })
        db.dao().upsertProducts(products.map { ProductEntity(it.id, it.name, it.price) })
        "OK: user=${user?.email ?: "NOT LOGGED IN"}, shops=${shops.size}, products=${products.size}"
    } catch (e: Exception) {
        "OFFLINE or error: ${e::class.simpleName}"
    }
}