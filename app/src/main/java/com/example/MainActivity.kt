package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GuestCatalogScreen
import com.example.ui.screens.MainAppShell
import com.example.ui.theme.DalkashTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DalkashTheme {
                DalkashAppRoot()
            }
        }
    }
}

@Composable
private fun DalkashAppRoot() {
    val context = LocalContext.current
    var showGuestGuide by remember { mutableStateOf(false) }
    var guestLang by remember { mutableStateOf("en") }
    val auth = remember(context) {
        try {
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        } catch (_: Exception) {
            null
        }
    }
    if (showGuestGuide) {
        GuestCatalogScreen(
            lang = guestLang,
            onToggleLang = { guestLang = if (guestLang == "en") "sw" else "en" },
            onBack = { showGuestGuide = false }
        )
        return
    }
    if (auth == null) {
        AuthScreen(
            onAuthSuccess = {},
            firebaseConfigured = false,
            initialErrorMessage = "Cloud sign-in is unavailable in this build (google-services.json missing). Use the offline Catalog & Calculator below, or rebuild with GOOGLE_SERVICES_JSON set.",
            onBrowseGuest = { selectedLang ->
                guestLang = selectedLang
                showGuestGuide = true
            }
        )
        return
    }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {},
            firebaseConfigured = true,
            onBrowseGuest = { selectedLang ->
                guestLang = selectedLang
                showGuestGuide = true
            }
        )
    } else {
        key(user.uid) {
            MainAppShell(currentUserId = user.uid)
        }
    }
}
