package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CorporateFare
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel
import com.example.ui.components.NexoraMediaLogo

@Composable
fun SplashScreen(
    viewModel: HRViewModel,
    onNavigateToLogin: () -> Unit
) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()

    var startAnimation by remember { mutableStateOf(false) }
    
    // Scale animation
    val scaleAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.5f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    // Fade animation
    val alphaAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1000),
        label = "alpha"
    )

    // Pulse animation for custom drawing
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseRatio by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    LaunchedEffect(key1 = true) {
        startAnimation = true
    }

    val primaryBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFF0F172A)
    val textPrimary = Color.White
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(primaryBg)
            .testTag("splash_screen_container")
    ) {
        // Aesthetic drawing background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            
            // Draw background decorative concentric glowing pulses
            drawCircle(
                color = accentColor.copy(alpha = 0.05f * pulseRatio),
                radius = canvasWidth * 0.4f * pulseRatio,
                center = Offset(canvasWidth * 0.5f, canvasHeight * 0.35f)
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.03f),
                radius = canvasWidth * 0.6f,
                center = Offset(canvasWidth * 0.5f, canvasHeight * 0.35f)
            )
        }

        // Top Language Switcher
        IconButton(
            onClick = { viewModel.toggleLanguage() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 24.dp)
                .testTag("splash_lang_toggle")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Language, contentDescription = "Lang", tint = Color.White)
                Text(
                    text = if (isArabic) "English" else "العربية",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Main Brand Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Animated Brand Icon (Nexora Media Custom Monogram)
            NexoraMediaLogo(
                modifier = Modifier
                    .size(130.dp * scaleAnim)
                    .padding(8.dp),
                useDarkColors = isDark
            )

            // Animated App Name and Subtitle (Nexora Media HR Branding)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.offset(y = (20 * (1 - alphaAnim)).dp)
            ) {
                Text(
                    text = if (isArabic) "نيكسورا ميديا" else "NEXORA MEDIA",
                    color = textPrimary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (isArabic) 0.sp else 2.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isArabic) "إدارة الموارد البشرية" else "HR PORTAL SUITE",
                    color = accentColor.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (isArabic) 0.sp else 5.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isArabic) "ابتكار • تواصل • نمو" else "CAPTURE • CREATE • CONNECT",
                    color = textPrimary.copy(alpha = 0.4f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = if (isArabic) 0.sp else 2.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = TranslationHelper.get("splash_desc", isArabic),
                    color = textPrimary.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Bottom CTA Button
        Button(
            onClick = onNavigateToLogin,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 64.dp)
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .height(56.dp)
                .testTag("get_started_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
        ) {
            Text(
                text = TranslationHelper.get("get_started", isArabic),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
