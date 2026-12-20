package com.siddiq.gasshop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.siddiq.gasshop.data.Entry
import com.siddiq.gasshop.data.Status

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    entries: List<Entry>,
    searchByMobile: Boolean,
    onAdd: () -> Unit,
    onOpen: (Entry) -> Unit,
    onSettings: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(0) } // 0 all, 1 in shop, 2 partial, 3 out

    val q = query.trim()
    val shown = entries.filter { e ->
        val matches = when {
            q.isEmpty() -> true
            searchByMobile -> e.mobile.contains(q)
            else -> e.name.contains(q, ignoreCase = true)
        }
        matches && when (filter) {
            1 -> e.status == Status.IN_SHOP
            2 -> e.status == Status.PARTIAL
            3 -> e.status == Status.OUT
            else -> true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventories", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Navy, titleContentColor = Color.White, actionIconContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, containerColor = Orange, contentColor = Color.White) {
                Icon(Icons.Default.Add, "Add inventory")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Clear, "Clear") }
                },
                placeholder = { Text(if (searchByMobile) "Search by mobile number" else "Search by customer name") },
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp)
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = filter == 0, onClick = { filter = 0 }, label = { Text("All (${entries.size})") })
                Box(Modifier.width(6.dp))
                FilterChip(
                    selected = filter == 1, onClick = { filter = 1 },
                    label = { Text("In shop (${entries.count { it.status == Status.IN_SHOP }})") }
                )
                Box(Modifier.width(6.dp))
                FilterChip(
                    selected = filter == 2, onClick = { filter = 2 },
                    label = { Text("Partial (${entries.count { it.status == Status.PARTIAL }})") }
                )
                Box(Modifier.width(6.dp))
                FilterChip(
                    selected = filter == 3, onClick = { filter = 3 },
                    label = { Text("Completed (${entries.count { it.status == Status.OUT }})") }
                )
            }
            if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (entries.isEmpty()) "No entries yet.\nTap + to add the first one." else "Nothing found.",
                        color = Color.Gray, fontSize = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 88.dp)
                ) {
                    items(shown, key = { it.id }) { e -> EntryCard(e) { onOpen(e) } }
                }
            }
        }
    }
}

@Composable
fun EntryCard(e: Entry, onClick: () -> Unit) {
    val bg = statusBg(e.status)
    val bar = statusBar(e.status)
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = bg, contentColor = MaterialTheme.colorScheme.onSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(7.dp).fillMaxHeight().background(bar))
            Column(Modifier.padding(12.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Box(Modifier.size(9.dp).background(bar, CircleShape))
                    Text("  " + statusLabel(e.status), color = bar, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Text(e.mobile, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (e.billNo.isNotBlank() || e.rackNo.isNotBlank()) {
                    Text(
                        listOfNotNull(
                            e.billNo.takeIf { it.isNotBlank() }?.let { "Bill $it" },
                            e.rackNo.takeIf { it.isNotBlank() }?.let { "Rack $it" }
                        ).joinToString("   |   "),
                        fontSize = 13.sp, fontWeight = FontWeight.Medium
                    )
                }
                if (e.details.isNotBlank()) {
                    Text(
                        e.details, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                e.items.forEach { item ->
                    Text(
                        (if (item.isOut) "\u2713 " else "\u2022 ") + item.label,
                        fontSize = 15.sp,
                        color = if (item.isOut) (if (LocalDark.current) Color(0xFF81C784) else Color(0xFF2E7D32)) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (e.estimate > 0 || e.paid > 0) {
                    Text(
                        "Est. ${formatMoney(e.estimate)}  |  Paid ${formatMoney(e.paid)}  |  Due ${formatMoney(e.due)}",
                        fontSize = 12.sp, fontWeight = FontWeight.Medium,
                        color = if (e.due > 0) Color(0xFFD32F2F) else (if (LocalDark.current) Color(0xFF81C784) else Color(0xFF2E7D32)),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Text(
                    "In: ${formatDateTime(e.inAt)}  |  Out: ${e.outQty} of ${e.totalQty}",
                    fontSize = 12.sp, color = Color(0xFF607D8B), modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
