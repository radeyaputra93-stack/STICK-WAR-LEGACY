package com.example.game

import com.example.data.ArmySkin
import com.example.data.PlayerProfile
import kotlin.math.abs
import kotlin.random.Random

class BattleEngine {
    companion object {
        const val ALLY_STATUE_X = 85f
        const val GOLD_MINE_X = 185f
        const val DEFEND_LINE_X = 255f
        const val ENEMY_STATUE_X = 915f
        const val MIN_X = 50f
        const val MAX_X = 960f
    }

    private var nextId = 1L
    private fun allocId(): Long = nextId++

    fun createInitialState(levelNumber: Int, profile: PlayerProfile): BattleState {
        nextId = 1L
        val skin = ArmySkin.fromId(profile.equippedSkin)
        val hasPemanah = levelNumber >= 5 || profile.unlockedSkins.contains(ArmySkin.PEMANAH.id)
        val hasSperton = levelNumber >= 6 || profile.unlockedSkins.contains(ArmySkin.SPERTON.id)
        val hasZombieKai = profile.ownedZombieKai
        val hasGiatBoss = profile.ownedGiatBoss

        val (allyMax, enemyMax, startGold) = when (levelNumber) {
            2 -> Triple(900f, 550f, 160)
            3 -> Triple(1100f, 950f, 120)
            4 -> Triple(1300f, 1250f, 180)
            5 -> Triple(1500f, 1600f, 220)
            6 -> Triple(1700f, 1900f, 260)
            7 -> Triple(2200f, 1650f, 340)
            8 -> Triple(2400f, 1800f, 420)
            else -> Triple(1000f, 800f, 150)
        }

        val initialUnits = mutableListOf(
            spawnUnit(UnitType.MINER, Team.ALLY, ALLY_STATUE_X + 35f)
        )
        var initialBanner: BattleBanner? = null
        var tutorialHint: String? = null

        when (levelNumber) {
            2 -> {
                tutorialHint = "Tutorial: Tekan tombol SICKELBEAR (100 Gold) lalu tekan BERTARUNG untuk menghancurkan patung musuh!"
                initialBanner = BattleBanner("LEVEL 2: TUTORIAL — PANGGIL SICKELBEAR!", isDanger = false, timer = 3.2f)
                initialUnits.add(spawnUnit(UnitType.SICKELBEAR, Team.ENEMY, ENEMY_STATUE_X - 70f))
            }
            3 -> {
                initialBanner = BattleBanner("LEVEL 3: AWAS PEMANAH & PATUNG PEMANAH!", isDanger = true, timer = 3.2f)
                initialUnits.add(spawnUnit(UnitType.PEMANAH, Team.ENEMY, ENEMY_STATUE_X - 90f))
            }
            4 -> {
                initialBanner = BattleBanner("LEVEL 4: PASUKAN SICKELBEAR MUSUH!", isDanger = true, timer = 3.0f)
                initialUnits.add(spawnUnit(UnitType.SICKELBEAR, Team.ENEMY, ENEMY_STATUE_X - 70f))
                initialUnits.add(spawnUnit(UnitType.SICKELBEAR, Team.ENEMY, ENEMY_STATUE_X - 110f))
            }
            5 -> {
                initialBanner = BattleBanner("ABA-ABA DIMULAI! BERSIAP LAWAN SPERTON!", isDanger = true, timer = 2.6f)
                initialUnits.add(spawnUnit(UnitType.SPERTON, Team.ENEMY, ENEMY_STATUE_X - 75f))
            }
            6 -> {
                initialBanner = BattleBanner("GIAT BELUKURA RAKSASA HATI-HATI!", isDanger = true, timer = 4.0f)
                initialUnits.add(spawnUnit(UnitType.GIAT_BELUKURA, Team.ENEMY, ENEMY_STATUE_X - 110f))
                initialUnits.add(spawnUnit(UnitType.SPERTON, Team.ENEMY, ENEMY_STATUE_X - 60f))
            }
            7 -> {
                initialBanner = BattleBanner("LEVEL 7: HANCURKAN PATUNG — LUNAR CLOPS MENANTI!", isDanger = true, timer = 3.5f)
                initialUnits.add(spawnUnit(UnitType.SPERTON, Team.ENEMY, ENEMY_STATUE_X - 80f))
                initialUnits.add(spawnUnit(UnitType.PEMANAH, Team.ENEMY, ENEMY_STATUE_X - 125f))
            }
            8 -> {
                initialBanner = BattleBanner("MEDUSA DI SINI! HATI-HATI! (KELEMAHAN: GIAT BOS & LUNAR CLOPS)", isDanger = true, timer = 4.2f)
                initialUnits.add(spawnUnit(UnitType.MEDUSA_BOSS, Team.ENEMY, ENEMY_STATUE_X - 130f))
                initialUnits.add(spawnUnit(UnitType.SPERTON, Team.ENEMY, ENEMY_STATUE_X - 75f))
            }
        }

        return BattleState(
            levelNumber = levelNumber,
            levelTitle = when (levelNumber) {
                2 -> "Level 2: Tutorial"
                3 -> "Level 3: Pemanah"
                4 -> "Level 4: Raja Sickbear"
                5 -> "Level 5: Sperton V2"
                6 -> "Level 6: Giat Belukura"
                7 -> "Level 7: Lunar Clops"
                8 -> "Misi 1: Medusa"
                else -> "Level $levelNumber"
            },
            gold = startGold,
            allyStatueHp = allyMax,
            allyStatueMaxHp = allyMax,
            enemyStatueHp = enemyMax,
            enemyStatueMaxHp = enemyMax,
            enemyStatueShootsArrows = (levelNumber == 3),
            stance = if (levelNumber == 2) ArmyStance.BERTAHAN else ArmyStance.BERTARUNG,
            equippedSkin = skin,
            units = initialUnits,
            banner = initialBanner,
            tutorialHint = tutorialHint,
            level6BannerShown = (levelNumber == 6),
            canSummonPemanah = hasPemanah,
            canSummonSperton = hasSperton,
            canSummonZombieKai = hasZombieKai,
            canSummonGiatBoss = hasGiatBoss
        )
    }

