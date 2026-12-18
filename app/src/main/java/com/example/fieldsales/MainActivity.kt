package com.example.fieldsales

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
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

                var selectedShopId by remember { mutableStateOf<String?>(null) }
                // check-in hoye gele (shopId, visitId) ekhane thake, order screen dekhay
                var orderFor by remember { mutableStateOf<Pair<String, String>?>(null) }

                val shop = shops.find { it.id == selectedShopId }
                val orderShop = shops.find { it.id == orderFor?.first }

                when {
                    vm.userId == null -> LoginScreen(vm)

                    orderShop != null -> OrderScreen(
                        shop = orderShop,
                        products = products,
                        onSave = { qty ->
                            vm.saveOrder(orderShop, orderFor?.second, qty, products) {
                                Toast.makeText(context, "Order saved", Toast.LENGTH_SHORT).show()
                                orderFor = null
                            }
                        },
                        onSkip = { orderFor = null }
                    )

                    shop != null -> {
                        BackHandler { selectedShopId = null }
                        CheckInScreen(
                            shop = shop,
                            onSave = { loc, photo ->
                                vm.saveVisit(shop, loc, photo) { visitId ->
                                    Toast.makeText(context, "Visit saved", Toast.LENGTH_SHORT).show()
                                    orderFor = shop.id to visitId
                                    selectedShopId = null
                                }
                            },
                            onBack = { selectedShopId = null }
                        )
                    }

                    else -> HomeScreen(vm, onShopClick = { selectedShopId = it })
                }
            }
        }
    }
}