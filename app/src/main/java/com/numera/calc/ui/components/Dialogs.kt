package com.numera.calc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numera.calc.ast.MathAstSerializer
import com.numera.calc.engine.FormatEngine
import com.numera.calc.model.HistoryRecord
import com.numera.calc.model.VariableStore
import com.numera.calc.ui.theme.LocalNumeraColors

@Composable
fun VariablesDialog(
    variables: VariableStore,
    storeMode: Boolean,
    onSelectVariable: (String) -> Unit,
    onStoreVariable: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalNumeraColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.chassisBg,
        title = {
            Text(
                text = if (storeMode) "Store Result into Variable" else "Variables (Tap to Insert / STO to Save)",
                color = c.keyNumberText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Ans = ${FormatEngine.buildFormats(variables.ans).firstOrNull()?.plainText ?: "0"}",
                    color = c.shiftAmber,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
                VariableStore.USER_VARS.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { name ->
                            val value = variables.values[name]
                            val formatted = value?.let {
                                FormatEngine.buildFormats(it).firstOrNull()?.plainText
                            } ?: "0"
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.keySciBg)
                                    .clickable {
                                        if (storeMode) onStoreVariable(name) else onSelectVariable(name)
                                    }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(name, color = c.shiftAmber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(formatted, color = c.keyNumberText, fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = c.shiftAmber) } },
        dismissButton = { TextButton(onClick = onClearAll) { Text("Clear Memory", color = c.errorText) } }
    )
}

@Composable
fun FunctionsDialog(
    variables: VariableStore,
    onInsertCall: (String) -> Unit,
    onSaveCurrentAsFx: () -> Unit,
    onSaveCurrentAsGx: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalNumeraColors.current
    val fxDisplay = remember(variables.fxExpression) {
        if (variables.fxExpression.isBlank()) "Not defined"
        else MathAstSerializer.deserializeRow(variables.fxExpression).toPlainString()
    }
    val gxDisplay = remember(variables.gxExpression) {
        if (variables.gxExpression.isBlank()) "Not defined"
        else MathAstSerializer.deserializeRow(variables.gxExpression).toPlainString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.chassisBg,
        title = { Text("Function Memory f(x), g(x)", color = c.keyNumberText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Type an expression using 'x' on the main screen, then tap 'Set from Display'.", color = c.lcdSubtleInk, fontSize = 12.sp)
                FunctionCard("f(x)", fxDisplay, onInsert = { onInsertCall("f") }, onSet = onSaveCurrentAsFx)
                FunctionCard("g(x)", gxDisplay, onInsert = { onInsertCall("g") }, onSet = onSaveCurrentAsGx)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = c.shiftAmber) } }
    )
}

@Composable
private fun FunctionCard(label: String, definition: String, onInsert: () -> Unit, onSet: () -> Unit) {
    val c = LocalNumeraColors.current
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(c.keySciBg).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("$label = $definition", color = c.keyNumberText, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onInsert,
                colors = ButtonDefaults.buttonColors(containerColor = c.keyOpBg),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) { Text("Insert $label", fontSize = 12.sp) }
            OutlinedButton(
                onClick = onSet,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) { Text("Set from Display", color = c.shiftAmber, fontSize = 12.sp) }
        }
    }
}

/**
 * Persistent Multi-Replay History with real-time Expression Search & Tap-to-Copy.
 */
@Composable
fun HistoryDialog(
    records: List<HistoryRecord>,
    onLoadRecord: (HistoryRecord) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalNumeraColors.current
    val clipboard = LocalClipboardManager.current
    var searchQuery by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    val filtered = remember(records, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) records
        else records.filter {
            it.expressionDisplay.lowercase().contains(q) || it.resultDisplay.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.chassisBg,
        title = {
            Column {
                Text("Multi-Replay History (${records.size})", color = c.keyNumberText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                copiedNotice?.let {
                    Text(it, color = c.shiftAmber, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search expressions or results...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp, fontFamily = FontFamily.Monospace, color = c.keyNumberText)
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = if (records.isEmpty()) "No saved calculations yet." else "No matching history entries.",
                        color = c.lcdSubtleInk,
                        fontSize = 13.sp
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.keySciBg)
                                    .border(0.5.dp, c.dpadBorder, RoundedCornerShape(8.dp))
                                    .clickable { onLoadRecord(item) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(item.expressionDisplay, color = c.lcdSubtleInk, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                                Text("= ${item.resultDisplay}", color = c.keyNumberText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Replay",
                                        color = c.shiftAmber,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { onLoadRecord(item) }
                                    )
                                    Text(
                                        text = "Copy Expr",
                                        color = c.keyOpText,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            clipboard.setText(AnnotatedString(item.expressionDisplay))
                                            copiedNotice = "Copied expression to clipboard"
                                        }
                                    )
                                    Text(
                                        text = "Copy Result",
                                        color = c.keyOpText,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            clipboard.setText(AnnotatedString(item.resultDisplay))
                                            copiedNotice = "Copied '${item.resultDisplay}'"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = c.shiftAmber) } },
        dismissButton = {
            if (records.isNotEmpty()) {
                TextButton(onClick = onClearHistory) { Text("Clear All", color = c.errorText) }
            }
        }
    )
}
