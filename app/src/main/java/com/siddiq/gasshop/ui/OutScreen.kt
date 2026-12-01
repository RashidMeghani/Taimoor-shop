package com.siddiq.gasshop.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.siddiq.gasshop.data.Entry
import java.util.Calendar

/** Inventory OUT form: pick which items are going out, and when. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutScreen(entry: Entry, onConfirm: (indexes: List<Int>, outAt: Long) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val pendingIdx = entry.items.indices.filter { !entry.items[it].isOut }
    val selected = remember { mutableStateListOf<Int>().apply { addAll(pendingIdx) } }
    var outAt by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }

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
            Text(entry.mobile, color = Color(0xFF455A64))
            Text("Select the items going out now", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            pendingIdx.forEach { i ->
                Row(
                    Modifier.fillMaxWidth().clickable { if (i in selected) selected.remove(i) else selected.add(i) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = i in selected, onCheckedChange = null)
                    Text("  " + entry.items[i].title, fontSize = 17.sp, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
            if (selected.size < pendingIdx.size) {
                Text("Items not selected stay in the shop (entry will show as partial out).", color = PartialBar, fontSize = 13.sp)
            }

            Text("Date & time out", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            OutlinedButton(onClick = { pickDateTime() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.DateRange, null)
                Text("  " + formatDateTime(outAt))
            }

            Button(
                onClick = {
                    if (selected.isEmpty()) {
                        Toast.makeText(context, "Select at least one item", Toast.LENGTH_SHORT).show()
                    } else {
                        onConfirm(selected.toList(), outAt)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OutBar),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) { Text("Save - Items Out", modifier = Modifier.padding(vertical = 6.dp)) }
        }
    }
}
