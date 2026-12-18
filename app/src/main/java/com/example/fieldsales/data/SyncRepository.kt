package com.example.fieldsales.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class SyncRepository(private val db: AppDb) {
    private val dao = db.dao()

    /** true = shob upload hoyeche, false = kichu baki (porer bar abar try hobe) */
    suspend fun syncAll(repId: String): Boolean {
        var allOk = true

        // 1. Visits age: order er visit_id visits table er foreign key
        for (v in dao.unsyncedVisits()) {
            try {
                var remotePath: String? = null
                val file = File(v.photoLocalPath)
                if (file.exists()) {
                    remotePath = "$repId/${v.id}.jpg"
                    if (!v.photoUploaded) {
                        val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                        Supabase.client.storage.from("visit-photos")
                            .upload(remotePath, bytes) { upsert = true }
                        dao.markPhotoUploaded(v.id)
                    }
                }
                Supabase.client.from("visits").upsert(v.toDto(repId, remotePath))
                dao.markVisitSynced(v.id)
            } catch (e: Exception) {
                android.util.Log.e("SYNC", "visit ${v.id} failed", e)
                allOk = false
            }
        }

        // 2. Orders, tarpor tader items
        for (o in dao.unsyncedOrders()) {
            try {
                Supabase.client.from("orders").upsert(o.toDto(repId))
                val items = dao.itemsForOrder(o.id).map { it.toDto() }
                if (items.isNotEmpty()) {
                    Supabase.client.from("order_items").upsert(items) {
                        onConflict = "id"
                        ignoreDuplicates = true
                    }
                }
                dao.markOrderSynced(o.id)
            } catch (e: Exception) {
                android.util.Log.e("SYNC", "order ${o.id} failed", e)
                allOk = false
            }
        }
        return allOk
    }
}