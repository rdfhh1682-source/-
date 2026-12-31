package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminRepository
import com.example.data.ManhajRepository
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.ui.AppViewModel
import com.example.ui.MainAppShell
import com.example.ui.screens.SignInGateScreen
import com.example.ui.theme.HumatAlManhajTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            HumatAlManhajTheme(darkTheme = false) {
                HumatAlManhajRoot()
            }
        }
    }
}

@Composable
private fun HumatAlManhajRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInAttempted by remember { mutableStateOf(false) }
    var pendingInviteCode by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (!autoSignInAttempted && currentUser == null) {
            autoSignInAttempted = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
            )
        }
    }

    if (currentUser == null) {
        SignInGateScreen(
            initialCode = pendingInviteCode,
            onCodeChange = { pendingInviteCode = it },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email.orEmpty()
        val displayName = currentUser!!.displayName.orEmpty()
        key(uid) {
            val appViewModel: AppViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    addInitializer(AppViewModel::class) {
                        val repo = ManhajRepository(context.applicationContext)
                        AppViewModel(
                            uid = uid,
                            repo = repo,
                            adminRepo = AdminRepository(repo),
                        )
                    }
                }
            )
            MainAppShell(
                viewModel = appViewModel,
                userEmail = email,
                suggestedName = displayName,
                initialInviteCode = pendingInviteCode,
                onInviteCodeConsumed = { pendingInviteCode = "" },
                onSignedOut = {
                    pendingInviteCode = ""
                    currentUser = null
                },
            )
        }
    }
}
