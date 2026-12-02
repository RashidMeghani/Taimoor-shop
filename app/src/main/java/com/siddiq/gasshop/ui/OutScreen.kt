package com.siddiq.gasshop.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import com.siddiq.gasshop.data.Status
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.siddiq.gasshop.data.Entry
import java.util.Calendar

/**
 * Inventory OUT form: for every item still in the shop choose how many are going out now, and when.
 * [onConfirm] receives one quantity per item of the entry (0 = nothing out for that item).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutScreen(entry: Entry, onConfirm: (qtys: List<Int>, outAt: Long, paid: Long) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    // Default: everything still in the shop goes out.
    val qtys = remember { mutableStateListOf<Int>().apply { addAll(entry.items.map { it.remaining }) } }
    var outAt by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var paid by rememberSaveable { mutableStateOf("") }
    val paidNow = paid.toLongOrNull() ?: 0L
    val partial = entry.items.indices.any { qtys[it] < entry.items[it].remaining }

    fun pickDateTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = outAt }
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, hh, mm ->
                val c = Calendar.getInstance().apply {
                    set(y, m, d, hh, mm, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                outAt = c.timeInMillis
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventory Out", fontWeight = FontWeight.Bold) },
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
            Text(entry.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(entry.mobile, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("How many of each item are going out now?", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            entry.items.forEachIndexed { i, item ->
                if (item.remaining > 0) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, fontSize = 17.sp)
                            Text("${item.remaining} in shop", fontSize = 12.sp, color = Color.Gray)
                        }
                        OutlinedButton(
                            onClick = { if (qtys[i] > 0) qtys[i] = qtys[i] - 1 },
                            modifier = Modifier.width(48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) { Text("-", fontSize = 20.sp) }
                        Text(
                            qtys[i].toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, modifier = Modifier.width(48.dp)
                        )
                        OutlinedButton(
                            onClick = { if (qtys[i] < item.remaining) qtys[i] = qtys[i] + 1 },
                            modifier = Modifier.width(48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) { Text("+", fontSize = 20.sp) }
                    }
                }
            }
            if (partial) {
                Text("Items not sent out stay in the shop (entry will show as partial out).", color = PartialBar, fontSize = 13.sp)
            }

            Text("Bill", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Text(
                "Estimated: ${formatMoney(entry.estimate)}   |   Paid so far: ${formatMoney(entry.paid)}   |   Due: ${formatMoney(entry.due)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = paid,
                    onValueChange = { paid = it.filter { c -> c.isDigit() }.take(9) },
                    label = { Text("Paid bill now (Rs)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { if (entry.due > 0) paid = entry.due.toString() }) { Text("Full due") }
            }
            if (entry.estimate > 0 || paidNow > 0) {
                Text("Balance after this: ${formatMoney(entry.due - paidNow)}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }

            Text("Date & time out", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            OutlinedButton(onClick = { pickDateTime() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.DateRange, null)
                Text("  " + formatDateTime(outAt))
            }

            Button(
                onClick = {
                    if (qtys.all { it == 0 }) {
                        Toast.makeText(context, "Choose at least one item to send out", Toast.LENGTH_SHORT).show()
                    } else {
                        onConfirm(qtys.toList(), outAt, paidNow)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OutBar),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) { Text("Save - Items Out", modifier = Modifier.padding(vertical = 6.dp)) }
        }
    }
}
