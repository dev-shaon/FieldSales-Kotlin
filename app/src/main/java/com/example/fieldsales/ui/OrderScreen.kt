package com.example.fieldsales.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.fieldsales.data.ProductEntity
import com.example.fieldsales.data.ShopEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderScreen(
    shop: ShopEntity,
    products: List<ProductEntity>,
    onSave: (Map<String, Int>) -> Unit,
    onSkip: () -> Unit
) {
    val qty = remember { mutableStateMapOf<String, Int>() }
    val total = products.sumOf { (qty[it.id] ?: 0) * it.price }
    val itemCount = qty.values.sum()

    BackHandler { onSkip() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order: ${shop.name}") },
                actions = { TextButton(onClick = onSkip) { Text("Skip") } }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.padding(16.dp)) {
                    Text("Total: Tk ${"%.2f".format(total)}", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onSave(qty.filterValues { it > 0 }.toMap()) },
                        enabled = itemCount > 0,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save order") }
                }
            }
        }
    ) { padding ->
        if (products.isEmpty()) {
            Text("No products. Open Home once with internet to download the catalog.",
                modifier = Modifier.padding(padding).padding(16.dp))
        } else {
            LazyColumn(Modifier.padding(padding)) {
                items(products, key = { it.id }) { p ->
                    val q = qty[p.id] ?: 0
                    ListItem(
                        headlineContent = { Text(p.name) },
                        supportingContent = { Text("Tk ${"%.2f".format(p.price)}") },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { if (q > 0) qty[p.id] = q - 1 },
                                    enabled = q > 0
                                ) { Text("-") }
                                Text("$q", modifier = Modifier.padding(horizontal = 12.dp))
                                OutlinedButton(onClick = { qty[p.id] = q + 1 }) { Text("+") }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}