package com.example.fieldsales.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.fieldsales.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel, onShopClick: (String) -> Unit) {
    val shops by vm.shops.collectAsState()
    val pending by vm.pending.collectAsState()

    LaunchedEffect(Unit) { vm.refreshCatalog() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shops") },
                actions = {
                    TextButton(onClick = { vm.syncNow() }) { Text(if (vm.syncing) "Syncing…" else "Sync") }
                    TextButton(onClick = { vm.logout() }) { Text("Logout") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            Text(
                if (pending == 0) "All data synced" else "$pending item(s) waiting to sync",
                modifier = Modifier.padding(16.dp),
                color = if (pending == 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
            LazyColumn {
                items(shops, key = { it.id }) { shop ->
                    ListItem(
                        headlineContent = { Text(shop.name) },
                        supportingContent = { Text(shop.address ?: "") },
                        modifier = Modifier.clickable { onShopClick(shop.id) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}