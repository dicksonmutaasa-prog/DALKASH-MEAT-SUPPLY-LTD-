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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AppStrings
import com.example.data.GoogleSignInButton
import com.example.data.attemptAutoSignIn
import com.example.data.findActivity
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.PrimeGold

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    initialErrorMessage: String? = null,
    firebaseConfigured: Boolean = true,
    onBrowseGuest: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var lang by remember { mutableStateOf("en") }
    var errorMsg by remember(initialErrorMessage) { mutableStateOf(initialErrorMessage) }
    val s = remember(lang) { AppStrings(lang) }

    DisposableEffect(view) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars ?: true
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLightStatus
        }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Charcoal)
    ) {
        // Dramatic hero photo background at top
        ProductPhoto(
            imageKey = "hero_beef",
            contentDescription = "Dalkash fresh beef cuts",
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Charcoal.copy(alpha = 0.55f),
                        0.32f to CrimsonDark.copy(alpha = 0.72f),
                        0.55f to Charcoal,
                        1.0f to Charcoal
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    TextButton(
                        onClick = { lang = if (lang == "en") "sw" else "en" },
                        modifier = Modifier.testTag("auth_language_toggle")
                    ) {
                        Icon(Icons.Default.Language, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (lang == "en") "Kiswahili" else "English", color = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CrimsonPrimary),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.dalkash_icon_fg),
                    contentDescription = "Dalkash Meat Supply logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "DALKASH",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            Text(
                text = "MEAT SUPPLY",
                style = MaterialTheme.typography.headlineMedium,
                color = PrimeGold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = s.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )

            Spacer(Modifier.height(20.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.extraLarge,
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (s.isSw) "Karibu kwenye Mfumo" else "Welcome Back",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (s.isSw)
                            "Ingia kwa akaunti yako ya Google kuagiza nyama au kusimamia biashara."
                        else
                            "Sign in with Google to order fresh meat cuts or access operations & administration.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(18.dp))

                    FeatureBullet(
                        Icons.Default.Verified,
                        if (s.isSw) "Bei za Jumla & Rejareja kwa TZS" else "Wholesale & Retail Pricing in TZS"
                    )
                    Spacer(Modifier.height(10.dp))
                    FeatureBullet(
                        Icons.Default.LocalShipping,
                        if (s.isSw) "Usafirishaji Dar es Salaam & Mikoani (+255)" else "Dar es Salaam & Regional Delivery (+255)"
                    )
                    Spacer(Modifier.height(10.dp))
                    FeatureBullet(
                        Icons.Default.Security,
                        if (s.isSw) "Uhakiki wa Malipo & Stoo ya Moja kwa Moja" else "Verified Payments & Real-Time Stock Control"
                    )

                    Spacer(Modifier.height(22.dp))
                    if (errorMsg != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = errorMsg!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (firebaseConfigured) {
                        GoogleSignInButton(
                            label = s.signInWithGoogle,
                            onAuthSuccess = {
                                errorMsg = null
                                onAuthSuccess()
                            },
                            onAuthError = { errorMsg = it }
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onBrowseGuest(lang) },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("browse_guest_guide_button")
                        ) {
                            Text(if (s.isSw) "Angalia Mwongozo & Kikokotoo" else "Browse Catalog & Calculator")
                        }
                    } else {
                        Button(
                            onClick = { onBrowseGuest(lang) },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("browse_guest_guide_button")
                        ) {
                            Text(if (s.isSw) "Fungua Mwongozo & Kikokotoo (Bila Kuingia)" else "Open Catalog & Calculator (No Sign-In)")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (s.isSw)
                            "M-Pesa • Airtel Money • Tigo Pesa • HaloPesa • Benki • Taslimu"
                        else
                            "M-Pesa • Airtel Money • Tigo Pesa • HaloPesa • Bank • Cash",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FeatureBullet(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