    private fun spawnUnit(type: UnitType, team: Team, x: Float): BattleUnit {
        return BattleUnit(
            id = allocId(),
            type = type,
            team = team,
            x = x.coerceIn(MIN_X, MAX_X),
            hp = type.maxHp,
            maxHp = type.maxHp,
            cooldown = 0.25f,
            specialCooldown = if (type == UnitType.MEDUSA_BOSS) 3.5f else 2.8f
        )
    }

    fun summonAlly(state: BattleState, type: UnitType): BattleState {
        if (state.outcome != BattleOutcome.ONGOING) return state
        if (state.gold < type.goldCost) return state
        val spawnX = ALLY_STATUE_X + 35f + Random.nextFloat() * 18f
        val newUnit = spawnUnit(type, Team.ALLY, spawnX)
        val newHint = if (state.levelNumber == 2 && type == UnitType.SICKELBEAR) {
            "Bagus! Sekarang tekan BERTARUNG untuk menyerbu patung musuh!"
        } else {
            state.tutorialHint
        }
        return state.copy(
            gold = state.gold - type.goldCost,
            units = state.units + newUnit,
            tutorialSummonedSickelbear = state.tutorialSummonedSickelbear || type == UnitType.SICKELBEAR,
            tutorialHint = newHint
        )
    }

    fun setStance(state: BattleState, stance: ArmyStance): BattleState {
        val hint = if (state.levelNumber == 2 && stance == ArmyStance.BERTARUNG && state.tutorialSummonedSickelbear) {
            "Pasukan maju! Hancurkan patung musuh untuk menang!"
        } else {
            state.tutorialHint
        }
        return state.copy(stance = stance, tutorialHint = hint)
    }

