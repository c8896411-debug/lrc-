package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.LrcLine
import com.example.parser.LrcParser

@Composable
fun LrcEditorDialog(
    currentLrcText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onImportLrcFile: () -> Unit,
    onLoadDefaultSample: () -> Unit
) {
    var lrcInput by remember { mutableStateOf(currentLrcText) }
    var isRawEditMode by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF191B24),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Paroles Synchronisées (.LRC)",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fermer",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onImportLrcFile,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2F3E)),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Importer .lrc", fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            lrcInput = LrcParser.DEFAULT_BLINDING_LIGHTS_LRC
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2F3E)),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Exemple", fontSize = 11.sp)
                    }

                    Button(
                        onClick = { isRawEditMode = !isRawEditMode },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRawEditMode) Color(0xFFFF7A59) else Color(0xFF2C2F3E)
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isRawEditMode) "Vue Liste" else "Texte Brut", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Editor or Line Preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF101117), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    if (isRawEditMode) {
                        OutlinedTextField(
                            value = lrcInput,
                            onValueChange = { lrcInput = it },
                            modifier = Modifier.fillMaxSize(),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = Color.White
                            ),
                            placeholder = {
                                Text(
                                    "[00:00.00] Titre\n[00:12.35] Première phrase\n[00:18.50] Deuxième phrase...",
                                    color = Color(0x55FFFFFF),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF7A59),
                                unfocusedBorderColor = Color.Transparent
                            )
                        )
                    } else {
                        val parsed = remember(lrcInput) { LrcParser.parse(lrcInput) }
                        if (parsed.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    "Aucune parole chargée.\nCliquez sur 'Importer .lrc' ou 'Texte Brut' pour coller vos paroles.",
                                    color = Color(0x88FFFFFF),
                                    fontSize = 12.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(parsed) { index, item ->
                                    val min = item.startMs / 60000
                                    val sec = (item.startMs % 60000) / 1000
                                    val hundredths = (item.startMs % 1000) / 10
                                    val timeTag = String.format("[%02d:%02d.%02d]", min, sec, hundredths)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = timeTag,
                                            color = Color(0xFFFF7A59),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(76.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = item.text,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    HorizontalDivider(color = Color(0x15FFFFFF))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Annuler", color = Color(0xAAFFFFFF))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(lrcInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7A59))
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Appliquer", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
