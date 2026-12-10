package com.example

import com.example.data.PlayerProfile
import com.example.game.ArmyStance
import com.example.game.BattleEngine
import com.example.game.BattleOutcome
import com.example.game.Level7Phase
import com.example.game.Misi1Phase
import com.example.game.Team
import com.example.game.UnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleEngineTest {
    private val engine = BattleEngine()
    private val baseProfile = PlayerProfile(
        userId = "test_uid",
        unlockedSkins = listOf("default", "raja_sickbear", "pemanah", "sperton"),
        ownedGiatBoss = true,
        ownedZombieKai = true,
        claimedMisi1 = true
    )

    @Test
    fun level5Grants200kGoldWhenSpertonV2Appears() {
        var state = engine.createInitialState(5, baseProfile)
        repeat(80) {
            state = engine.tick(state, 0.05f)
        }
        assertTrue(state.level5BossSpawned)
        assertTrue(state.gold >= 200_000)
        assertTrue(state.units.any { it.type == UnitType.SPERTON_V2 })
    }

    @Test
    fun level7TransitionsThroughLunarClopsZombieNarsclopsAndCaosFinale() {
        var state = engine.createInitialState(7, baseProfile)
        // Destroy enemy statue -> triggers Lunar Clops!
        state = state.copy(enemyStatueHp = 0f, units = state.units.filter { it.team == Team.ALLY })
        state = engine.tick(state, 0.02f)
        assertEquals(Level7Phase.LUNAR_CLOPS_ACTIVE, state.level7Phase)
        assertEquals(BattleOutcome.ONGOING, state.outcome)
        assertTrue(state.units.any { it.type == UnitType.LUNAR_CLOPS_BOSS })

        // Defeat Lunar Clops -> triggers fallen moon corpse + Zombie Narsclops + Giat Boos Here!
        state = state.copy(units = state.units.filterNot { it.type == UnitType.LUNAR_CLOPS_BOSS })
        state = engine.tick(state, 0.02f)
        assertEquals(Level7Phase.ZOMBIE_NARSCLOPS_ACTIVE, state.level7Phase)
        assertTrue(state.fallenCorpse?.showLunarMoonBack == true)
        assertTrue(state.units.any { it.type == UnitType.ZOMBIE_NARSCLOPS_BOSS })
        assertTrue(state.units.any { it.type == UnitType.GIAT_BOSS && it.team == Team.ALLY })

        // Defeat Zombie Narsclops -> triggers CAOS HERE finale then Victory!
        state = state.copy(units = state.units.filterNot { it.type == UnitType.ZOMBIE_NARSCLOPS_BOSS })
        state = engine.tick(state, 0.02f)
        assertEquals(Level7Phase.CAOS_HERE_FINALE, state.level7Phase)
        assertTrue(state.caosFinale.active)

        repeat(70) {
            state = engine.tick(state, 0.05f)
        }
        assertEquals(BattleOutcome.VICTORY, state.outcome)
    }

    @Test
    fun misi1Wave2SpawnsTwoMedusaAndAllyLunarClopsRevivingAsZombieNarsclops() {
        var state = engine.createInitialState(8, baseProfile)
        assertEquals(Misi1Phase.WAVE_ONE_MEDUSA, state.misi1Phase)

        // Defeat first Medusa -> spawns 2 Medusa + 1 Ally Lunar Clops
        state = state.copy(units = state.units.filterNot { it.type == UnitType.MEDUSA_BOSS })
        state = engine.tick(state, 0.02f)
        assertEquals(Misi1Phase.WAVE_TWO_DOUBLE_MEDUSA, state.misi1Phase)
        assertEquals(2, state.units.count { it.type == UnitType.MEDUSA_BOSS })
        assertEquals(1, state.units.count { it.type == UnitType.LUNAR_CLOPS_ALLY })

        // Ally Lunar Clops falls -> transforms into Ally Zombie Narsclops!
        state = state.copy(
            units = state.units.map {
                if (it.type == UnitType.LUNAR_CLOPS_ALLY) it.copy(hp = 0f) else it
            }
        )
        state = engine.tick(state, 0.02f)
        assertTrue(state.units.any { it.type == UnitType.ZOMBIE_NARSCLOPS_ALLY && it.team == Team.ALLY })
    }

    @Test
    fun level3SummonSickelbearCosts100AndStanceSwitches() {
        var state = engine.createInitialState(3, baseProfile).copy(gold = 100)
        state = engine.summonAlly(state, UnitType.SICKELBEAR)
        assertEquals(0, state.gold)
        assertTrue(state.units.any { it.type == UnitType.SICKELBEAR && it.team == Team.ALLY })
        state = engine.setStance(state, ArmyStance.BERTAHAN)
        assertEquals(ArmyStance.BERTAHAN, state.stance)
    }
}
