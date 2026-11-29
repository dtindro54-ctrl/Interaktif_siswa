package com.example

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
import com.example.auth.AuthScreen
import com.example.data.local.BintangPintarDatabase
import com.example.data.remote.BintangPintarRepository
import com.example.notifications.DailyReminderScheduler
import com.example.ui.screens.MainAppScaffold
import com.example.ui.theme.BintangPintarTheme
import com.example.viewmodel.BintangPintarViewModel
import com.example.viewmodel.UserViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DailyReminderScheduler.ensureChannel(this)
        setContent {
            BintangPintarTheme {
                BintangPintarAppRoot()
            }
        }
    }
}

@Composable
private fun BintangPintarAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Keluarga Bintang"
        key(uid) {
            val viewModel: BintangPintarViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        val database = BintangPintarDatabase.getInstance(app)
                        val repo = BintangPintarRepository(
                            db = firestore,
                            localDao = database.dao(),
                            profileDao = database.userProfileProgressDao()
                        )
                        BintangPintarViewModel(
                            repository = repo,
                            currentUserId = uid,
                            userDisplayName = displayName
                        )
                    }
                }
            )
            val userViewModel: UserViewModel = viewModel(
                key = "user_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val profileDao = BintangPintarDatabase.getInstance(app).userProfileProgressDao()
                        UserViewModel(
                            userProfileProgressDao = profileDao,
                            accountUserId = uid
                        )
                    }
                }
            )
            MainAppScaffold(
                viewModel = viewModel,
                userViewModel = userViewModel
            )
        }
    }
}
