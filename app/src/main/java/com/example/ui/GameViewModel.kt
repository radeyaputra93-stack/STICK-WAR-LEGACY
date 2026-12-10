package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LevelRewardSummary
import com.example.data.PlayerProfile
import com.example.data.PlayerRepository
import com.example.game.ArmyStance
import com.example.game.BattleEngine
import com.example.game.BattleOutcome
import com.example.game.BattleState
import com.example.game.UnitType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppScreen {
    HOME,
    STORY_INTRO,
    LEVEL_SELECT,
    BATTLE,
    SHOP,
    AWARD
}

class GameViewModel(
    private val repository: PlayerRepository,
    private val currentUserId: String,
    private val initialDisplayName: String?
) : ViewModel() {

    private val engine = BattleEngine()
    private var battleLoopJob: Job? = null
    private var rewardClaimedForCurrentBattle = false

    val profileState: StateFlow<UiState<PlayerProfile>> = repository.observeProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
            if (profile != null) {
                UiState.Success(profile)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing player profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat data pemain"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _battleState = MutableStateFlow<BattleState?>(null)
    val battleState: StateFlow<BattleState?> = _battleState.asStateFlow()

    private val _lastReward = MutableStateFlow<LevelRewardSummary?>(null)
    val lastReward: StateFlow<LevelRewardSummary?> = _lastReward.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureProfileExists(currentUserId, initialDisplayName)
            if (res.isFailure) {
                _actionMessage.value = "Gagal inisialisasi profil: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.BATTLE) {
            stopBattleLoop()
        }
        _currentScreen.value = screen
    }

    fun onStartClicked(profile: PlayerProfile) {
        if (profile.highestUnlockedLevel <= 1L && !profile.completedLevels.contains("1")) {
            _currentScreen.value = AppScreen.STORY_INTRO
        } else {
            _currentScreen.value = AppScreen.LEVEL_SELECT
        }
    }

    fun finishStoryAndStartLevel2(profile: PlayerProfile) {
        viewModelScope.launch {
            repository.completeLevel(profile, 1)
            startBattle(2, profile.copy(highestUnlockedLevel = maxOf(profile.highestUnlockedLevel, 2L)))
        }
    }

    fun startBattle(levelNumber: Int, profile: PlayerProfile) {
        if (levelNumber == 1) {
            _currentScreen.value = AppScreen.STORY_INTRO
            return
        }
        stopBattleLoop()
        rewardClaimedForCurrentBattle = false
        _lastReward.value = null
        _battleState.value = engine.createInitialState(levelNumber, profile)
        _currentScreen.value = AppScreen.BATTLE

        battleLoopJob = viewModelScope.launch {
            var lastTimeNanos = System.nanoTime()
            while (isActive) {
                delay(16L)
                val now = System.nanoTime()
                val dt = ((now - lastTimeNanos) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastTimeNanos = now

                val current = _battleState.value ?: break
                if (current.outcome != BattleOutcome.ONGOING) {
                    if (current.outcome == BattleOutcome.VICTORY && !rewardClaimedForCurrentBattle) {
                        rewardClaimedForCurrentBattle = true
                        val activeProfile = (profileState.value as? UiState.Success)?.data ?: profile
                        val rewardResult = repository.completeLevel(activeProfile, current.levelNumber)
                        if (rewardResult.isSuccess) {
                            _lastReward.value = rewardResult.getOrNull()
                        } else {
                            _actionMessage.value = "Gagal menyimpan hadiah ke cloud."
                        }
                    }
                    break
                }
                _battleState.value = engine.tick(current, dt)
            }
        }
    }

    fun summonUnit(unitType: UnitType) {
        val current = _battleState.value ?: return
        _battleState.value = engine.summonAlly(current, unitType)
    }

    fun setStance(stance: ArmyStance) {
        val current = _battleState.value ?: return
        _battleState.value = engine.setStance(current, stance)
    }

    fun buyGiatBoss(profile: PlayerProfile) {
        viewModelScope.launch {
            val res = repository.purchaseGiatBoss(profile, GIAT_BOSS_PRICE)
            _actionMessage.value = if (res.isSuccess) {
                "Giat Bos berhasil dibeli! Sekarang bisa dipanggil di pertempuran!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Gagal membeli Giat Bos."
            }
        }
    }

    fun buyZombieKai(profile: PlayerProfile) {
        viewModelScope.launch {
            val res = repository.purchaseZombieKai(profile, ZOMBIE_KAI_PRICE)
            _actionMessage.value = if (res.isSuccess) {
                "Zombie Kai berhasil dibeli! Siap memanggil pasukan zombie!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Gagal membeli Zombie Kai."
            }
        }
    }

    fun claimMisi1Free(profile: PlayerProfile) {
        viewModelScope.launch {
            val res = repository.claimMisi1Free(profile)
            _actionMessage.value = if (res.isSuccess) {
                "Misi 1 (Medusa) berhasil diklaim GRATIS!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Gagal mengklaim Misi 1."
            }
        }
    }

    fun equipSkin(profile: PlayerProfile, skinId: String) {
        viewModelScope.launch {
            val res = repository.equipSkin(profile, skinId)
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal memasang skin."
            } else {
                _actionMessage.value = "Skin berhasil dipasang!"
            }
        }
    }

    private fun stopBattleLoop() {
        battleLoopJob?.cancel()
        battleLoopJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopBattleLoop()
    }

    companion object {
        private const val TAG = "GameViewModel"
        const val GIAT_BOSS_PRICE = 400L
        const val ZOMBIE_KAI_PRICE = 300L
    }
}
