package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums

@Composable
fun PartnerProfileScreen(viewModel: MiniBiViewModel) {
    val profile by viewModel.partnerProfile.collectAsStateWithLifecycle()
    val loading by viewModel.partnerProfileLoading.collectAsStateWithLifecycle()
    val saving by viewModel.partnerProfileSaving.collectAsStateWithLifecycle()
    val error by viewModel.partnerProfileError.collectAsStateWithLifecycle()
    val savedMessage by viewModel.partnerProfileSavedMessage.collectAsStateWithLifecycle()

    var displayName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadPartnerProfile()
    }

    LaunchedEffect(profile) {
        profile?.let {
            displayName = it.displayName
            address = it.address
            phone = it.phone
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearPartnerProfileMessages() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (loading && profile == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return
        }

        profile?.let { loaded ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mã tài khoản",
                        style = MaterialTheme.typography.labelMedium,
                        color = SemanticColors.TextSecondary
                    )
                    HrpStatusBadge(
                        text = if (loaded.partnerKind.equals("VENDOR", ignoreCase = true)) "Vendor" else "CTV",
                        containerColor = SemanticColors.InfoBg,
                        contentColor = SemanticColors.InfoText
                    )
                }
                Text(
                    text = loaded.partnerCode.ifBlank { "—" },
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary,
                    modifier = Modifier.testTag("partner_profile_code")
                )
                Text(
                    text = "Phiên bản hồ sơ #${loaded.version}",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextMuted
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = displayName,
                onValueChange = {
                    localError = null
                    displayName = it
                },
                label = { Text("Tên hiển thị *") },
                singleLine = true,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_profile_display_name")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = {
                    localError = null
                    phone = it
                },
                label = { Text("Số điện thoại") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_profile_phone")
            )

            OutlinedTextField(
                value = address,
                onValueChange = {
                    localError = null
                    address = it
                },
                label = { Text("Địa chỉ") },
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_profile_address")
            )

            (localError ?: error)?.let { errMsg ->
                Surface(
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    color = SemanticColors.ErrorBg,
                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            savedMessage?.let { okMsg ->
                Surface(
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    color = SemanticColors.SuccessBg,
                    border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = okMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.SuccessText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.loadPartnerProfile() },
                    enabled = !loading && !saving,
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tải lại")
                }
                Button(
                    onClick = {
                        if (displayName.trim().isEmpty()) {
                            localError = "Tên hiển thị không được để trống."
                            return@Button
                        }
                        viewModel.savePartnerProfile(displayName, address, phone)
                    },
                    enabled = profile != null && !saving && !loading,
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("partner_profile_save_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (saving) "Đang lưu…" else "Lưu thay đổi")
                }
            }
        }
    }
}
