package com.siddiq.gasshop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.siddiq.gasshop.data.Entry
import com.siddiq.gasshop.data.Status

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    entry: Entry,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onInventoryOut: () -> Unit,
    onUndoOut: (Int) -> Unit,
    onDelete: () -> Unit,
    onAddPayment: (Long) -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var payDialog by remember { mutableStateOf(false) }
    var payText by remember { mutableStateOf("") }
    var showBill by remember { mutableStateOf(false) }
    val bar = statusBar(entry.status)
    val pending = entry.totalQty - entry.outQty

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Navy, titleContentColor = Color.White, navigationIconContentColor = Color.White
                )
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                when (entry.status) {
                    Status.IN_SHOP -> "IN SHOP - nothing out yet"
                    Status.PARTIAL -> "PARTIAL OUT - ${entry.outQty} of ${entry.totalQty} out"
                    Status.OUT -> "COMPLETED - all items out"
                },
                color = Color.White, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(bar).padding(12.dp)
            )
            Field("Customer", entry.name)
            Field("Mobile", entry.mobile)
            Field("Date & time in", formatDateTime(entry.inAt))
            if (entry.billNo.isNotBlank()) Field("Bill number", entry.billNo)
            if (entry.rackNo.isNotBlank()) Field("Rack number", entry.rackNo)
            if (entry.details.isNotBlank()) Field("Details", entry.details)
            if (entry.billImage.isNotBlank()) {
                Text("Manual bill photo (tap to enlarge)", fontSize = 12.sp, color = Color.Gray)
                BillThumb(
                    entry.billImage,
                    Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(8.dp)).clickable { showBill = true }
                )
            }

            Text("Items", fontSize = 12.sp, color = Color.Gray)
            entry.items.forEachIndexed { index, item ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .background(statusBg(if (item.isOut) Status.OUT else if (item.outQty > 0) Status.PARTIAL else Status.IN_SHOP)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.label, fontSize = 17.sp)
                        Text(
                            if (item.outs.isEmpty()) "In shop" else item.outs.joinToString("\n") { "${it.qty} out - " + formatDateTime(it.at) } + (if (item.remaining > 0) "\n${item.remaining} still in shop" else ""),
                            fontSize = 12.sp, color = if (item.isOut) OutBar else if (item.outQty > 0) PartialBar else InShopBar
                        )
                    }
                    if (item.outQty > 0) TextButton(onClick = { onUndoOut(index) }) { Text("Undo last") }
                }
            }

            Text("Bill", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
            Field("Estimated bill", formatMoney(entry.estimate))
            if (entry.advance > 0) {
                Text("Advance paid ${formatMoney(entry.advance)} - ${formatDateTime(entry.inAt)}", fontSize = 15.sp)
            }
            entry.payments.forEach { p ->
                Text("Paid ${formatMoney(p.amount)} - ${formatDateTime(p.at)}", fontSize = 15.sp)
            }
            Text("Total paid: ${formatMoney(entry.paid)}", fontSize = 17.sp)
            Text(
                if (entry.due >= 0) "Balance due: ${formatMoney(entry.due)}" else "Paid extra: ${formatMoney(-entry.due)}",
                fontSize = 18.sp, fontWeight = FontWeight.Bold,
                color = if (entry.due > 0) Color(0xFFD32F2F) else OutBar
            )
            OutlinedButton(onClick = { payDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Add payment") }

            if (pending > 0) {
                Button(
                    onClick = onInventoryOut,
                    colors = ButtonDefaults.buttonColors(containerColor = OutBar),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Inventory OUT ($pending left in shop)", modifier = Modifier.padding(vertical = 6.dp)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("Edit") }
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                    modifier = Modifier.weight(1f)
                ) { Text("Delete") }
            }
        }
    }

    if (showBill && entry.billImage.isNotBlank()) BillViewer(entry.billImage) { showBill = false }

    if (payDialog) {
        AlertDialog(
            onDismissRequest = { payDialog = false },
            title = { Text("Add payment") },
            text = {
                OutlinedTextField(
                    value = payText,
                    onValueChange = { payText = it.filter { c -> c.isDigit() }.take(9) },
                    label = { Text("Amount paid (Rs)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = payText.toLongOrNull() ?: 0L
                    if (v > 0) onAddPayment(v)
                    payDialog = false; payText = ""
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { payDialog = false; payText = "" }) { Text("Cancel") } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this entry?") },
            text = { Text("This cannot be undone.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Field(label: String, value: String) {
    Column {
        Text(label, fontSize = 12.sp, color = Color.Gray)
        Text(value, fontSize = 18.sp)
    }
}
