package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ArmySkin
import com.example.data.PlayerProfile

@Composable
fun ShopScreen(
    profile: PlayerProfile,
    onBuyGiatBoss: () -> Unit,
    onBuyZombieKai: () -> Unit,
    onClaimMisi1: () -> Unit,
    onPlayMisi1: () -> Unit,
    onEquipSkin: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val level5Done = profile.completedLevels.contains("5") || profile.highestUnlockedLevel >= 6L
    val level7Done = profile.completedLevels.contains("7") || profile.highestUnlockedLevel >= 8L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("shop_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "SHOPPING STICK WAR",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Diamond, contentDescription = "Diamond", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${profile.diamonds}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Pasukan Legendaris & Misi Baru",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. Beli Giat Bos
            item {
                ShopItemCard(
                    title = "Beli Giat Bos",
                    description = "Raksasa super kuat dengan serangan laser seperti Lunar Clops! Kelemahan utama Medusa!",
                    priceLabel = "${GameViewModel.GIAT_BOSS_PRICE} Diamond",
                    unlocked = level5Done || profile.ownedGiatBoss,
                    lockedReason = "Selesaikan Level 5 untuk membuka",
                    owned = profile.ownedGiatBoss,
                    canAfford = profile.diamonds >= GameViewModel.GIAT_BOSS_PRICE,
                    buttonTag = "buy_giat_boss_button",
                    onBuy = onBuyGiatBoss
                )
            }

            // 2. Beli Zombie Kai
            item {
                ShopItemCard(
                    title = "Beli Zombie Kai",
                    description = "Penyihir kegelapan yang memanggil pasukan Zombie sekutu ke medan perang!",
                    priceLabel = "${GameViewModel.ZOMBIE_KAI_PRICE} Diamond",
                    unlocked = level5Done || profile.ownedZombieKai,
                    lockedReason = "Selesaikan Level 5 untuk membuka",
                    owned = profile.ownedZombieKai,
                    canAfford = profile.diamonds >= GameViewModel.ZOMBIE_KAI_PRICE,
                    buttonTag = "buy_zombie_kai_button",
                    onBuy = onBuyZombieKai
                )
            }

            // 3. Misi 1 (Harga FREE!)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Misi 1: Tantangan Medusa",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Medusa mengubah pasukan menjadi batu! Dapatkan bantuan Lunar Clops & menangkan Penghargaan Juara.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Harga: FREE (GRATIS)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        when {
                            profile.claimedMisi1 -> {
                                Button(
                                    onClick = onPlayMisi1,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                    modifier = Modifier.testTag("play_misi1_button")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mainkan")
                                }
                            }
                            level7Done -> {
                                Button(
                                    onClick = onClaimMisi1,
                                    modifier = Modifier.testTag("claim_misi1_free_button")
                                ) {
                                    Text("Beli FREE")
                                }
                            }
                            else -> {
                                OutlinedButton(onClick = {}, enabled = false) {
                                    Icon(Icons.Default.Lock, contentDescription = "Terkunci", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Lv 7")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Skin Pasukan",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(ArmySkin.entries) { skin ->
                val unlocked = profile.unlockedSkins.contains(skin.id)
                val equipped = profile.equippedSkin == skin.id
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = skin.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = skin.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        when {
                            equipped -> {
                                OutlinedButton(onClick = {}, enabled = false) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Dipakai")
                                }
                            }
                            unlocked -> {
                                Button(
                                    onClick = { onEquipSkin(skin.id) },
                                    modifier = Modifier.testTag("equip_skin_${skin.id}_button")
                                ) {
                                    Text("Pakai")
                                }
                            }
                            else -> {
                                OutlinedButton(onClick = {}, enabled = false) {
                                    Icon(Icons.Default.Lock, contentDescription = "Terkunci", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopItemCard(
    title: String,
    description: String,
    priceLabel: String,
    unlocked: Boolean,
    lockedReason: String,
    owned: Boolean,
    canAfford: Boolean,
    buttonTag: String,
    onBuy: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (unlocked) priceLabel else lockedReason,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (unlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            when {
                owned -> {
                    OutlinedButton(onClick = {}, enabled = false) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Dimiliki")
                    }
                }
                unlocked -> {
                    Button(
                        onClick = onBuy,
                        enabled = canAfford,
                        modifier = Modifier.testTag(buttonTag)
                    ) {
                        Text("Beli")
                    }
                }
                else -> {
                    OutlinedButton(onClick = {}, enabled = false) {
                        Icon(Icons.Default.Lock, contentDescription = "Terkunci", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
