package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppSecurityPrefs
import com.example.data.local.DigiHisabDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.AppLanguage
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.repository.DigiHisabRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainAppShell
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.DigiHisabTheme
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.stringsFor
import com.example.ui.viewmodel.MainViewModel
import com.example.util.attemptAutoSignIn
import com.example.util.authStateFlow
import com.example.util.signOutUser
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DigiHisabTheme {
                DigiHisabRoot()
            }
        }
    }
}

@Composable
private fun DigiHisabRoot() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    val database = remember(appContext) { DigiHisabDatabase.getInstance(appContext) }
    val prefsManager = remember(appContext) { PreferencesManager(appContext) }
    val syncRepository = remember(appContext) { FirestoreSyncRepository(appContext) }
    val repository = remember(database, syncRepository, prefsManager) {
        DigiHisabRepository(database.dao(), syncRepository, prefsManager)
    }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val securityPrefs by prefsManager.prefsFlow
        .collectAsStateWithLifecycle(initialValue = AppSecurityPrefs())

    var splashFinished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        var authCheckDone = false
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { authCheckDone = true },
            onUnauthenticated = { authCheckDone = true }
        )
        delay(850)
        while (!authCheckDone) {
            delay(100)
        }
        splashFinished = true
    }

    val preAuthLang = AppLanguage.fromCode(securityPrefs.preferredLanguageCode)

    if (!splashFinished) {
        CompositionLocalProvider(LocalStrings provides stringsFor(preAuthLang)) {
            SplashScreen()
        }
    } else if (authUser == null) {
        CompositionLocalProvider(LocalStrings provides stringsFor(preAuthLang)) {
            AuthScreen(
                language = preAuthLang,
                onLanguageChange = { lang ->
                    scope.launch {
                        repository.setLanguage(lang)
                    }
                },
                onAuthSuccess = {
                    // Firebase authStateFlow updates automatically
                }
            )
        }
    } else {
        val user = authUser!!
        key(user.uid) {
            val viewModel: MainViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        MainViewModel(repository, user.uid)
                    }
                }
            )
            MainAppShell(
                viewModel = viewModel,
                currentUserId = user.uid,
                userEmail = user.email,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}
