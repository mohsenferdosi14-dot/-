package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalAccountState
import com.example.core.LocalAuthResult
import com.example.ui.theme.ForestDeepest
import com.example.ui.theme.GoldMatte
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch

@Composable
fun LocalLoginScreen(
    accountState: LocalAccountState,
    onVerifyLogin: suspend (username: String, password: String) -> LocalAuthResult,
    onUnlocked: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf(accountState.username) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AuthBackgroundFrame {
        BrandHeader(
            title = "ورود به همراه‌کار",
            subtitle = "برای دسترسی به اطلاعات سازمانی روی این دستگاه، نام کاربری و رمز عبور خود را وارد کنید",
        )
        Spacer(Modifier.height(22.dp))
        AuthCardSurface {
            DarkTextField(
                value = username,
                onValueChange = { username = it; errorMessage = null },
                label = "نام کاربری",
                icon = Icons.Rounded.Person,
                modifier = Modifier.fillMaxWidth().testTag("local_login_username"),
            )
            Spacer(Modifier.height(12.dp))
            DarkTextField(
                value = password,
                onValueChange = { password = it; errorMessage = null },
                label = "رمز عبور",
                icon = Icons.Rounded.Lock,
                isPassword = true,
                showPassword = showPassword,
                onTogglePassword = { showPassword = !showPassword },
                modifier = Modifier.fillMaxWidth().testTag("local_login_password"),
            )
            ErrorBanner(errorMessage)
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    isLoading = true
                    errorMessage = null
                    scope.launch {
                        when (val res = onVerifyLogin(username, password)) {
                            LocalAuthResult.Success -> {
                                isLoading = false
                                onUnlocked()
                            }
                            is LocalAuthResult.Error -> {
                                isLoading = false
                                errorMessage = res.message
                            }
                        }
                    }
                },
                enabled = !isLoading && username.isNotBlank() && password.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldMatte,
                    contentColor = ForestDeepest,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("local_login_submit_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ForestDeepest, strokeWidth = 2.5.dp)
                } else {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ورود به سامانه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LocalCredentialSetupScreen(
    initialState: LocalAccountState,
    mandatory: Boolean,
    onSaveCredentials: suspend (username: String, displayName: String, phone: String, password: String, confirm: String) -> LocalAuthResult,
    onCompleted: () -> Unit,
    onDismiss: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf(initialState.username) }
    var displayName by remember { mutableStateOf(initialState.displayName) }
    var phone by remember { mutableStateOf(initialState.phone) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AuthBackgroundFrame {
        BrandHeader(
            title = if (mandatory) "تکمیل الزامی حساب کاربری" else "تنظیم نام کاربری و رمز عبور",
            subtitle = if (mandatory) {
                "برای ادامه استفاده و حفاظت از اطلاعات سازمانی ذخیره شده روی این دستگاه، لطفاً نام کاربری و رمز عبور اختصاصی خود را مشخص کنید."
            } else {
                "نام کاربری، نام نمایشی و رمز عبور خود را برای قفل امن سامانه تعیین کنید."
            },
        )
        Spacer(Modifier.height(18.dp))
        AuthCardSurface {
            DarkTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = "نام و نام خانوادگی (نمایشی)",
                icon = Icons.Rounded.Badge,
                modifier = Modifier.fillMaxWidth().testTag("setup_display_name"),
            )
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = username,
                onValueChange = { username = it; errorMessage = null },
                label = "نام کاربری (حداقل ۳ کاراکتر، بدون فاصله)",
                icon = Icons.Rounded.Person,
                modifier = Modifier.fillMaxWidth().testTag("setup_username"),
            )
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = phone,
                onValueChange = { phone = it; errorMessage = null },
                label = "شماره موبایل سازمانی (اختیاری)",
                icon = Icons.Rounded.PhoneAndroid,
                keyboardType = KeyboardType.Phone,
                modifier = Modifier.fillMaxWidth().testTag("setup_phone"),
            )
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = password,
                onValueChange = { password = it; errorMessage = null },
                label = "رمز عبور (حداقل ۶ کاراکتر)",
                icon = Icons.Rounded.Lock,
                isPassword = true,
                showPassword = showPassword,
                onTogglePassword = { showPassword = !showPassword },
                modifier = Modifier.fillMaxWidth().testTag("setup_password"),
            )
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; errorMessage = null },
                label = "تکرار رمز عبور",
                icon = Icons.Rounded.Lock,
                isPassword = true,
                showPassword = showPassword,
                onTogglePassword = { showPassword = !showPassword },
                modifier = Modifier.fillMaxWidth().testTag("setup_confirm_password"),
            )
            ErrorBanner(errorMessage)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    isLoading = true
                    errorMessage = null
                    scope.launch {
                        when (val res = onSaveCredentials(username, displayName, phone, password, confirmPassword)) {
                            LocalAuthResult.Success -> {
                                isLoading = false
                                onCompleted()
                            }
                            is LocalAuthResult.Error -> {
                                isLoading = false
                                errorMessage = res.message
                            }
                        }
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldMatte,
                    contentColor = ForestDeepest,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("setup_save_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ForestDeepest, strokeWidth = 2.5.dp)
                } else {
                    Text(
                        text = if (mandatory) "ثبت و ورود به سامانه" else "ذخیره امن اطلاعات ورود",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (!mandatory && onDismiss != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("فعلاً انصراف", color = GoldSoft)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "رمز عبور به‌صورت امن (هش‌شده با نمک تصادفی) روی این دستگاه ذخیره می‌شود.",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AuthBackgroundFrame(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestDeepest),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_art_1797932705663),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ForestDeepest.copy(alpha = 0.65f),
                            ForestDeepest.copy(alpha = 0.85f),
                            ForestDeepest.copy(alpha = 0.97f),
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun BrandHeader(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ForestDeepest.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, GoldMatte.copy(alpha = 0.65f)),
        modifier = Modifier.size(80.dp),
    ) {
        Image(
            painter = painterResource(id = R.drawable.hamrahkar_icon_1797932704078),
            contentDescription = "نشان سامانه همراه‌کار",
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop,
        )
    }
    Spacer(Modifier.height(14.dp))
    Text(title, style = MaterialTheme.typography.headlineSmall, color = PureWhite, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    Spacer(Modifier.height(6.dp))
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GoldSoft, textAlign = TextAlign.Center)
}

@Composable
private fun AuthCardSurface(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = PureWhite.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, GoldMatte.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
    }
}

@Composable
private fun DarkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        leadingIcon = { Icon(icon, contentDescription = null, tint = GoldMatte) },
        trailingIcon = if (isPassword && onTogglePassword != null) {
            {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showPassword) "مخفی کردن رمز" else "نمایش رمز",
                        tint = GoldSoft,
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            focusedBorderColor = GoldMatte,
            unfocusedBorderColor = PureWhite.copy(alpha = 0.35f),
            focusedLabelColor = GoldSoft,
            unfocusedLabelColor = PureWhite.copy(alpha = 0.72f),
            cursorColor = GoldMatte,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    )
}

@Composable
private fun ErrorBanner(message: String?) {
    if (!message.isNullOrBlank()) {
        Spacer(Modifier.height(12.dp))
        Surface(
            color = Color(0xFF5E1E1E).copy(alpha = 0.88f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = message,
                color = PureWhite,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}