    fun tick(state: BattleState, dtRaw: Float): BattleState {
        if (state.outcome != BattleOutcome.ONGOING) return state
        val dt = dtRaw.coerceIn(0.005f, 0.05f)
        var s = state.copy(elapsedTime = state.elapsedTime + dt)

        // Passive trickle gold so player is never hard-locked
        val passiveTick = ((s.elapsedTime * 10).toInt() != ((s.elapsedTime - dt) * 10).toInt())
        if (passiveTick) {
            s = s.copy(gold = s.gold + 2)
        }

        // Level-specific scripted events
        s = handleScriptedLevelEvents(s, dt)

        // If Caos Finale is animating in Level 7, advance finale timer -> Victory
        if (s.levelNumber == 7 && s.level7Phase == Level7Phase.CAOS_HERE_FINALE) {
            val nextTimer = s.caosFinale.timer - dt
            return if (nextTimer <= 0f) {
                s.copy(
                    level7Phase = Level7Phase.DONE,
                    caosFinale = s.caosFinale.copy(active = false),
                    outcome = BattleOutcome.VICTORY
                )
            } else {
                s.copy(
                    caosFinale = s.caosFinale.copy(timer = nextTimer),
                    banner = s.banner?.let {
                        val t = it.timer - dt
                        if (t > 0f) it.copy(timer = t) else null
                    }
                )
            }
        }

        // Update lasers & fallen corpse fade
        val nextLasers = s.lasers.mapNotNull { l ->
            val nt = l.timer - dt
            if (nt > 0f) l.copy(timer = nt) else null
        }
        val nextCorpse = s.fallenCorpse?.let { c ->
            val nt = c.timer - dt
            if (nt > 0f) c.copy(timer = nt) else null
        }
        val nextBanner = s.banner?.let { b ->
            val nt = b.timer - dt
            if (nt > 0f) b.copy(timer = nt) else null
        }
        s = s.copy(lasers = nextLasers, fallenCorpse = nextCorpse, banner = nextBanner)

        // Process units
        val unitsMutable = s.units.map { it.copy() }.toMutableList()
        val newProjectiles = s.projectiles.toMutableList()
        val newLasers = s.lasers.toMutableList()
        var allyGoldEarned = 0
        var allyStatueHp = s.allyStatueHp
        var enemyStatueHp = s.enemyStatueHp
        var bannerOverride: BattleBanner? = s.banner

        // Enemy AI aggression check for Level 4 ("jika team musuh kuat mereka maju")
        val enemyCombatCount = unitsMutable.count { it.team == Team.ENEMY && it.type != UnitType.MINER }
        val allyCombatCount = unitsMutable.count { it.team == Team.ALLY && it.type != UnitType.MINER }
        val enemyShouldPush = when (s.levelNumber) {
            4 -> enemyCombatCount >= allyCombatCount || enemyCombatCount >= 3 || s.level4BossSpawned
            else -> true
        }

        val spawnedSummons = mutableListOf<BattleUnit>()

        for (i in unitsMutable.indices) {
            var u = unitsMutable[i]
            if (!u.isAlive) continue

            // Cooldowns
            u = u.copy(
                cooldown = (u.cooldown - dt).coerceAtLeast(0f),
                attackAnimTimer = (u.attackAnimTimer - dt).coerceAtLeast(0f),
                laserBeamTimer = (u.laserBeamTimer - dt).coerceAtLeast(0f),
                specialCooldown = (u.specialCooldown - dt).coerceAtLeast(0f)
            )

            // Petrified state (Medusa scream)
            if (u.petrifiedTimer > 0f) {
                u = u.copy(petrifiedTimer = (u.petrifiedTimer - dt).coerceAtLeast(0f))
                unitsMutable[i] = u
                continue
            }

            // Miner loop
            if (u.type == UnitType.MINER && u.team == Team.ALLY) {
                if (!u.carryingGold) {
                    if (abs(u.x - GOLD_MINE_X) > 10f) {
                        val dir = if (GOLD_MINE_X > u.x) 1f else -1f
                        u = u.copy(
                            x = u.x + dir * u.type.speed * dt,
                            walkPhase = u.walkPhase + dt * 9f
                        )
                    } else if (u.cooldown <= 0f) {
                        u = u.copy(
                            carryingGold = true,
                            cooldown = 1.1f,
                            attackAnimTimer = 0.45f
                        )
                    }
                } else {
                    if (abs(u.x - ALLY_STATUE_X) > 25f) {
                        u = u.copy(
                            x = u.x - u.type.speed * dt,
                            walkPhase = u.walkPhase + dt * 9f
                        )
                    } else {
                        allyGoldEarned += 35
                        u = u.copy(carryingGold = false, cooldown = 0.4f)
                    }
                }
                unitsMutable[i] = u
                continue
            }

            // Special Boss / Summoner abilities
            if (u.type == UnitType.SPERTON_V2 && u.specialCooldown <= 0f) {
                spawnedSummons += spawnUnit(UnitType.ENEMY_ZOMBIE, Team.ENEMY, u.x - 24f)
                spawnedSummons += spawnUnit(UnitType.ENEMY_ZOMBIE, Team.ENEMY, u.x - 42f)
                u = u.copy(specialCooldown = 5.5f, attackAnimTimer = 0.4f)
            } else if (u.type == UnitType.ZOMBIE_KAI && u.specialCooldown <= 0f) {
                spawnedSummons += spawnUnit(UnitType.ALLY_ZOMBIE, Team.ALLY, u.x + 24f)
                u = u.copy(specialCooldown = 6.0f, attackAnimTimer = 0.4f)
            } else if (u.type == UnitType.MEDUSA_BOSS && u.specialCooldown <= 0f) {
                // Petrify Scream! Turns non-giant/non-lunar allies nearby into stone!
                var petrifiedAny = false
                for (j in unitsMutable.indices) {
                    val target = unitsMutable[j]
                    if (target.team == Team.ALLY && target.isAlive && !target.isStoneImmune &&
                        abs(target.x - u.x) <= 340f
                    ) {
                        unitsMutable[j] = target.copy(petrifiedTimer = 3.2f)
                        petrifiedAny = true
                    }
                }
                if (petrifiedAny) {
                    bannerOverride = BattleBanner("MEDUSA BERTERIAK! PASUKAN JADI BATU!", isDanger = true, timer = 2.4f)
                }
                newProjectiles += Projectile(
                    id = allocId(),
                    kind = ProjectileKind.PETRIFY_WAVE,
                    team = Team.ENEMY,
                    x = u.x - 20f,
                    yOffset = 34f,
                    vx = -220f,
                    damage = 18f
                )
                u = u.copy(specialCooldown = 6.2f, attackAnimTimer = 0.55f)
            }

            // Target selection
            val opponents = unitsMutable.withIndex()
                .filter { (_, other) -> other.isAlive && other.team != u.team }
            val nearestEnemy = opponents.minByOrNull { (_, other) -> abs(other.x - u.x) }

            val enemyBaseX = if (u.team == Team.ALLY) ENEMY_STATUE_X else ALLY_STATUE_X
            val enemyBaseAlive = if (u.team == Team.ALLY) enemyStatueHp > 0f else allyStatueHp > 0f

            // Stance control for allies
            if (u.team == Team.ALLY && s.stance == ArmyStance.BERTAHAN) {
                val closeThreat = nearestEnemy?.takeIf { abs(it.value.x - u.x) <= maxOf(u.type.attackRange, 130f) }
                if (closeThreat != null && abs(closeThreat.value.x - u.x) <= u.type.attackRange) {
                    if (u.cooldown <= 0f) {
                        val res = performAttack(u, closeThreat.index, unitsMutable, newProjectiles, newLasers, s.equippedSkin)
                        u = res.first
                        if (res.second > 0f) {
                            if (u.team == Team.ALLY) enemyStatueHp = (enemyStatueHp - res.second).coerceAtLeast(0f)
                        }
                    }
                } else {
                    val holdX = if (u.type == UnitType.PEMANAH || u.type == UnitType.ZOMBIE_KAI) DEFEND_LINE_X - 45f else DEFEND_LINE_X
                    if (abs(u.x - holdX) > 16f) {
                        val dir = if (holdX > u.x) 1f else -1f
                        u = u.copy(
                            x = (u.x + dir * u.type.speed * dt).coerceIn(MIN_X, MAX_X),
                            walkPhase = u.walkPhase + dt * 8f
                        )
                    }
                }
                unitsMutable[i] = u
                continue
            }

            // Enemy Level 4 defensive hold when weak
            if (u.team == Team.ENEMY && !enemyShouldPush) {
                val closeAlly = nearestEnemy?.takeIf { abs(it.value.x - u.x) <= u.type.attackRange }
                if (closeAlly != null) {
                    if (u.cooldown <= 0f) {
                        val res = performAttack(u, closeAlly.index, unitsMutable, newProjectiles, newLasers, s.equippedSkin)
                        u = res.first
                    }
                } else {
                    val holdX = ENEMY_STATUE_X - 110f
                    if (abs(u.x - holdX) > 20f) {
                        val dir = if (holdX > u.x) 1f else -1f
                        u = u.copy(
                            x = (u.x + dir * u.type.speed * dt).coerceIn(MIN_X, MAX_X),
                            walkPhase = u.walkPhase + dt * 7f
                        )
                    }
                }
                unitsMutable[i] = u
                continue
            }

            // Standard Attack / Advance
            val distToEnemyUnit = nearestEnemy?.let { abs(it.value.x - u.x) } ?: Float.MAX_VALUE
            val distToEnemyStatue = if (enemyBaseAlive) abs(enemyBaseX - u.x) else Float.MAX_VALUE

            if (nearestEnemy != null && distToEnemyUnit <= u.type.attackRange) {
                if (u.cooldown <= 0f) {
                    val res = performAttack(u, nearestEnemy.index, unitsMutable, newProjectiles, newLasers, s.equippedSkin)
                    u = res.first
                }
            } else if (enemyBaseAlive && distToEnemyStatue <= u.type.attackRange + 18f) {
                if (u.cooldown <= 0f) {
                    val dmg = computeUnitDamage(u, targetIsMedusa = false, skin = s.equippedSkin)
                    if (u.type == UnitType.PEMANAH || u.type == UnitType.ZOMBIE_KAI) {
                        val dir = if (u.team == Team.ALLY) 1f else -1f
                        val kind = when {
                            u.type == UnitType.ZOMBIE_KAI -> ProjectileKind.DARK_BOLT
                            s.equippedSkin == ArmySkin.PEMANAH && u.team == Team.ALLY -> ProjectileKind.FIRE_ARROW
                            else -> ProjectileKind.ARROW
                        }
                        newProjectiles += Projectile(
                            id = allocId(),
                            kind = kind,
                            team = u.team,
                            x = u.x + dir * 14f,
                            yOffset = 28f,
                            vx = dir * 320f,
                            damage = dmg
                        )
                    } else if (u.type == UnitType.GIAT_BOSS ||
                        u.type == UnitType.LUNAR_CLOPS_BOSS ||
                        u.type == UnitType.LUNAR_CLOPS_ALLY ||
                        u.type == UnitType.ZOMBIE_NARSCLOPS_BOSS ||
                        u.type == UnitType.ZOMBIE_NARSCLOPS_ALLY
                    ) {
                        newLasers += LaserBeamEffect(
                            id = allocId(),
                            startX = u.x,
                            startYFactor = if (u.type == UnitType.LUNAR_CLOPS_BOSS) 0.25f else 0.68f,
                            endX = enemyBaseX,
                            isLunar = (u.team == Team.ENEMY),
                            timer = 0.32f
                        )
                        if (u.team == Team.ALLY) {
                            enemyStatueHp = (enemyStatueHp - dmg).coerceAtLeast(0f)
                        } else {
                            allyStatueHp = (allyStatueHp - dmg).coerceAtLeast(0f)
                        }
                    } else {
                        if (u.team == Team.ALLY) {
                            enemyStatueHp = (enemyStatueHp - dmg).coerceAtLeast(0f)
                        } else {
                            allyStatueHp = (allyStatueHp - dmg).coerceAtLeast(0f)
                        }
                    }
                    u = u.copy(cooldown = u.type.attackCooldown, attackAnimTimer = 0.32f)
                }
            } else {
                val moveDir = if (u.team == Team.ALLY) 1f else -1f
                u = u.copy(
                    x = (u.x + moveDir * u.type.speed * dt).coerceIn(MIN_X, MAX_X),
                    walkPhase = u.walkPhase + dt * 9f
                )
            }

            unitsMutable[i] = u
        }

        // Update projectiles
        val survivingProjectiles = mutableListOf<Projectile>()
        for (p in newProjectiles) {
            val nextX = p.x + p.vx * dt
            if (nextX < MIN_X - 20f || nextX > MAX_X + 20f) continue
            var hit = false
            for (j in unitsMutable.indices) {
                val target = unitsMutable[j]
                if (target.isAlive && target.team != p.team && abs(target.x - nextX) <= 22f) {
                    val mult = if (p.antiMedusaBonus && target.type == UnitType.MEDUSA_BOSS) 2.5f else 1f
                    unitsMutable[j] = target.copy(hp = (target.hp - p.damage * mult).coerceAtLeast(0f))
                    hit = true
                    break
                }
            }
            if (!hit) {
                val statueX = if (p.team == Team.ALLY) ENEMY_STATUE_X else ALLY_STATUE_X
                val statueAlive = if (p.team == Team.ALLY) enemyStatueHp > 0f else allyStatueHp > 0f
                if (statueAlive && abs(statueX - nextX) <= 26f) {
                    if (p.team == Team.ALLY) {
                        enemyStatueHp = (enemyStatueHp - p.damage).coerceAtLeast(0f)
                    } else {
                        allyStatueHp = (allyStatueHp - p.damage).coerceAtLeast(0f)
                    }
                    hit = true
                }
            }
            if (!hit) {
                survivingProjectiles += p.copy(x = nextX)
            }
        }

        // Check Misi 1 Ally Lunar Clops -> Zombie Narsclops transformation!
        if (s.levelNumber == 8) {
            for (idx in unitsMutable.indices) {
                val u = unitsMutable[idx]
                if (!u.isAlive && u.type == UnitType.LUNAR_CLOPS_ALLY) {
                    unitsMutable[idx] = spawnUnit(UnitType.ZOMBIE_NARSCLOPS_ALLY, Team.ALLY, u.x)
                    bannerOverride = BattleBanner(
                        "LUNAR CLOPS JADI ZOMBIE NARSCLOPS!",
                        isDanger = false,
                        timer = 3.2f
                    )
                }
            }
        }

        val aliveUnits = unitsMutable.filter { it.isAlive } + spawnedSummons

        s = s.copy(
            gold = s.gold + allyGoldEarned,
            allyStatueHp = allyStatueHp,
            enemyStatueHp = enemyStatueHp,
            units = aliveUnits,
            projectiles = survivingProjectiles,
            lasers = newLasers,
            banner = bannerOverride
        )

        // Check Defeat
        if (s.allyStatueHp <= 0f) {
            return s.copy(outcome = BattleOutcome.DEFEAT)
        }

        // Check Phase Transitions & Victory
        s = evaluateVictoryAndPhases(s)
        return s
    }

