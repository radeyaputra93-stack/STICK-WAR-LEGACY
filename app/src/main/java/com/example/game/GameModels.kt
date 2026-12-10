package com.example.game

import com.example.data.ArmySkin

enum class Team { ALLY, ENEMY }

enum class ArmyStance { BERTAHAN, BERTARUNG }

enum class UnitType(
    val displayName: String,
    val goldCost: Int,
    val maxHp: Float,
    val damage: Float,
    val speed: Float,
    val attackRange: Float,
    val attackCooldown: Float,
    val scale: Float = 1f
) {
    MINER("Miner", 50, 90f, 8f, 68f, 30f, 1.0f, 0.95f),
    SICKELBEAR("Sickelbear", 100, 175f, 26f, 86f, 44f, 0.72f, 1.05f),
    PEMANAH("Pemanah", 130, 120f, 24f, 70f, 265f, 1.05f, 1.0f),
    SPERTON("Sperton", 180, 340f, 38f, 68f, 52f, 0.9f, 1.18f),
    ZOMBIE_KAI("Zombie Kai", 220, 260f, 34f, 64f, 210f, 1.15f, 1.15f),
    GIAT_BOSS("Giat Bos", 350, 1650f, 130f, 52f, 250f, 1.25f, 1.95f),
    LUNAR_CLOPS_ALLY("Lunar Clops", 0, 2200f, 155f, 48f, 280f, 1.35f, 2.25f),
    ZOMBIE_NARSCLOPS_ALLY("Zombie Narsclops", 0, 1950f, 165f, 56f, 290f, 1.15f, 2.0f),
    ALLY_ZOMBIE("Zombie", 0, 115f, 18f, 74f, 40f, 0.85f, 0.95f),

    RAJA_SICKBEAR("Raja Sickbear", 0, 950f, 64f, 72f, 62f, 0.75f, 1.5f),
    SPERTON_V2("Sperton V2", 0, 1350f, 75f, 58f, 72f, 0.85f, 1.55f),
    ENEMY_ZOMBIE("Zombie", 0, 110f, 16f, 72f, 40f, 0.9f, 0.95f),
    GIAT_BELUKURA("Giat Belukura", 0, 2300f, 95f, 40f, 85f, 1.35f, 2.1f),
    LUNAR_CLOPS_BOSS("Lunar Clops", 0, 2600f, 125f, 36f, 320f, 1.4f, 3.2f),
    ZOMBIE_NARSCLOPS_BOSS("Zombie Narsclops", 0, 2800f, 135f, 46f, 310f, 1.25f, 2.2f),
    MEDUSA_BOSS("Medusa", 0, 2100f, 85f, 48f, 240f, 1.2f, 1.55f)
}

enum class Level7Phase {
    STATUE_SIEGE,
    LUNAR_CLOPS_ACTIVE,
    LUNAR_FALLING_REVEAL,
    ZOMBIE_NARSCLOPS_ACTIVE,
    CAOS_HERE_FINALE,
    DONE
}

enum class Misi1Phase {
    WAVE_ONE_MEDUSA,
    WAVE_TWO_DOUBLE_MEDUSA,
    DONE
}

data class BattleUnit(
    val id: Long,
    val type: UnitType,
    val team: Team,
    val x: Float,
    val hp: Float,
    val maxHp: Float,
    val cooldown: Float = 0f,
    val attackAnimTimer: Float = 0f,
    val walkPhase: Float = 0f,
    val petrifiedTimer: Float = 0f,
    val carryingGold: Boolean = false,
    val specialCooldown: Float = 2.5f,
    val laserBeamTimer: Float = 0f,
    val laserTargetX: Float = 0f
) {
    val isAlive: Boolean get() = hp > 0f
    val isLeglessFloating: Boolean
        get() = type == UnitType.ZOMBIE_NARSCLOPS_BOSS || type == UnitType.ZOMBIE_NARSCLOPS_ALLY
    val isStoneImmune: Boolean
        get() = type == UnitType.GIAT_BOSS ||
            type == UnitType.LUNAR_CLOPS_ALLY ||
            type == UnitType.ZOMBIE_NARSCLOPS_ALLY
}

enum class ProjectileKind { ARROW, FIRE_ARROW, DARK_BOLT, PETRIFY_WAVE }

data class Projectile(
    val id: Long,
    val kind: ProjectileKind,
    val team: Team,
    val x: Float,
    val yOffset: Float,
    val vx: Float,
    val damage: Float,
    val antiMedusaBonus: Boolean = false
)

data class LaserBeamEffect(
    val id: Long,
    val startX: Float,
    val startYFactor: Float,
    val endX: Float,
    val isLunar: Boolean,
    val timer: Float
)

data class FallenCorpse(
    val x: Float,
    val showLunarMoonBack: Boolean,
    val timer: Float
)

data class CaosFinaleState(
    val active: Boolean = false,
    val corpseX: Float = 660f,
    val timer: Float = 0f
)

data class BattleBanner(
    val text: String,
    val isDanger: Boolean = true,
    val timer: Float = 3.2f
)

enum class BattleOutcome { ONGOING, VICTORY, DEFEAT }

data class BattleState(
    val levelNumber: Int,
    val levelTitle: String,
    val gold: Int,
    val allyStatueHp: Float,
    val allyStatueMaxHp: Float,
    val enemyStatueHp: Float,
    val enemyStatueMaxHp: Float,
    val enemyStatueShootsArrows: Boolean = false,
    val stance: ArmyStance = ArmyStance.BERTARUNG,
    val equippedSkin: ArmySkin = ArmySkin.DEFAULT,
    val units: List<BattleUnit> = emptyList(),
    val projectiles: List<Projectile> = emptyList(),
    val lasers: List<LaserBeamEffect> = emptyList(),
    val fallenCorpse: FallenCorpse? = null,
    val caosFinale: CaosFinaleState = CaosFinaleState(),
    val banner: BattleBanner? = null,
    val tutorialHint: String? = null,
    val tutorialSummonedSickelbear: Boolean = false,
    val elapsedTime: Float = 0f,
    val level4BossSpawned: Boolean = false,
    val level5BossSpawned: Boolean = false,
    val level5GoldBonusGiven: Boolean = false,
    val level6BannerShown: Boolean = false,
    val level7Phase: Level7Phase = Level7Phase.STATUE_SIEGE,
    val misi1Phase: Misi1Phase = Misi1Phase.WAVE_ONE_MEDUSA,
    val enemyWaveTimer: Float = 2.0f,
    val statueArrowTimer: Float = 1.8f,
    val outcome: BattleOutcome = BattleOutcome.ONGOING,
    val canSummonPemanah: Boolean = false,
    val canSummonSperton: Boolean = false,
    val canSummonZombieKai: Boolean = false,
    val canSummonGiatBoss: Boolean = false
)
