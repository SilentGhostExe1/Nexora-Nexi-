package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AgentNotificationHelper
import com.example.core.AppLanguage
import com.example.core.configureAppCheck
import com.example.data.SyncMuseAiService
import com.example.data.SyncMuseRepository
import com.example.ui.SyncMuseApp
import com.example.ui.SyncMuseViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.SyncMuseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private val openUpdateFromNotification = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        openUpdateFromNotification.value =
            intent?.getBooleanExtra(AgentNotificationHelper.EXTRA_OPEN_UPDATE_DIALOG, false) == true

        enableEdgeToEdge()

        setContent {
            SyncMuseRoot(
                openUpdateDialogFromNotif = openUpdateFromNotification.value,
                onConsumeUpdateNotif = { openUpdateFromNotification.value = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AgentNotificationHelper.EXTRA_OPEN_UPDATE_DIALOG, false)) {
            openUpdateFromNotification.value = true
        }
    }
}

@Composable
private fun SyncMuseRoot(
    openUpdateDialogFromNotif: Boolean,
    onConsumeUpdateNotif: () -> Unit,
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var appLanguage by remember { mutableStateOf(AppLanguage.FR) }
    var isDarkTheme by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    SyncMuseTheme(darkTheme = isDarkTheme) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                language = appLanguage,
                onLanguageChange = { appLanguage = it },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            )
        } else {
            val uid = user.uid
            key(uid) {
                val vm: SyncMuseViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            SyncMuseViewModel(
                                appContext = app.applicationContext,
                                repository = SyncMuseRepository(db),
                                aiService = SyncMuseAiService(),
                                currentUserId = uid,
                                initialDisplayName = user.displayName.orEmpty(),
                            )
                        }
                    }
                )
                SyncMuseApp(
                    viewModel = vm,
                    userName = user.displayName ?: user.email?.substringBefore("@") ?: "Nexora Nexi",
                    userEmail = user.email.orEmpty(),
                    openUpdateDialogFromNotif = openUpdateDialogFromNotif,
                    onConsumeUpdateNotif = onConsumeUpdateNotif,
                    onLanguageSynced = { appLanguage = it },
                    onThemeSynced = { isDarkTheme = it },
                )
            }
        }
    }
}