    private fun performAttack(
        attacker: BattleUnit,
        targetIdx: Int,
        units: MutableList<BattleUnit>,
        projectiles: MutableList<Projectile>,
        lasers: MutableList<LaserBeamEffect>,
        skin: ArmySkin
    ): Pair<BattleUnit, Float> {
        val target = units[targetIdx]
        val isMedusa = target.type == UnitType.MEDUSA_BOSS
        val dmg = computeUnitDamage(attacker, isMedusa, skin)
        val dir = if (target.x >= attacker.x) 1f else -1f

        when (attacker.type) {
            UnitType.PEMANAH, UnitType.ZOMBIE_KAI -> {
                val kind = when {
                    attacker.type == UnitType.ZOMBIE_KAI -> ProjectileKind.DARK_BOLT
                    skin == ArmySkin.PEMANAH && attacker.team == Team.ALLY -> ProjectileKind.FIRE_ARROW
                    else -> ProjectileKind.ARROW
                }
                projectiles += Projectile(
                    id = allocId(),
                    kind = kind,
                    team = attacker.team,
                    x = attacker.x + dir * 14f,
                    yOffset = 28f,
                    vx = dir * 320f,
                    damage = dmg
                )
            }
            UnitType.GIAT_BOSS,
            UnitType.LUNAR_CLOPS_BOSS,
            UnitType.LUNAR_CLOPS_ALLY,
            UnitType.ZOMBIE_NARSCLOPS_BOSS,
            UnitType.ZOMBIE_NARSCLOPS_ALLY -> {
                lasers += LaserBeamEffect(
                    id = allocId(),
                    startX = attacker.x,
                    startYFactor = if (attacker.type == UnitType.LUNAR_CLOPS_BOSS) 0.25f else 0.66f,
                    endX = target.x,
                    isLunar = (attacker.team == Team.ENEMY),
                    timer = 0.30f
                )
                units[targetIdx] = target.copy(hp = (target.hp - dmg).coerceAtLeast(0f))
            }
            else -> {
                units[targetIdx] = target.copy(hp = (target.hp - dmg).coerceAtLeast(0f))
            }
        }

        val updatedAttacker = attacker.copy(
            cooldown = attacker.type.attackCooldown,
            attackAnimTimer = 0.32f
        )
        return updatedAttacker to 0f
    }

