package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.PlayerRepository
import com.example.ui.AppScreen
import com.example.ui.AwardScreen
import com.example.ui.BattleScreen
import com.example.ui.GameViewModel
import com.example.ui.HomeScreen
import com.example.ui.LevelSelectScreen
import com.example.ui.ShopScreen
import com.example.ui.StoryScreen
import com.example.ui.UiState
import com.example.ui.theme.StickWarTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StickWarTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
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
        key(user.uid) {
            StickWarMainContent(
                currentUserId = user.uid,
                displayName = user.displayName
            )
        }
    }
}

@Composable
fun StickWarMainContent(
    currentUserId: String,
    displayName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = PlayerRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val profileUiState by viewModel.profileState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val battleState by viewModel.battleState.collectAsStateWithLifecycle()
    val lastReward by viewModel.lastReward.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            when (val ui = profileUiState) {
                is UiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text("Memuat kerajaan Stick War...")
                    }
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = ui.message,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { signOut(credentialManager, scope) }) {
                            Text("Keluar & Masuk Ulang")
                        }
                    }
                }
                is UiState.Success -> {
                    val profile = ui.data
                    when (currentScreen) {
                        AppScreen.HOME -> HomeScreen(
                            profile = profile,
                            onMulaiClick = { viewModel.onStartClicked(profile) },
                            onShoppingClick = { viewModel.navigateTo(AppScreen.SHOP) },
                            onAwardClick = { viewModel.navigateTo(AppScreen.AWARD) },
                            onSignOutClick = { signOut(credentialManager, scope) }
                        )
                        AppScreen.STORY_INTRO -> StoryScreen(
                            onFinished = { viewModel.finishStoryAndStartLevel2(profile) },
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                        AppScreen.LEVEL_SELECT -> LevelSelectScreen(
                            profile = profile,
                            onSelectLevel = { level -> viewModel.startBattle(level, profile) },
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                        AppScreen.BATTLE -> {
                            val activeBattle = battleState
                            if (activeBattle != null) {
                                BattleScreen(
                                    state = activeBattle,
                                    rewardSummary = lastReward,
                                    onSummonUnit = viewModel::summonUnit,
                                    onChangeStance = viewModel::setStance,
                                    onContinueNextLevel = {
                                        val nextLevel = activeBattle.levelNumber + 1
                                        viewModel.startBattle(nextLevel, profile)
                                    },
                                    onRetry = {
                                        viewModel.startBattle(activeBattle.levelNumber, profile)
                                    },
                                    onViewAward = { viewModel.navigateTo(AppScreen.AWARD) },
                                    onBack = { viewModel.navigateTo(AppScreen.HOME) }
                                )
                            } else {
                                HomeScreen(
                                    profile = profile,
                                    onMulaiClick = { viewModel.onStartClicked(profile) },
                                    onShoppingClick = { viewModel.navigateTo(AppScreen.SHOP) },
                                    onAwardClick = { viewModel.navigateTo(AppScreen.AWARD) },
                                    onSignOutClick = { signOut(credentialManager, scope) }
                                )
                            }
                        }
                        AppScreen.SHOP -> ShopScreen(
                            profile = profile,
                            onBuyGiatBoss = { viewModel.buyGiatBoss(profile) },
                            onBuyZombieKai = { viewModel.buyZombieKai(profile) },
                            onClaimMisi1 = { viewModel.claimMisi1Free(profile) },
                            onPlayMisi1 = { viewModel.startBattle(8, profile) },
                            onEquipSkin = { skinId -> viewModel.equipSkin(profile, skinId) },
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                        AppScreen.AWARD -> AwardScreen(
                            profile = profile,
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                    }
                }
            }
        }
    }
}
