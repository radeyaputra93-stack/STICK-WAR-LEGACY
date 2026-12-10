package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Komandan",
    val diamonds: Long = 0L,
    val highestUnlockedLevel: Long = 1L,
    val completedLevels: List<String> = emptyList(),
    val unlockedSkins: List<String> = listOf("default"),
    val equippedSkin: String = "default",
    val ownedGiatBoss: Boolean = false,
    val ownedZombieKai: Boolean = false,
    val claimedMisi1: Boolean = false,
    val hasChampionAward: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ArmySkin(val id: String, val title: String, val description: String) {
    DEFAULT("default", "Klasik Desa", "Armor prajurit besi klasik"),
    RAJA_SICKBEAR("raja_sickbear", "Skin Raja Sickbear", "Mahkota emas & celurit kerajaan (Level 4)"),
    PEMANAH("pemanah", "Skin Pemanah", "Jubah pemanah hutan & anak panah api (Level 4)"),
    SPERTON("sperton", "Skin Sperton", "Perisai Sparta & tombak emas (Level 5)");

    companion object {
        fun fromId(raw: String): ArmySkin =
            entries.firstOrNull { it.id == raw } ?: DEFAULT
    }
}

data class LevelSpec(
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val description: String,
    val rewardText: String
)

object CampaignCatalog {
    val levels = listOf(
        LevelSpec(
            levelNumber = 1,
            title = "Level 1: Kisah Desa",
            subtitle = "Video Cerita Pembuka",
            description = "Desa yang damai diserang hingga patungnya hancur. Kini giliranmu memimpin perang!",
            rewardText = "Buka Tutorial Level 2"
        ),
        LevelSpec(
            levelNumber = 2,
            title = "Level 2: Tutorial",
            subtitle = "Panggil Sickelbear",
            description = "Munculkan Sickelbear bersenjata celurit lalu serang dan hancurkan patung musuh.",
            rewardText = "Buka Level 3"
        ),
        LevelSpec(
            levelNumber = 3,
            title = "Level 3: Hujan Panah",
            subtitle = "Lawan Pemanah & Patung Pemanah",
            description = "Miner mencari gold. Saat gold 100 munculkan Sickelbear! Gunakan tombol Bertahan & Bertarung.",
            rewardText = "+590 Diamond"
        ),
        LevelSpec(
            levelNumber = 4,
            title = "Level 4: Raja Sickbear",
            subtitle = "Duel Pasukan Celurit",
            description = "Pasukan musuh maju saat kuat! Saat patung hampir hancur, Raja Sickbear akan keluar!",
            rewardText = "Skin Raja Sickbear & Pemanah"
        ),
        LevelSpec(
            levelNumber = 5,
            title = "Level 5: Sperton V2",
            subtitle = "Kebangkitan Pasukan Zombie",
            description = "Sperton V2 muncul dan memanggil Zombie! Dapatkan 200.000 Gold untuk membalas!",
            rewardText = "Skin Sperton + Buka Shop Kai & Giat Bos"
        ),
        LevelSpec(
            levelNumber = 6,
            title = "Level 6: Giat Belukura",
            subtitle = "Raksasa Berperisai",
            description = "Hati-hati! Giat Belukura Raksasa berjaga di medan tempur dengan daya tahan tinggi.",
            rewardText = "Buka Level 7"
        ),
        LevelSpec(
            levelNumber = 7,
            title = "Level 7: Lunar Clops",
            subtitle = "Bos Raksasa & Zombie Narsclops",
            description = "Hancurkan patung belum cukup! Kalahkan Lunar Clops raksasa & Zombie Narsclops bersama Giat Bos!",
            rewardText = "+990 Diamond & Misi 1"
        ),
        LevelSpec(
            levelNumber = 8,
            title = "Misi 1: Medusa",
            subtitle = "Kutukan Batu & Bantuan Lunar Clops",
            description = "Medusa mengubah pasukan jadi batu! Gunakan Giat Bos & Lunar Clops untuk menang!",
            rewardText = "Penghargaan Juara Agung"
        )
    )
}
