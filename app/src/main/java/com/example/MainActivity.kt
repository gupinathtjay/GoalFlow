package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthHelper
import com.example.data.DemoGoalFlowRepository
import com.example.data.FirestoreGoalFlowRepository
import com.example.model.ThemeMode
import com.example.ui.GoalFlowAppShell
import com.example.ui.screens.LandingAuthScreen
import com.example.ui.theme.GoalFlowTheme
import com.example.viewmodel.GoalFlowUiState
import com.example.viewmodel.GoalFlowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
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
            GoalFlowRoot()
        }
    }
}

@Composable
fun GoalFlowRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isDemoMode by remember { mutableStateOf(false) }
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { isDemoMode = false },
                onUnauthenticated = {}
            )
        }
    }

    GoalFlowTheme(themeMode = themeMode) {
        val user = currentUser
        if (user == null && !isDemoMode) {
            LandingAuthScreen(
                onAuthSuccess = { isDemoMode = false },
                onEnterDemoMode = { isDemoMode = true }
            )
        } else {
            val sessionKey = user?.uid ?: "demo"
            val useDemoRepo = (user == null && isDemoMode)
            key(sessionKey) {
                val vm: GoalFlowViewModel = viewModel(
                    key = sessionKey,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            if (useDemoRepo) {
                                GoalFlowViewModel(
                                    repository = DemoGoalFlowRepository(),
                                    currentUserId = "demo",
                                    initialDisplayName = "Alex (Demo)",
                                    initialEmail = "demo@goalflow.local"
                                )
                            } else {
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                runCatching {
                                    db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                                        .setLocalCacheSettings(
                                            PersistentCacheSettings.newBuilder()
                                                .setSizeBytes(20L * 1024L * 1024L)
                                                .build()
                                        )
                                        .build()
                                }
                                GoalFlowViewModel(
                                    repository = FirestoreGoalFlowRepository(db),
                                    currentUserId = user!!.uid,
                                    initialDisplayName = user.displayName ?: "GoalFlow Member",
                                    initialEmail = user.email.orEmpty()
                                )
                            }
                        }
                    }
                )

                val state by vm.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(state) {
                    val ready = state as? GoalFlowUiState.Ready
                    if (ready != null) {
                        themeMode = ready.settings.resolvedThemeMode()
                    }
                }

                GoalFlowAppShell(
                    viewModel = vm,
                    onSignOutOrExitDemo = {
                        if (useDemoRepo) {
                            isDemoMode = false
                            themeMode = ThemeMode.SYSTEM
                        } else {
                            GoogleAuthHelper.signOut(credentialManager, scope) {
                                themeMode = ThemeMode.SYSTEM
                            }
                        }
                    }
                )
            }
        }
    }
}
