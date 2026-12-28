package com.numera.calc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.numera.calc.engine.*
import com.numera.calc.model.CalcMode
import com.numera.calc.model.CalcSettings
import com.numera.calc.ui.theme.LocalNumeraColors

private enum class CatalogTab(val label: String) {
    ALL("All (${CatalogDatabase.ALL_ENTRIES.size})"),
    CONSTANTS("47 Constants"),
    CONVERSIONS("40 Units")
}

@Composable
fun CatalogDialog(
    settings: CalcSettings,
    onInsertToken: (String) -> Unit,
    onInsertNumericValue: (String) -> Unit,
    onJumpToMode: (CalcMode) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalNumeraColors.current
    var activeTab by remember { mutableStateOf(CatalogTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CatalogCategory?>(null) }
    var unitInputValue by remember { mutableStateOf("1") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(16.dp))
                .background(c.chassisBg)
                .border(1.5.dp, c.dpadBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("CATALOG", color = c.shiftAmber, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text(
                        "${CatalogDatabase.ALL_ENTRIES.size} Functions · 47 CODATA Constants · 40 Unit Conversions",
                        color = c.lcdSubtleInk,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("CLOSE", color = c.keyNumberText, fontWeight = FontWeight.Bold)
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search functions, constants (c, h, G, N_A), units (mile, °F)...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
            )

            // Main Tabs
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CatalogTab.entries.forEach { tab ->
                    val sel = tab == activeTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) c.shiftAmber else c.keySciBg)
                            .clickable { activeTab = tab }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(tab.label, color = if (sel) c.chassisBg else c.keyNumberText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            when (activeTab) {
                CatalogTab.ALL -> {
                    // Category Filter Strip
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        FilterChipPill("All", selectedCategory == null) { selectedCategory = null }
                        CatalogCategory.entries.forEach { cat ->
                            FilterChipPill(cat.label, selectedCategory == cat) { selectedCategory = cat }
                        }
                    }

                    val filtered = remember(searchQuery, selectedCategory) {
                        CatalogDatabase.search(searchQuery, selectedCategory)
                    }
                    Text("${filtered.size} matching entries", color = c.lcdSubtleInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace)

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(filtered, key = { it.id }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.keySciBg)
                                    .clickable {
                                        when {
                                            entry.tokenAvailable() -> onInsertToken(entry.insertToken!!)
                                            entry.numericValue != null -> onInsertNumericValue(entry.numericValue)
                                            entry.targetMode != null -> onJumpToMode(entry.targetMode)
                                        }
                                        onDismiss()
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, color = c.keyNumberText, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.description, color = c.lcdSubtleInk, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(c.keyOpBg)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(entry.symbol.take(12), color = c.shiftAmber, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                CatalogTab.CONSTANTS -> {
                    val q = searchQuery.trim().lowercase()
                    val filteredConst = remember(q) {
                        CatalogDatabase.SCIENTIFIC_CONSTANTS.filter {
                            q.isEmpty() || it.name.lowercase().contains(q) || it.symbol.lowercase().contains(q) || it.group.lowercase().contains(q)
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filteredConst, key = { it.id }) { sc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.keySciBg)
                                    .clickable {
                                        onInsertNumericValue(sc.value)
                                        onDismiss()
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sc.id}. ${sc.name}", color = c.keyNumberText, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text("${sc.group} · ${sc.value} ${sc.unit}", color = c.lcdSubtleInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(c.keyOpBg)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(sc.symbol, color = c.shiftAmber, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                CatalogTab.CONVERSIONS -> {
                    OutlinedTextField(
                        value = unitInputValue,
                        onValueChange = { unitInputValue = it },
                        label = { Text("Value to Convert (tap any row to insert converted result)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                    )
                    val inputNum = unitInputValue.trim().toDoubleOrNull() ?: 1.0
                    val q = searchQuery.trim().lowercase()
                    val filteredUnits = remember(q) {
                        CatalogDatabase.UNIT_CONVERSIONS.filter {
                            q.isEmpty() || it.label.lowercase().contains(q) || it.category.lowercase().contains(q)
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(filteredUnits, key = { it.id }) { uc ->
                            val converted = uc.convert(inputNum)
                            val displayOut = FormatEngine.formatDouble(converted, settings)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.keySciBg)
                                    .clickable {
                                        onInsertNumericValue(converted.toString())
                                        onDismiss()
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${uc.id}. ${uc.label}", color = c.shiftAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text(uc.category, color = c.lcdSubtleInk, fontSize = 10.sp)
                                }
                                Text(
                                    text = "$displayOut ${uc.toUnit}",
                                    color = c.keyNumberText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun CatalogEntry.tokenAvailable(): Boolean = !insertToken.isNullOrBlank()

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalNumeraColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.keyOpBg else c.keySciBg)
            .border(1.dp, if (selected) c.shiftAmber else c.dpadBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, color = c.keyNumberText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    }
}
