package com.example.fieldsales

import android.app.Application
import android.location.Location
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fieldsales.data.AppDb
import com.example.fieldsales.data.AuthRepository
import com.example.fieldsales.data.CatalogRepository
import com.example.fieldsales.data.MAX_DISTANCE_M
import com.example.fieldsales.data.OrderEntity
import com.example.fieldsales.data.OrderItemEntity
import com.example.fieldsales.data.ProductEntity
import com.example.fieldsales.data.ShopEntity
import com.example.fieldsales.data.Supabase
import com.example.fieldsales.data.SyncRepository
import com.example.fieldsales.data.VisitEntity
import com.example.fieldsales.data.distanceMeters
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.util.UUID

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDb.get(app)
    private val catalog = CatalogRepository(db)
    private val auth = AuthRepository(app)
    private val sync = SyncRepository(db)
    private val syncMutex = Mutex()

    var userId by mutableStateOf(auth.savedUserId())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var syncing by mutableStateOf(false)
        private set
    var catalogStatus by mutableStateOf("")
        private set

    val shops = db.dao().shops()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pending = db.dao().pendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val products = db.dao().products()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Network ফিরলে auto sync
    private val cm = app.getSystemService(ConnectivityManager::class.java)
    private val netCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { syncNow() }
    }

    init {
        try { cm.registerDefaultNetworkCallback(netCallback) } catch (_: Exception) {}
    }

    override fun onCleared() {
        try { cm.unregisterNetworkCallback(netCallback) } catch (_: Exception) {}
        super.onCleared()
    }

    fun syncNow() {
        val uid = userId ?: return
        viewModelScope.launch {
            if (!syncMutex.tryLock()) return@launch   // আগেই চলছে
            syncing = true
            try {
                // ফোনে সংরক্ষিত session লোড হওয়া পর্যন্ত অপেক্ষা
                Supabase.client.auth.awaitInitialization()
                sync.syncAll(uid)
            } catch (e: Exception) {
                android.util.Log.e("SYNC", "syncNow failed", e)
            } finally {
                syncing = false
                syncMutex.unlock()
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            loading = true
            error = null
            auth.login(email.trim(), password)
                .onSuccess {
                    userId = it
                    catalogStatus = catalog.refresh()
                    syncNow()
                }
                .onFailure {
                    android.util.Log.e("LOGIN", "failed", it)
                    error = "Login failed: ${it.message}"
                }
            loading = false
        }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            catalogStatus = "Loading..."
            catalogStatus = catalog.refresh()
            syncNow()
        }
    }

    fun logout() {
        viewModelScope.launch {
            auth.logout()
            userId = null
            catalogStatus = ""
        }
    }

    fun saveVisit(shop: ShopEntity, loc: Location, photoPath: String, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val dist = distanceMeters(loc.latitude, loc.longitude, shop.lat, shop.lng)
            val mock = if (Build.VERSION.SDK_INT >= 31) loc.isMock
            else @Suppress("DEPRECATION") loc.isFromMockProvider
            val visit = VisitEntity(
                shopId = shop.id,
                lat = loc.latitude, lng = loc.longitude,
                distanceM = dist,
                flagged = dist > MAX_DISTANCE_M || mock,
                photoLocalPath = photoPath,
                capturedAt = System.currentTimeMillis()
            )
            db.dao().insertVisit(visit)
            onSaved(visit.id)
            syncNow()
        }
    }

    fun saveOrder(
        shop: ShopEntity,
        visitId: String?,
        qty: Map<String, Int>,
        products: List<ProductEntity>,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val orderId = UUID.randomUUID().toString()
            val items = products
                .filter { (qty[it.id] ?: 0) > 0 }
                .map {
                    OrderItemEntity(
                        orderId = orderId,
                        productId = it.id,
                        productName = it.name,
                        qty = qty.getValue(it.id),
                        clientPrice = it.price
                    )
                }
            val total = items.sumOf { it.qty * it.clientPrice }
            db.dao().insertOrderWithItems(
                OrderEntity(
                    id = orderId, shopId = shop.id, visitId = visitId,
                    createdAt = System.currentTimeMillis(), total = total
                ),
                items
            )
            onSaved()
            syncNow()
        }
    }
}