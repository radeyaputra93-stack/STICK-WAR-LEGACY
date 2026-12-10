package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.ArmySkin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BattleCanvas(
    state: BattleState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.78f
        fun toPxX(worldX: Float): Float = (worldX / 1000f) * w

        // 1. Sky atmosphere based on level
        val skyTop = when (state.levelNumber) {
            7 -> Color(0xFF1A0F2E)
            8 -> Color(0xFF0B2418)
            5 -> Color(0xFF2B1010)
            else -> Color(0xFF1F1611)
        }
        val skyBottom = when (state.levelNumber) {
            7 -> Color(0xFF3E1C54)
            8 -> Color(0xFF1D4029)
            5 -> Color(0xFF642318)
            else -> Color(0xFF54341D)
        }
        drawRect(
            brush = Brush.verticalGradient(listOf(skyTop, skyBottom)),
            size = Size(w, groundY)
        )

        // Moon or Eclipse in sky
        if (state.levelNumber == 7 || state.levelNumber == 8) {
            drawCircle(
                color = Color(0xFFEDE7F6).copy(alpha = 0.22f),
                radius = h * 0.14f,
                center = Offset(w * 0.72f, h * 0.22f)
            )
            drawCircle(
                color = Color(0xFFD1C4E9),
                radius = h * 0.08f,
                center = Offset(w * 0.72f, h * 0.22f)
            )
        }

        // Distant mountain silhouette
        val mountainPath = Path().apply {
            moveTo(0f, groundY)
            lineTo(w * 0.18f, groundY - h * 0.22f)
            lineTo(w * 0.38f, groundY - h * 0.10f)
            lineTo(w * 0.58f, groundY - h * 0.26f)
            lineTo(w * 0.80f, groundY - h * 0.14f)
            lineTo(w, groundY - h * 0.20f)
            lineTo(w, groundY)
            close()
        }
        drawPath(mountainPath, color = Color(0xFF120C09).copy(alpha = 0.45f))

        // 2. Ground terrain
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF3B2A1A), Color(0xFF1C130C))
            ),
            topLeft = Offset(0f, groundY),
            size = Size(w, h - groundY)
        )
        drawLine(
            color = Color(0xFF705336),
            start = Offset(0f, groundY),
            end = Offset(w, groundY),
            strokeWidth = 3f
        )

        // Gold Ore Vein
        val mineX = toPxX(BattleEngine.GOLD_MINE_X)
        drawGoldVein(mineX, groundY)

        // 3. Statues
        drawStatue(
            x = toPxX(BattleEngine.ALLY_STATUE_X),
            groundY = groundY,
            hpRatio = (state.allyStatueHp / state.allyStatueMaxHp).coerceIn(0f, 1f),
            isAlly = true,
            isArcherStatue = false
        )
        if (state.enemyStatueHp > 0f) {
            drawStatue(
                x = toPxX(BattleEngine.ENEMY_STATUE_X),
                groundY = groundY,
                hpRatio = (state.enemyStatueHp / state.enemyStatueMaxHp).coerceIn(0f, 1f),
                isAlly = false,
                isArcherStatue = state.enemyStatueShootsArrows
            )
        } else {
            // Crumbled statue rubble
            drawRect(
                color = Color(0xFF5D4C3E),
                topLeft = Offset(toPxX(BattleEngine.ENEMY_STATUE_X) - 24f, groundY - 14f),
                size = Size(48f, 14f)
            )
        }

        // 4. Fallen Lunar Clops Corpse showing Crescent Moon on his back!
        state.fallenCorpse?.let { corpse ->
            val cx = toPxX(corpse.x)
            drawFallenLunarClopsWithMoon(cx, groundY)
        }

        // 5. Units
        for (unit in state.units) {
            val px = toPxX(unit.x)
            drawBattleUnit(unit, px, groundY, h, state.equippedSkin)
        }

        // 6. Level 7 Finale: Spearton leaps onto Zombie Clops's head shouting "CAOS HERE!!!!!!!!!!"
        if (state.caosFinale.active) {
            val cx = toPxX(state.caosFinale.corpseX)
            drawCaosFinaleScene(cx, groundY, state.caosFinale.timer)
        }

        // 7. Projectiles
        for (proj in state.projectiles) {
            val px = toPxX(proj.x)
            val py = groundY - proj.yOffset
            when (proj.kind) {
                ProjectileKind.ARROW -> {
                    drawLine(
                        color = Color(0xFFE6D5B8),
                        start = Offset(px - 10f, py),
                        end = Offset(px + 10f, py),
                        strokeWidth = 3f
                    )
                }
                ProjectileKind.FIRE_ARROW -> {
                    drawLine(
                        color = Color(0xFFFF7043),
                        start = Offset(px - 12f, py),
                        end = Offset(px + 12f, py),
                        strokeWidth = 4f
                    )
                    drawCircle(Color(0xFFFFCA28), radius = 5f, center = Offset(px + 10f, py))
                }
                ProjectileKind.DARK_BOLT -> {
                    drawCircle(Color(0xFFAB47BC), radius = 7f, center = Offset(px, py))
                }
                ProjectileKind.PETRIFY_WAVE -> {
                    drawCircle(
                        color = Color(0xFF66BB6A).copy(alpha = 0.7f),
                        radius = 18f,
                        center = Offset(px, py),
                        style = Stroke(width = 4f)
                    )
                }
            }
        }

        // 8. Laser beams (Lunar Clops & Giat Boss)
        for (laser in state.lasers) {
            val sx = toPxX(laser.startX)
            val ex = toPxX(laser.endX)
            val sy = groundY * laser.startYFactor
            val ey = groundY - 26f
            val beamColor = if (laser.isLunar) Color(0xFFCE93D8) else Color(0xFF26C6DA)
            drawLine(
                color = beamColor.copy(alpha = 0.35f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = 18f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawGoldVein(x: Float, groundY: Float) {
    val rockPath = Path().apply {
        moveTo(x - 24f, groundY)
        lineTo(x - 16f, groundY - 26f)
        lineTo(x + 4f, groundY - 32f)
        lineTo(x + 24f, groundY - 18f)
        lineTo(x + 28f, groundY)
        close()
    }
    drawPath(rockPath, Color(0xFF4E4036))
    drawCircle(Color(0xFFFFD54F), radius = 6f, center = Offset(x - 6f, groundY - 14f))
    drawCircle(Color(0xFFFFCA28), radius = 5f, center = Offset(x + 9f, groundY - 18f))
}

private fun DrawScope.drawStatue(
    x: Float,
    groundY: Float,
    hpRatio: Float,
    isAlly: Boolean,
    isArcherStatue: Boolean
) {
    val bodyColor = if (isAlly) Color(0xFFDAA520) else Color(0xFF8D3A3A)
    val pedestalColor = Color(0xFF5C4D42)
    drawRect(pedestalColor, topLeft = Offset(x - 24f, groundY - 18f), size = Size(48f, 18f))
    drawRect(bodyColor, topLeft = Offset(x - 15f, groundY - 82f), size = Size(30f, 64f))
    drawCircle(bodyColor, radius = 13f, center = Offset(x, groundY - 94f))

    if (isArcherStatue) {
        // Bow mounted on Enemy Archer Statue (Level 3)
        drawArc(
            color = Color(0xFFFFCC80),
            startAngle = 110f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(x - 30f, groundY - 78f),
            size = Size(22f, 38f),
            style = Stroke(width = 4f)
        )
    }

    // HP bar
    val barW = 54f
    drawRect(Color(0xFF1A1412), topLeft = Offset(x - barW / 2f, groundY - 118f), size = Size(barW, 7f))
    drawRect(
        color = if (isAlly) Color(0xFF66BB6A) else Color(0xFFEF5350),
        topLeft = Offset(x - barW / 2f, groundY - 118f),
        size = Size(barW * hpRatio, 7f)
    )
}

private fun DrawScope.drawFallenLunarClopsWithMoon(x: Float, groundY: Float) {
    // Fallen giant torso lying horizontally on battlefield with glowing Crescent Moon on its back
    drawRoundRect(
        color = Color(0xFF392B52),
        topLeft = Offset(x - 56f, groundY - 28f),
        size = Size(112f, 28f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Glowing Crescent Moon etched on his back
    drawCircle(Color(0xFFFFF59D), radius = 14f, center = Offset(x, groundY - 16f))
    drawCircle(Color(0xFF392B52), radius = 11f, center = Offset(x + 5f, groundY - 18f))
}

private fun DrawScope.drawCaosFinaleScene(corpseX: Float, groundY: Float, timer: Float) {
    // Fallen Zombie Clops giant head
    drawCircle(Color(0xFF4B6B50), radius = 26f, center = Offset(corpseX, groundY - 26f))
    drawCircle(Color(0xFFFF5252), radius = 5f, center = Offset(corpseX - 6f, groundY - 28f))

    // Spearton leaping onto the top of Zombie Clops's head!
    val jumpOffset = sin((timer * 4f).toDouble()).toFloat().coerceAtLeast(0f) * 14f
    val headTopY = groundY - 52f - jumpOffset
    drawStickFigure(
        x = corpseX,
        footY = headTopY,
        scale = 1.25f,
        facing = -1f,
        bodyColor = Color(0xFFF5B731),
        walkPhase = 0f,
        swing = 0.8f
    )
    // Spear raised high
    drawLine(
        color = Color(0xFFFFE082),
        start = Offset(corpseX, headTopY - 24f),
        end = Offset(corpseX - 18f, headTopY - 64f),
        strokeWidth = 4f
    )
}

private fun DrawScope.drawBattleUnit(
    unit: BattleUnit,
    px: Float,
    groundY: Float,
    canvasHeight: Float,
    equippedSkin: ArmySkin
) {
    // Special towering Lunar Clops boss: "keliatan kakinya aja karena besar tubuhnya"
    if (unit.type == UnitType.LUNAR_CLOPS_BOSS) {
        val legHeight = canvasHeight * 0.72f
        val stride = sin(unit.walkPhase.toDouble()).toFloat() * 14f
        val legColor = Color(0xFF311B92)
        // Left & Right giant armored legs extending beyond top of viewport
        drawLine(
            color = legColor,
            start = Offset(px - 22f + stride, groundY),
            end = Offset(px - 16f, groundY - legHeight),
            strokeWidth = 22f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF4527A0),
            start = Offset(px + 22f - stride, groundY),
            end = Offset(px + 16f, groundY - legHeight),
            strokeWidth = 22f,
            cap = StrokeCap.Round
        )
        // Giant glowing eye descending near top edge
        drawCircle(Color(0xFFB388FF), radius = 16f, center = Offset(px - 14f, groundY * 0.25f))
        drawCircle(Color.White, radius = 7f, center = Offset(px - 16f, groundY * 0.25f))
        drawUnitHpBar(px, groundY - legHeight * 0.85f, 96f, unit.hp / unit.maxHp, isAlly = false)
        return
    }

    val isPetrified = unit.petrifiedTimer > 0f
    val facing = if (unit.team == Team.ALLY) 1f else -1f
    val baseColor = when {
        isPetrified -> Color(0xFF9E9E9E)
        unit.team == Team.ENEMY -> when (unit.type) {
            UnitType.RAJA_SICKBEAR -> Color(0xFFFFB300)
            UnitType.SPERTON_V2 -> Color(0xFFFF5252)
            UnitType.ENEMY_ZOMBIE -> Color(0xFF66BB6A)
            UnitType.GIAT_BELUKURA -> Color(0xFF8D6E63)
            UnitType.ZOMBIE_NARSCLOPS_BOSS -> Color(0xFF7CB342)
            UnitType.MEDUSA_BOSS -> Color(0xFF4CAF50)
            else -> Color(0xFFE53935)
        }
        else -> when (unit.type) {
            UnitType.MINER -> Color(0xFFFFCA28)
            UnitType.ZOMBIE_KAI -> Color(0xFFAB47BC)
            UnitType.GIAT_BOSS -> Color(0xFF26C6DA)
            UnitType.LUNAR_CLOPS_ALLY -> Color(0xFFB388FF)
            UnitType.ZOMBIE_NARSCLOPS_ALLY -> Color(0xFF80CBC4)
            UnitType.ALLY_ZOMBIE -> Color(0xFF81C784)
            else -> when (equippedSkin) {
                ArmySkin.RAJA_SICKBEAR -> Color(0xFFFFD54F)
                ArmySkin.PEMANAH -> Color(0xFF4CAF50)
                ArmySkin.SPERTON -> Color(0xFFFFA726)
                ArmySkin.DEFAULT -> Color(0xFFECEFF1)
            }
        }
    }

    val floatOffset = if (unit.isLeglessFloating) {
        26f + sin(unit.walkPhase.toDouble()).toFloat() * 6f
    } else {
        0f
    }
    val swing = if (unit.attackAnimTimer > 0f) 1f else 0f

    if (unit.isLeglessFloating) {
        // Legless floating Zombie Narsclops!
        val torsoY = groundY - floatOffset
        drawLine(baseColor, Offset(px, torsoY), Offset(px, torsoY - 46f), strokeWidth = 11f, cap = StrokeCap.Round)
        drawCircle(baseColor, radius = 16f, center = Offset(px, torsoY - 58f))
        // Single glowing cyclops eye
        drawCircle(Color(0xFFFF1744), radius = 5f, center = Offset(px + facing * 6f, torsoY - 58f))
        // Spectral aura instead of legs
        drawCircle(Color(0xFF80CBC4).copy(alpha = 0.25f), radius = 22f, center = Offset(px, torsoY + 4f))
    } else {
        drawStickFigure(
            x = px,
            footY = groundY,
            scale = unit.type.scale,
            facing = facing,
            bodyColor = baseColor,
            walkPhase = if (isPetrified) 0f else unit.walkPhase,
            swing = swing
        )
    }

    // Weapons / distinctive silhouettes
    val s = unit.type.scale
    when (unit.type) {
        UnitType.SICKELBEAR, UnitType.RAJA_SICKBEAR -> {
            // Crescent Celurit sickle!
            val handX = px + facing * 14f * s
            val handY = groundY - 26f * s
            drawArc(
                color = if (unit.type == UnitType.RAJA_SICKBEAR) Color(0xFFFFE082) else Color(0xFFB0BEC5),
                startAngle = if (facing > 0) -60f else 120f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(handX - 8f * s, handY - 18f * s),
                size = Size(20f * s, 20f * s),
                style = Stroke(width = 4f * s)
            )
            if (unit.type == UnitType.RAJA_SICKBEAR || (unit.team == Team.ALLY && equippedSkin == ArmySkin.RAJA_SICKBEAR)) {
                // Crown
                drawRect(Color(0xFFFFD54F), topLeft = Offset(px - 8f * s, groundY - 50f * s), size = Size(16f * s, 6f * s))
            }
        }
        UnitType.PEMANAH -> {
            val bowX = px + facing * 12f * s
            drawArc(
                color = Color(0xFFBCAAA4),
                startAngle = if (facing > 0) -70f else 110f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(bowX - 7f, groundY - 38f * s),
                size = Size(14f, 22f),
                style = Stroke(width = 3f)
            )
        }
        UnitType.SPERTON, UnitType.SPERTON_V2 -> {
            // Shield + Spear
            drawCircle(
                color = if (unit.type == UnitType.SPERTON_V2) Color(0xFFFFD54F) else Color(0xFF8D6E63),
                radius = 9f * s,
                center = Offset(px + facing * 10f * s, groundY - 24f * s)
            )
            drawLine(
                color = Color(0xFFE0E0E0),
                start = Offset(px - facing * 4f * s, groundY - 24f * s),
                end = Offset(px + facing * 26f * s, groundY - 34f * s),
                strokeWidth = 3.2f * s
            )
        }
        UnitType.GIAT_BELUKURA -> {
            // Armored turtle shell dome on Giant's back
            drawArc(
                color = Color(0xFF5D4037),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(px - 22f, groundY - 68f),
                size = Size(44f, 40f)
            )
        }
        UnitType.MEDUSA_BOSS -> {
            // Serpents hair crown
            for (k in -2..2) {
                val ang = -PI / 2 + k * 0.45
                drawLine(
                    color = Color(0xFF81C784),
                    start = Offset(px, groundY - 52f * s),
                    end = Offset(px + (cos(ang) * 16f).toFloat(), groundY - 52f * s + (sin(ang) * 16f).toFloat()),
                    strokeWidth = 3f
                )
            }
        }
        UnitType.MINER -> {
            if (unit.carryingGold) {
                drawCircle(Color(0xFFFFD54F), radius = 6f, center = Offset(px, groundY - 40f))
            }
        }
        else -> {}
    }

    drawUnitHpBar(
        x = px,
        topY = groundY - (if (unit.isLeglessFloating) 86f else 56f * unit.type.scale),
        width = 30f * unit.type.scale.coerceAtLeast(1f),
        ratio = (unit.hp / unit.maxHp).coerceIn(0f, 1f),
        isAlly = (unit.team == Team.ALLY)
    )
}

private fun DrawScope.drawStickFigure(
    x: Float,
    footY: Float,
    scale: Float,
    facing: Float,
    bodyColor: Color,
    walkPhase: Float,
    swing: Float
) {
    val stride = sin(walkPhase.toDouble()).toFloat() * 7f * scale
    val hipY = footY - 18f * scale
    val shoulderY = footY - 34f * scale
    val headY = footY - 42f * scale
    val stroke = 3.5f * scale

    // Legs
    drawLine(bodyColor, Offset(x, hipY), Offset(x - 5f * scale + stride, footY), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(bodyColor, Offset(x, hipY), Offset(x + 5f * scale - stride, footY), strokeWidth = stroke, cap = StrokeCap.Round)
    // Torso
    drawLine(bodyColor, Offset(x, hipY), Offset(x, shoulderY), strokeWidth = stroke, cap = StrokeCap.Round)
    // Arms
    val armAngleOffset = swing * 10f * scale
    drawLine(
        bodyColor,
        Offset(x, shoulderY),
        Offset(x + facing * 13f * scale, shoulderY + 6f * scale - armAngleOffset),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
    // Head
    drawCircle(bodyColor, radius = 6.5f * scale, center = Offset(x, headY))
}

private fun DrawScope.drawUnitHpBar(x: Float, topY: Float, width: Float, ratio: Float, isAlly: Boolean) {
    drawRect(Color(0xAA000000), topLeft = Offset(x - width / 2f, topY), size = Size(width, 4.5f))
    drawRect(
        color = if (isAlly) Color(0xFF4CAF50) else Color(0xFFFF5252),
        topLeft = Offset(x - width / 2f, topY),
        size = Size(width * ratio, 4.5f)
    )
}