    private fun computeUnitDamage(unit: BattleUnit, targetIsMedusa: Boolean, skin: ArmySkin): Float {
        var dmg = unit.type.damage
        if (unit.team == Team.ALLY) {
            if (unit.type == UnitType.SICKELBEAR && skin == ArmySkin.RAJA_SICKBEAR) dmg *= 1.25f
            if (unit.type == UnitType.PEMANAH && skin == ArmySkin.PEMANAH) dmg *= 1.25f
            if (unit.type == UnitType.SPERTON && skin == ArmySkin.SPERTON) dmg *= 1.25f
            if (targetIsMedusa && (unit.type == UnitType.GIAT_BOSS ||
                    unit.type == UnitType.LUNAR_CLOPS_ALLY ||
                    unit.type == UnitType.ZOMBIE_NARSCLOPS_ALLY)
            ) {
                dmg *= 2.8f
            }
        }
        return dmg
    }

    private fun handleScriptedLevelEvents(state: BattleState, dt: Float): BattleState {
        var s = state
        val extraUnits = mutableListOf<BattleUnit>()
        val extraProjectiles = mutableListOf<Projectile>()
        var banner = s.banner

        // Enemy statue archer fire in Level 3
        if (s.enemyStatueShootsArrows && s.enemyStatueHp > 0f) {
            val nextArrowTimer = s.statueArrowTimer - dt
            if (nextArrowTimer <= 0f) {
                val nearestAlly = s.units.filter { it.team == Team.ALLY }.maxByOrNull { it.x }
                if (nearestAlly != null && ENEMY_STATUE_X - nearestAlly.x < 420f) {
                    extraProjectiles += Projectile(
                        id = allocId(),
                        kind = ProjectileKind.ARROW,
                        team = Team.ENEMY,
                        x = ENEMY_STATUE_X - 24f,
                        yOffset = 64f,
                        vx = -310f,
                        damage = 22f
                    )
                }
                s = s.copy(statueArrowTimer = 2.0f)
            } else {
                s = s.copy(statueArrowTimer = nextArrowTimer)
            }
        }

        // Level 4: Raja Sickbear spawns when enemy statue drops below 40%
        if (s.levelNumber == 4 && !s.level4BossSpawned && s.enemyStatueHp <= s.enemyStatueMaxHp * 0.40f) {
            extraUnits += spawnUnit(UnitType.RAJA_SICKBEAR, Team.ENEMY, ENEMY_STATUE_X - 65f)
            banner = BattleBanner("RAJA SICKBEAR KELUAR! SERANG DIA & PATUNGNYA!", isDanger = true, timer = 3.8f)
            s = s.copy(level4BossSpawned = true)
        }

        // Level 5: Sperton V2 appears + gives 200,000 Gold!
        if (s.levelNumber == 5 && !s.level5BossSpawned && s.elapsedTime >= 3.2f) {
            extraUnits += spawnUnit(UnitType.SPERTON_V2, Team.ENEMY, ENEMY_STATUE_X - 75f)
            banner = BattleBanner("SPERTON V2 MUNCUL!! (+200.000 GOLD!)", isDanger = true, timer = 4.2f)
            s = s.copy(
                level5BossSpawned = true,
                level5GoldBonusGiven = true,
                gold = s.gold + 200_000
            )
        }

        // Periodic enemy waves while enemy statue is standing
        if (s.enemyStatueHp > 0f) {
            val waveTimer = s.enemyWaveTimer - dt
            if (waveTimer <= 0f) {
                val enemyCount = s.units.count { it.team == Team.ENEMY }
                if (enemyCount < 7) {
                    when (s.levelNumber) {
                        2 -> if (enemyCount < 2) extraUnits += spawnUnit(UnitType.SICKELBEAR, Team.ENEMY, ENEMY_STATUE_X - 55f)
                        3 -> extraUnits += spawnUnit(UnitType.PEMANAH, Team.ENEMY, ENEMY_STATUE_X - 60f)
                        4 -> extraUnits += spawnUnit(UnitType.SICKELBEAR, Team.ENEMY, ENEMY_STATUE_X - 55f)
                        5 -> extraUnits += spawnUnit(
                            if (Random.nextBoolean()) UnitType.SPERTON else UnitType.ENEMY_ZOMBIE,
                            Team.ENEMY,
                            ENEMY_STATUE_X - 60f
                        )
                        6 -> extraUnits += spawnUnit(UnitType.SPERTON, Team.ENEMY, ENEMY_STATUE_X - 60f)
                        7 -> if (s.level7Phase == Level7Phase.STATUE_SIEGE) {
                            extraUnits += spawnUnit(
                                if (Random.nextBoolean()) UnitType.SPERTON else UnitType.PEMANAH,
                                Team.ENEMY,
                                ENEMY_STATUE_X - 60f
                            )
                        }
                        8 -> if (enemyCount < 4) {
                            extraUnits += spawnUnit(UnitType.SPERTON, Team.ENEMY, ENEMY_STATUE_X - 60f)
                        }
                    }
                }
                s = s.copy(enemyWaveTimer = if (s.levelNumber == 2) 8.5f else 5.0f)
            } else {
                s = s.copy(enemyWaveTimer = waveTimer)
            }
        }

        return s.copy(
            units = s.units + extraUnits,
            projectiles = s.projectiles + extraProjectiles,
            banner = banner
        )
    }

