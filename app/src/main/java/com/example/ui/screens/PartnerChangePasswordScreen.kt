package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.hrpCardSurface
import com.example.ui.theme.SemanticColors

@Composable
fun PartnerChangePasswordScreen(viewModel: MiniBiViewModel) {
    val busy by viewModel.partnerChangePasswordBusy.collectAsStateWithLifecycle()
    val error by viewModel.partnerChangePasswordError.collectAsStateWithLifecycle()
    val success by viewModel.partnerChangePasswordSuccess.collectAsStateWithLifecycle()

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(success) {
        if (!success.isNullOrBlank()) {
            currentPassword = ""
            newPassword = ""
            confirmPassword = ""
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearPartnerChangePasswordMessages() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Mật khẩu mới cần tối thiểu 8 ký tự. Sau khi đổi mật khẩu, hệ thống sẽ làm mới phiên làm việc của bạn.",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextSecondary
            )

            OutlinedTextField(
                value = currentPassword,
                onValueChange = {
                    localError = null
                    currentPassword = it
                },
                label = { Text("Mật khẩu hiện tại *") },
                singleLine = true,
                visualTransformation = if (showCurrent) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showCurrent = !showCurrent }) {
                        Icon(
                            imageVector = if (showCurrent) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null
                        )
                    }
                },
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_current_password")
            )

            OutlinedTextField(
                value = newPassword,
                onValueChange = {
                    localError = null
                    newPassword = it
                },
                label = { Text("Mật khẩu mới (ít nhất 8 ký tự) *") },
                singleLine = true,
                visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showNew = !showNew }) {
                        Icon(
                            imageVector = if (showNew) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null
                        )
                    }
                },
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_new_password")
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    localError = null
                    confirmPassword = it
                },
                label = { Text("Xác nhận mật khẩu mới *") },
                singleLine = true,
                visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showConfirm = !showConfirm }) {
                        Icon(
                            imageVector = if (showConfirm) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null
                        )
                    }
                },
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_confirm_password")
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

            success?.let { okMsg ->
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

            Button(
                onClick = {
                    when {
                        currentPassword.isEmpty() -> {
                            localError = "Vui lòng nhập mật khẩu hiện tại."
                        }
                        newPassword.length < 8 -> {
                            localError = "Mật khẩu mới phải có ít nhất 8 ký tự."
                        }
                        newPassword != confirmPassword -> {
                            localError = "Xác nhận mật khẩu mới không khớp."
                        }
                        else -> {
                            viewModel.changePartnerPassword(
                                currentPassword = currentPassword,
                                newPassword = newPassword,
                                confirmPassword = confirmPassword
                            )
                        }
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("partner_change_password_submit")
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (busy) "Đang cập nhật…" else "Đổi mật khẩu",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
