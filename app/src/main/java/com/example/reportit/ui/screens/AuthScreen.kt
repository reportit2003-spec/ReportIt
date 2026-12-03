package com.example.reportit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reportit.ui.components.ReportItButton
import com.example.reportit.ui.components.ReportItTextField
import com.example.reportit.ui.theme.*
import com.example.reportit.ui.viewmodel.AuthViewModel

@Composable
fun AuthScreen(
    onNavigateToHome: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val uiState by authViewModel.uiState.collectAsState()
    val isLoginMode by authViewModel.isLoginMode.collectAsState()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(uiState) {
        if (uiState is AuthViewModel.AuthUiState.Authenticated) {
            onNavigateToHome()
        }
    }

    // FIX: Remove verticalScroll from here. The outer Column must NOT scroll —
    // that's what was preventing weight(1f) from working on the Surface below.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // ── Hero section ──────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(256.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryDark, PrimaryLight),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Frosted-glass logo mark
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(22.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "RI",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 28.sp,
                            color = Color.White
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "ReportIt",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Your voice. Your city.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.White.copy(alpha = 0.70f)
                    )
                )
            }
        }

        // ── Form card ─────────────────────────────────────────────────────────
        // FIX 1: weight(1f) makes the Surface fill ALL remaining screen space
        //        below the hero — so the white card always reaches the bottom.
        // FIX 2: defaultMinSize removed (weight(1f) handles sizing now).
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),              // ← KEY CHANGE: fills remaining height
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Surface,
            tonalElevation = 0.dp
        ) {
            // FIX 3: verticalScroll moved HERE, inside the Surface's Column.
            //        This lets the form scroll independently when content is tall
            //        (e.g. on small screens or when keyboard is open),
            //        while the Surface itself still fills the full screen.
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())  // ← moved from outer Column
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Pill handle
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .background(DividerColor, RoundedCornerShape(2.dp))
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Mode title
                Text(
                    text = if (isLoginMode) "Welcome back" else "Create account",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isLoginMode)
                        "Sign in to manage your complaints"
                    else
                        "Register to start reporting issues",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = TextSecondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // ── Error card ────────────────────────────────────────────────
                if (uiState is AuthViewModel.AuthUiState.Error) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorRed.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ErrorRed.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "!",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = ErrorRed
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = (uiState as AuthViewModel.AuthUiState.Error).message,
                                color = ErrorRed,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // ── Fields ────────────────────────────────────────────────────
                ReportItTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email address",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                Spacer(modifier = Modifier.height(14.dp))

                ReportItTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = password.isNotBlank() && password.length < 6,
                    supportingText = if (password.isNotBlank() && password.length < 6)
                        "Password must be at least 6 characters" else null
                )

                Spacer(modifier = Modifier.height(28.dp))

                // ── Primary CTA ───────────────────────────────────────────────
                ReportItButton(
                    text = if (isLoginMode) "Sign in" else "Create account",
                    onClick = {
                        if (isLoginMode) authViewModel.signIn(email, password)
                        else authViewModel.signUp(email, password)
                    },
                    isLoading = uiState is AuthViewModel.AuthUiState.Loading
                )

                Spacer(modifier = Modifier.height(16.dp))

                // ── Toggle link ───────────────────────────────────────────────
                TextButton(
                    onClick = { authViewModel.toggleAuthMode() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = TextSecondary)) {
                                append(
                                    if (isLoginMode) "Don't have an account?  "
                                    else "Already have an account?  "
                                )
                            }
                            withStyle(SpanStyle(color = Primary, fontWeight = FontWeight.SemiBold)) {
                                append(if (isLoginMode) "Register" else "Sign in")
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Preview(showBackground = true, name = "Auth Screen – Login")
@Composable
fun AuthScreenLoginPreview() {
    ReportItTheme {
        AuthScreen(onNavigateToHome = {})
    }
}

@Preview(showBackground = true, name = "Auth Screen – Register")
@Composable
fun AuthScreenRegisterPreview() {
    ReportItTheme {
        AuthScreen(onNavigateToHome = {})
    }
}