package com.example.fieldsales

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fieldsales.ui.CheckInScreen
import com.example.fieldsales.ui.HomeScreen
import com.example.fieldsales.ui.LoginScreen
import com.example.fieldsales.ui.OrderScreen
import com.example.fieldsales.ui.theme.FieldSalesAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FieldSalesAppTheme {
                val vm: AppViewModel = viewModel()
                val context = LocalContext.current
                val shops by vm.shops.collectAsState()
                val products by vm.products.collectAsState()

                // rememberSaveable: camera খোলার সময় process মরলেও screen ফেরত আসে
                var selectedShopId by rememberSaveable { mutableStateOf<String?>(null) }
                var visitId by rememberSaveable { mutableStateOf<String?>(null) }
                var orderStage by rememberSaveable { mutableStateOf(false) }

                fun reset() {
                    selectedShopId = null
                    visitId = null
                    orderStage = false
                }

                val shop = shops.find { it.id == selectedShopId }

                when {
                    vm.userId == null -> LoginScreen(vm)

                    shop != null && orderStage -> {
                        OrderScreen(
                            shop = shop,
                            products = products,
                            onSave = { qty ->
                                vm.saveOrder(shop, visitId, qty, products) {
                                    Toast.makeText(context, "Order saved", Toast.LENGTH_SHORT).show()
                                    reset()
                                }
                            },
                            onSkip = { reset() }
                        )
                    }

                    shop != null -> {
                        BackHandler { reset() }
                        CheckInScreen(
                            shop = shop,
                            onSave = { loc, photo ->
                                vm.saveVisit(shop, loc, photo) { id ->
                                    Toast.makeText(context, "Visit saved", Toast.LENGTH_SHORT).show()
                                    visitId = id
                                    orderStage = true
                                }
                            },
                            onBack = { reset() }
                        )
                    }

                    else -> HomeScreen(vm, onShopClick = { selectedShopId = it })
                }
            }
        }
    }
}