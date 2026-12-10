package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LevelRewardSummary
import com.example.game.ArmyStance
import com.example.game.BattleCanvas
import com.example.game.BattleOutcome
import com.example.game.BattleState
import com.example.game.UnitType

@Composable
fun BattleScreen(
    state: BattleState,
    rewardSummary: LevelRewardSummary?,
    onSummonUnit: (UnitType) -> Unit,
    onChangeStance: (ArmyStance) -> Unit,
    onContinueNextLevel: () -> Unit,
    onRetry: () -> Unit,
    onViewAward: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.Q -> { onChangeStance(ArmyStance.BERTAHAN); true }
                        Key.E -> { onChangeStance(ArmyStance.BERTARUNG); true }
                        Key.One -> { onSummonUnit(UnitType.MINER); true }
                        Key.Two -> { onSummonUnit(UnitType.SICKELBEAR); true }
                        Key.Three -> { if (state.canSummonPemanah) onSummonUnit(UnitType.PEMANAH); true }
                        Key.Four -> { if (state.canSummonSperton) onSummonUnit(UnitType.SPERTON); true }
                        Key.Five -> { if (state.canSummonZombieKai) onSummonUnit(UnitType.ZOMBIE_KAI); true }
                        Key.Six -> { if (state.canSummonGiatBoss) onSummonUnit(UnitType.GIAT_BOSS); true }
                        else -> false
                    }
                } else false
            }
    ) {
        // Top HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("battle_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                }
                Column {
                    Text(
                        text = state.levelTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Patung Kita: ${state.allyStatueHp.toInt()} | Musuh: ${state.enemyStatueHp.toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = "Gold",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${state.gold}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Main Arena Canvas + Overlay Alerts
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            BattleCanvas(state = state)

            // Dramatic Alert Banner
            androidx.compose.animation.AnimatedVisibility(
                visible = state.banner != null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
            ) {
                state.banner?.let { b ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (b.isDanger) Color(0xDD9B1B1B) else Color(0xDD8C5E08),
                        modifier = Modifier.border(
                            1.5.dp,
                            if (b.isDanger) Color(0xFFFF8A80) else Color(0xFFFFE082),
                            RoundedCornerShape(14.dp)
                        )
                    ) {
                        Text(
                            text = b.text,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Tutorial hint banner on Level 2
            state.tutorialHint?.let { hint ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Victory or Defeat Modal
            if (state.outcome != BattleOutcome.ONGOING) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xBB000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .padding(20.dp)
                            .widthIn(max = 460.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val won = state.outcome == BattleOutcome.VICTORY
                            Text(
                                text = if (won) "KEMENANGAN!" else "KALAH!",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (won) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(10.dp))
                            if (won) {
                                Text(
                                    text = when (state.levelNumber) {
                                        3 -> "Patung pemanah hancur! Kamu mendapat +590 Diamond!"
                                        4 -> "Raja Sickbear kalah! Terbuka Skin Raja Sickbear & Pemanah!"
                                        5 -> "Sperton V2 tumbang! Terbuka Skin Sperton, Zombie Kai & Giat Bos di Shopping!"
                                        6 -> "Giat Belukura Raksasa tumbang! Siap menuju Level 7!"
                                        7 -> "CAOS HERE! Kamu mengalahkan Lunar Clops & Zombie Narsclops! +990 Diamond & Misi 1 terbuka di Shopping!"
                                        8 -> "Medusa berhasil dikalahkan! Kamu meraih Penghargaan Juara Agung!"
                                        else -> "Patung musuh berhasil dihancurkan!"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center
                                )
                                rewardSummary?.let { summary ->
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "+${summary.diamondsEarned} Diamond disimpan ke profil!",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Spacer(Modifier.height(18.dp))
                                if (state.levelNumber == 8) {
                                    Button(
                                        onClick = onViewAward,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("view_award_button")
                                    ) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Lihat Penghargaan")
                                    }
                                    Spacer(Modifier.height(8.dp))
                                } else if (state.levelNumber < 7) {
                                    Button(
                                        onClick = onContinueNextLevel,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("continue_next_level_button")
                                    ) {
                                        Text(
                                            if (state.levelNumber == 5) "Lanjut ke Level 6"
                                            else stringResource(R.string.btn_continue_level)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                OutlinedButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("victory_back_button")
                                ) {
                                    Text(stringResource(R.string.btn_back))
                                }
                            } else {
                                Text(
                                    text = "Patung desa hancur! Coba atur pasukan dengan Bertahan & Bertarung lagi.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(18.dp))
                                Button(
                                    onClick = onRetry,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("retry_battle_button")
                                ) {
                                    Text("Coba Lagi")
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("defeat_back_button")
                                ) {
                                    Text(stringResource(R.string.btn_back))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Command & Summon Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Stance buttons: BERTAHAN & BERTARUNG
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val defendSelected = state.stance == ArmyStance.BERTAHAN
                Button(
                    onClick = { onChangeStance(ArmyStance.BERTAHAN) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (defendSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (defendSelected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("stance_defend_button")
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${stringResource(R.string.btn_defend)} (Q)", fontWeight = FontWeight.Bold)
                }

                val attackSelected = state.stance == ArmyStance.BERTARUNG
                Button(
                    onClick = { onChangeStance(ArmyStance.BERTARUNG) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (attackSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("stance_attack_button")
                ) {
                    Icon(Icons.Default.SportsKabaddi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${stringResource(R.string.btn_attack)} (E)", fontWeight = FontWeight.Bold)
                }
            }

            // Summonable Units Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummonButton(UnitType.MINER, state.gold, "summon_miner_button") { onSummonUnit(UnitType.MINER) }
                SummonButton(UnitType.SICKELBEAR, state.gold, "summon_sickelbear_button") { onSummonUnit(UnitType.SICKELBEAR) }
                if (state.canSummonPemanah) {
                    SummonButton(UnitType.PEMANAH, state.gold, "summon_pemanah_button") { onSummonUnit(UnitType.PEMANAH) }
                }
                if (state.canSummonSperton) {
                    SummonButton(UnitType.SPERTON, state.gold, "summon_sperton_button") { onSummonUnit(UnitType.SPERTON) }
                }
                if (state.canSummonZombieKai) {
                    SummonButton(UnitType.ZOMBIE_KAI, state.gold, "summon_zombie_kai_button") { onSummonUnit(UnitType.ZOMBIE_KAI) }
                }
                if (state.canSummonGiatBoss) {
                    SummonButton(UnitType.GIAT_BOSS, state.gold, "summon_giat_boss_button") { onSummonUnit(UnitType.GIAT_BOSS) }
                }
            }
        }
    }
}

@Composable
private fun SummonButton(
    type: UnitType,
    currentGold: Int,
    tag: String,
    onClick: () -> Unit
) {
    val canAfford = currentGold >= type.goldCost
    Button(
        onClick = onClick,
        enabled = canAfford,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier
            .height(54.dp)
            .testTag(tag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(type.displayName, style = MaterialTheme.typography.labelLarge)
            Text("${type.goldCost} Gold", style = MaterialTheme.typography.labelSmall)
        }
    }
}
