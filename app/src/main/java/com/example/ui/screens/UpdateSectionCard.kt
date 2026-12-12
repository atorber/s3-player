package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.theme.AetherVoid
import com.example.ui.theme.AwsAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerHighest
import com.example.ui.theme.SurfaceContainerLowest
import com.example.ui.theme.TextHighContrast
import com.example.ui.theme.TextLowContrast
import com.example.ui.theme.TextMediumContrast
import com.example.util.AppUpdateInfo
import com.example.util.UpdateStatus

@Composable
fun UpdateSectionCard(
    updateStatus: UpdateStatus,
    onCheckForUpdates: () -> Unit,
    onOpenReleasePage: (AppUpdateInfo) -> Unit,
    onDismissUpdate: () -> Unit
) {
    var showUpdateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(updateStatus) {
        if (updateStatus is UpdateStatus.Available) {
            showUpdateDialog = true
        }
    }

    if (showUpdateDialog && updateStatus is UpdateStatus.Available) {
        val info = updateStatus.info
        AlertDialog(
            onDismissRequest = {
                showUpdateDialog = false
                onDismissUpdate()
            },
            shape = RoundedCornerShape(14.dp),
            containerColor = SurfaceContainerHighest,
            icon = {
                Icon(
                    imageVector = Icons.Default.NewReleases,
                    contentDescription = null,
                    tint = AwsAmber,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "发现新版本 v${info.latestVersionName}",
                    fontWeight = FontWeight.Bold,
                    color = TextHighContrast,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (info.releaseTitle.isNotBlank()) info.releaseTitle else "版本更新",
                        fontWeight = FontWeight.SemiBold,
                        color = AwsAmber,
                        fontSize = 13.sp
                    )
                    if (info.releaseNotes.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceContainerLowest)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = info.releaseNotes,
                                fontSize = 11.sp,
                                color = TextMediumContrast,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        onOpenReleasePage(info)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AwsAmber),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "前往更新",
                        fontWeight = FontWeight.Bold,
                        color = AetherVoid
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showUpdateDialog = false
                        onDismissUpdate()
                    }
                ) {
                    Text(
                        text = "稍后再说",
                        color = TextLowContrast
                    )
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainer)
            .border(1.dp, SurfaceContainerHigh, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "版本更新",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextHighContrast
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(SurfaceContainerLowest)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan
                )
            }
        }

        when (updateStatus) {
            is UpdateStatus.Idle -> {
                Text(
                    text = "从 GitHub Releases 检查官方最新版本，发现更新后可在系统浏览器中查看发布详情。",
                    fontSize = 11.sp,
                    color = TextMediumContrast,
                    lineHeight = 16.sp
                )
                Button(
                    onClick = { onCheckForUpdates() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "检查新版本",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextHighContrast
                    )
                }
            }

            is UpdateStatus.Checking -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceContainerLowest)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = AwsAmber,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "正在检查 GitHub Release 最新版本...",
                        fontSize = 11.sp,
                        color = TextMediumContrast
                    )
                }
            }

            is UpdateStatus.UpToDate -> {
                val info = updateStatus.info
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceContainerLowest)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = StatusGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "当前已是最新版本 (v${info.currentVersionName})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusGreen
                        )
                    }
                    Text(
                        text = "已连接 GitHub Release 确认无更高版本更新。",
                        fontSize = 11.sp,
                        color = TextLowContrast
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onCheckForUpdates() },
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("重新检查", fontSize = 11.sp, color = TextHighContrast)
                        }
                        Button(
                            onClick = { onOpenReleasePage(info) },
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("查看发布页", fontSize = 11.sp, color = AwsAmber)
                        }
                    }
                }
            }

            is UpdateStatus.Available -> {
                val info = updateStatus.info
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceContainerLowest)
                        .border(1.dp, AwsAmber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NewReleases,
                                contentDescription = null,
                                tint = AwsAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "发现新版本: v${info.latestVersionName}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AwsAmber
                            )
                        }
                    }

                    if (info.releaseNotes.isNotBlank()) {
                        Text(
                            text = info.releaseNotes,
                            fontSize = 11.sp,
                            color = TextMediumContrast,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onDismissUpdate() },
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("稍后再说", fontSize = 11.sp, color = TextLowContrast)
                        }
                        Button(
                            onClick = { onOpenReleasePage(info) },
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AwsAmber),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("前往更新", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AetherVoid)
                        }
                    }
                }
            }

            is UpdateStatus.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceContainerLowest)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = updateStatus.message,
                        fontSize = 11.sp,
                        color = StatusRed
                    )
                    Button(
                        onClick = { onCheckForUpdates() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("重试", fontSize = 11.sp, color = TextHighContrast)
                    }
                }
            }
        }
    }
}