    private fun evaluateVictoryAndPhases(state: BattleState): BattleState {
        var s = state
        when (s.levelNumber) {
            4 -> {
                val bossAlive = s.units.any { it.type == UnitType.RAJA_SICKBEAR && it.isAlive }
                if (s.enemyStatueHp <= 0f && s.level4BossSpawned && !bossAlive) {
                    return s.copy(outcome = BattleOutcome.VICTORY)
                }
            }
            5 -> {
                val v2Alive = s.units.any { it.type == UnitType.SPERTON_V2 && it.isAlive }
                if (s.enemyStatueHp <= 0f && s.level5BossSpawned && !v2Alive) {
                    return s.copy(outcome = BattleOutcome.VICTORY)
                }
            }
            6 -> {
                val giatAlive = s.units.any { it.type == UnitType.GIAT_BELUKURA && it.isAlive }
                if (s.enemyStatueHp <= 0f && !giatAlive) {
                    return s.copy(outcome = BattleOutcome.VICTORY)
                }
            }
            7 -> {
                when (s.level7Phase) {
                    Level7Phase.STATUE_SIEGE -> {
                        if (s.enemyStatueHp <= 0f) {
                            val lunar = spawnUnit(UnitType.LUNAR_CLOPS_BOSS, Team.ENEMY, 760f)
                            return s.copy(
                                level7Phase = Level7Phase.LUNAR_CLOPS_ACTIVE,
                                units = s.units + lunar,
                                banner = BattleBanner(
                                    "PATUNG HANCUR — BELUM MENANG! LUNAR CLOPS RAKSASA MUNCUL!!",
                                    isDanger = true,
                                    timer = 4.2f
                                )
                            )
                        }
                    }
                    Level7Phase.LUNAR_CLOPS_ACTIVE -> {
                        val lunarAlive = s.units.any { it.type == UnitType.LUNAR_CLOPS_BOSS && it.isAlive }
                        if (!lunarAlive) {
                            val corpseX = 720f
                            val zombieNarsclops = spawnUnit(UnitType.ZOMBIE_NARSCLOPS_BOSS, Team.ENEMY, corpseX)
                            val giatBossAlly = spawnUnit(UnitType.GIAT_BOSS, Team.ALLY, ALLY_STATUE_X + 120f)
                            return s.copy(
                                level7Phase = Level7Phase.ZOMBIE_NARSCLOPS_ACTIVE,
                                units = s.units + zombieNarsclops + giatBossAlly,
                                fallenCorpse = FallenCorpse(x = corpseX, showLunarMoonBack = true, timer = 5.5f),
                                banner = BattleBanner(
                                    "LUNAR CLOPS JATUH! ZOMBIE NARSCLOPS BANGKIT — GIAT BOOS HERE!!",
                                    isDanger = false,
                                    timer = 4.5f
                                )
                            )
                        }
                    }
                    Level7Phase.ZOMBIE_NARSCLOPS_ACTIVE -> {
                        val narsAlive = s.units.any { it.type == UnitType.ZOMBIE_NARSCLOPS_BOSS && it.isAlive }
                        if (!narsAlive) {
                            return s.copy(
                                level7Phase = Level7Phase.CAOS_HERE_FINALE,
                                caosFinale = CaosFinaleState(active = true, corpseX = 680f, timer = 2.8f),
                                banner = BattleBanner("CAOS HERE!!!!!!!!!!", isDanger = false, timer = 3.0f)
                            )
                        }
                    }
                    else -> {}
                }
            }
            8 -> {
                val medusaCount = s.units.count { it.type == UnitType.MEDUSA_BOSS && it.isAlive }
                when (s.misi1Phase) {
                    Misi1Phase.WAVE_ONE_MEDUSA -> {
                        if (medusaCount == 0) {
                            val medusa1 = spawnUnit(UnitType.MEDUSA_BOSS, Team.ENEMY, 760f)
                            val medusa2 = spawnUnit(UnitType.MEDUSA_BOSS, Team.ENEMY, 840f)
                            val allyLunar = spawnUnit(UnitType.LUNAR_CLOPS_ALLY, Team.ALLY, ALLY_STATUE_X + 120f)
                            return s.copy(
                                misi1Phase = Misi1Phase.WAVE_TWO_DOUBLE_MEDUSA,
                                units = s.units + medusa1 + medusa2 + allyLunar,
                                banner = BattleBanner(
                                    "2 MEDUSA MUNCUL! KITA DIKASIH LUNAR CLOPS!",
                                    isDanger = true,
                                    timer = 4.5f
                                )
                            )
                        }
                    }
                    Misi1Phase.WAVE_TWO_DOUBLE_MEDUSA -> {
                        if (medusaCount == 0 && s.enemyStatueHp <= 0f) {
                            return s.copy(
                                misi1Phase = Misi1Phase.DONE,
                                outcome = BattleOutcome.VICTORY
                            )
                        }
                    }
                    Misi1Phase.DONE -> {}
                }
            }
            else -> {
                if (s.enemyStatueHp <= 0f) {
                    return s.copy(outcome = BattleOutcome.VICTORY)
                }
            }
        }
        return s
    }
}
