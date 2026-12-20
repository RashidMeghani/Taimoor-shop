package com.siddiq.gasshop.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.core.content.FileProvider
import com.siddiq.gasshop.data.BillImages
import java.io.File
import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import com.siddiq.gasshop.data.Entry
import com.siddiq.gasshop.data.Item
import com.siddiq.gasshop.data.ItemType
import com.siddiq.gasshop.data.MACHINE_KINDS
import com.siddiq.gasshop.data.REGULATOR_GASES
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(initial: Entry?, onSave: (Entry) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var mobile by rememberSaveable { mutableStateOf(initial?.mobile ?: "") }
    var type by rememberSaveable { mutableStateOf(ItemType.GAS_CUTTER.name) }
    var sub by rememberSaveable { mutableStateOf("") }
    var other by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("1") }
    var details by rememberSaveable { mutableStateOf(initial?.details ?: "") }
    var billNo by rememberSaveable { mutableStateOf(initial?.billNo ?: "") }
    var rackNo by rememberSaveable { mutableStateOf(initial?.rackNo ?: "") }
    var billImage by rememberSaveable { mutableStateOf(initial?.billImage ?: "") }
    var captureName by rememberSaveable { mutableStateOf("") }
    var showBill by remember { mutableStateOf(false) }
    var advance by rememberSaveable { mutableStateOf(initial?.advance?.takeIf { it > 0 }?.toString() ?: "") }
    var estimate by rememberSaveable { mutableStateOf(initial?.estimate?.takeIf { it > 0 }?.toString() ?: "") }
    var inAt by rememberSaveable { mutableLongStateOf(initial?.inAt ?: System.currentTimeMillis()) }
    val itemType = ItemType.from(type)
    if (showBill && billImage.isNotBlank()) BillViewer(billImage) { showBill = false }
    val items = remember { mutableStateListOf<Item>().apply { initial?.let { addAll(it.items) } } }

    /** Builds the item currently chosen in the picker, or returns an error text. */
    fun currentItem(): Pair<Item?, String?> {
        val err = when {
            (qty.toIntOrNull() ?: 0) < 1 -> "Enter quantity (1 or more)"
            itemType == ItemType.GAS_REGULATOR && sub !in REGULATOR_GASES -> "Select the gas type"
            itemType == ItemType.CUTTING_MACHINE && sub !in MACHINE_KINDS -> "Select straight or profile"
            itemType == ItemType.OTHER && other.isBlank() -> "Enter the item name"
            else -> null
        }
        if (err != null) return Pair(null, err)
        return Pair(
            Item(
                itemType = itemType,
                subType = if (itemType == ItemType.GAS_REGULATOR || itemType == ItemType.CUTTING_MACHINE) sub else "",
                otherName = if (itemType == ItemType.OTHER) other.trim() else "",
                qty = qty.toInt(),
            ),
            null
        )
    }

    fun pickDateTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = inAt }
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, hh, mm ->
                val c = Calendar.getInstance().apply {
                    set(y, m, d, hh, mm, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                inAt = c.timeInMillis
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    fun addCurrentItem() {
        val (item, err) = currentItem()
        if (item == null) {
            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
        } else {
            items.add(item)
            other = ""
            qty = "1"
        }
    }

    /** Uses a newly added photo; a photo added earlier in this same form but not saved is discarded. */
    fun useImage(newName: String?) {
        if (newName == null) {
            Toast.makeText(context, "Could not use that picture", Toast.LENGTH_SHORT).show()
            return
        }
        if (billImage.isNotBlank() && billImage != initial?.billImage) BillImages.delete(context, billImage)
        billImage = newName
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = File(File(context.cacheDir, "capture"), captureName)
        if (ok) useImage(BillImages.saveFromFile(context, f))
        f.delete()
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) useImage(BillImages.saveFromUri(context, uri))
    }

    // Picks one phone number from the contacts. No contacts permission is needed: Android
    // only hands over the single contact the operator chooses.
    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri = res.data?.data
        if (res.resultCode == Activity.RESULT_OK && uri != null) {
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
                    null, null, null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        mobile = (c.getString(0) ?: "").filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' || ch == '-' }
                        if (name.isBlank()) name = c.getString(1) ?: ""
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Could not read the contact", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun pickContact() {
        try {
            contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
        } catch (e: Exception) {
            Toast.makeText(context, "Contacts app not available", Toast.LENGTH_SHORT).show()
        }
    }

    fun takePhoto() {
        try {
            captureName = "cap_${System.currentTimeMillis()}.jpg"
            val f = File(File(context.cacheDir, "capture").apply { mkdirs() }, captureName)
            camera.launch(FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f))
        } catch (e: Exception) {
            Toast.makeText(context, "Camera not available: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun save() {
        val digits = mobile.filter { it.isDigit() }
        if (name.isBlank()) { Toast.makeText(context, "Enter customer name", Toast.LENGTH_SHORT).show(); return }
        if (digits.length < 7) { Toast.makeText(context, "Enter a valid mobile number", Toast.LENGTH_SHORT).show(); return }
        val finalItems = ArrayList(items)
        if (finalItems.isEmpty()) {
            val (item, err) = currentItem()
            if (item == null) { Toast.makeText(context, err, Toast.LENGTH_SHORT).show(); return }
            finalItems.add(item)
        }
        if (initial != null && initial.billImage.isNotBlank() && initial.billImage != billImage) {
            BillImages.delete(context, initial.billImage)
        }
        onSave(Entry(id = initial?.id ?: 0, name = name.trim(), mobile = mobile.trim(), inAt = inAt, items = finalItems, estimate = estimate.toLongOrNull() ?: 0L, payments = initial?.payments ?: emptyList(), advance = advance.toLongOrNull() ?: 0L, billNo = billNo.trim(), rackNo = rackNo.trim(), billImage = billImage, details = details.trim()))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initial == null) "New Inventory" else "Edit Inventory", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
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
            OutlinedTextField(
                value = name, onValueChange = { name = it }, label = { Text("Customer name") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = mobile, onValueChange = { mobile = it.filter { c -> c.isDigit() || c == '+' || c == ' ' || c == '-' } },
                label = { Text("Mobile number") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = { pickContact() }) { Text("Choose number from contacts") }

            Text("Items for repair", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            items.forEachIndexed { index, it ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}. ${it.label}", modifier = Modifier.weight(1f))
                    IconButton(onClick = { items.removeAt(index) }) { Icon(Icons.Default.Clear, "Remove item") }
                }
            }
            Text("Choose item type, then tap Add item", color = Color.Gray)
            ItemType.values().forEach { t ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        type = t.name
                        sub = when (t) {
                            ItemType.GAS_REGULATOR -> REGULATOR_GASES.first()
                            ItemType.CUTTING_MACHINE -> MACHINE_KINDS.first()
                            else -> ""
                        }
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = itemType == t, onClick = null)
                    Text(t.label, modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp))
                }
            }

            if (itemType == ItemType.GAS_REGULATOR) {
                Text("Regulator gas")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    REGULATOR_GASES.forEach { g ->
                        FilterChip(selected = sub == g, onClick = { sub = g }, label = { Text(g) })
                    }
                }
            }
            if (itemType == ItemType.CUTTING_MACHINE) {
                Text("Machine type")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MACHINE_KINDS.forEach { k ->
                        FilterChip(selected = sub == k, onClick = { sub = k }, label = { Text(k) })
                    }
                }
            }
            if (itemType == ItemType.OTHER) {
                OutlinedTextField(
                    value = other, onValueChange = { other = it }, label = { Text("Item name") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = qty,
                onValueChange = { qty = it.filter { c -> c.isDigit() }.take(4) },
                label = { Text("Quantity") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(onClick = { addCurrentItem() }, modifier = Modifier.fillMaxWidth()) { Text("+ Add item to this entry") }

            Text("Date & time in", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            OutlinedButton(onClick = { pickDateTime() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.DateRange, null)
                Text("  " + formatDateTime(inAt))
            }

            OutlinedTextField(
                value = billNo, onValueChange = { billNo = it }, label = { Text("Bill number") },
                singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
            OutlinedTextField(
                value = rackNo, onValueChange = { rackNo = it }, label = { Text("Rack number") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = estimate,
                onValueChange = { estimate = it.filter { c -> c.isDigit() }.take(9) },
                label = { Text("Estimated bill (Rs)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )

            OutlinedTextField(
                value = advance,
                onValueChange = { advance = it.filter { c -> c.isDigit() }.take(9) },
                label = { Text("Advance paid (Rs)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = details, onValueChange = { details = it },
                label = { Text("Details / comments (fault, parts, notes)") },
                minLines = 3, maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Photo of manual bill", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            if (billImage.isNotBlank()) {
                BillThumb(
                    billImage,
                    Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(8.dp)).clickable { showBill = true }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { takePhoto() }, modifier = Modifier.weight(1f)) { Text("Retake") }
                    OutlinedButton(onClick = { gallery.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("Choose") }
                    OutlinedButton(
                        onClick = {
                            if (billImage != initial?.billImage) BillImages.delete(context, billImage)
                            billImage = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Remove") }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { takePhoto() }, modifier = Modifier.weight(1f)) { Text("Take photo") }
                    OutlinedButton(onClick = { gallery.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("From gallery") }
                }
            }

            Button(
                onClick = { save() },
                colors = ButtonDefaults.buttonColors(containerColor = Orange),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) { Text("Save", modifier = Modifier.padding(vertical = 6.dp)) }
        }
    }
}
