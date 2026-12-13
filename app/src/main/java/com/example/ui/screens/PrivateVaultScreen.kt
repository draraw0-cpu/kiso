package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.components.AppIconTile
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateVaultScreen(
    hasPinConfigured: Boolean,
    isUnlocked: Boolean,
    hiddenApps: List<InstalledAppInfo>,
    visibleApps: List<InstalledAppInfo>,
    iconShape: IconShapeStyle,
    onCreatePin: (String) -> Boolean,
    onVerifyPin: (String) -> Boolean,
    onLaunchApp: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onUnhideApp: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    var showAddAppsDialog by remember { mutableStateOf(false) }
    var isResettingPin by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("private_vault_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Két Ẩn Ứng Dụng", style = MaterialTheme.typography.titleLarge)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("vault_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    if (isUnlocked && hasPinConfigured) {
                        IconButton(onClick = { isResettingPin = true }) {
                            Icon(Icons.Rounded.Key, contentDescription = "Đổi mã PIN")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (isUnlocked && !isResettingPin) {
                ExtendedFloatingActionButton(
                    onClick = { showAddAppsDialog = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Thêm app cần ẩn") },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("vault_add_apps_fab")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!hasPinConfigured || isResettingPin || !isUnlocked) {
                VaultPinPadView(
                    isSetupMode = !hasPinConfigured || isResettingPin,
                    onSubmitPin = { pin ->
                        if (!hasPinConfigured || isResettingPin) {
                            val ok = onCreatePin(pin)
                            if (ok) isResettingPin = false
                            ok
                        } else {
                            onVerifyPin(pin)
                        }
                    }
                )
            } else if (hiddenApps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Két riêng tư đang trống",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Các ứng dụng được thêm vào đây sẽ biến mất hoàn toàn khỏi màn hình chính, Dock, App Drawer và Spotlight.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(hiddenApps, key = { it.packageName }) { app ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AppIconTile(
                                app = app,
                                iconShape = iconShape,
                                iconSize = 56.dp,
                                showLabel = true,
                                onLightWallpaperLabelShadow = false,
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { onUnhideApp(app.packageName) }
                            )
                            TextButton(onClick = { onUnhideApp(app.packageName) }) {
                                Icon(Icons.Rounded.Visibility, contentDescription = "Bỏ ẩn", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bỏ ẩn", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAppsDialog) {
        AlertDialog(
            onDismissRequest = { showAddAppsDialog = false },
            title = { Text("Chọn ứng dụng muốn ẩn") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(visibleApps, key = { it.packageName }) { app ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    onHideApp(app.packageName)
                                    showAddAppsDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyLarge)
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Ẩn ứng dụng",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAppsDialog = false }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun VaultPinPadView(
    isSetupMode: Boolean,
    onSubmitPin: (String) -> Boolean
) {
    var enteredPin by remember { mutableStateOf("") }
    var firstStepPin by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorText) {
        if (errorText != null) {
            listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(40))
            }
        }
    }

    fun handleDigit(digit: String) {
        if (enteredPin.length >= 4) return
        errorText = null
        val updated = enteredPin + digit
        enteredPin = updated
        if (updated.length == 4) {
            if (isSetupMode) {
                if (firstStepPin == null) {
                    firstStepPin = updated
                    enteredPin = ""
                } else if (firstStepPin == updated) {
                    onSubmitPin(updated)
                    enteredPin = ""
                    firstStepPin = null
                } else {
                    errorText = "Mã PIN xác nhận không khớp, vui lòng nhập lại"
                    enteredPin = ""
                    firstStepPin = null
                }
            } else {
                val ok = onSubmitPin(updated)
                if (!ok) {
                    errorText = "Mã PIN chưa đúng, vui lòng thử lại"
                    enteredPin = ""
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = when {
                isSetupMode && firstStepPin == null -> "Tạo mã PIN 4 số mới"
                isSetupMode -> "Nhập lại mã PIN để xác nhận"
                else -> "Nhập mã PIN để mở Két riêng tư"
            },
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = errorText ?: "Mã PIN được bảo vệ bằng hàm băm SHA-256 an toàn",
            style = MaterialTheme.typography.bodySmall,
            color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 4 PIN Dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
        ) {
            repeat(4) { index ->
                val filled = index < enteredPin.length
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(modifier = Modifier.size(72.dp))
                            "DEL" -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                        }
                                        .testTag("pin_key_del")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Xóa số",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            else -> {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    tonalElevation = 4.dp,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable { handleDigit(key) }
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
