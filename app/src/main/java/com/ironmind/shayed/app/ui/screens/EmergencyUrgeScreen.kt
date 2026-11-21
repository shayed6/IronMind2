package com.ironmind.shayed.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.components.GoldButton
import com.ironmind.shayed.app.ui.components.IronCard
import com.ironmind.shayed.app.ui.components.OutlinedGoldButton
import com.ironmind.shayed.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun EmergencyUrgeScreen(
    trustedContactName: String,
    trustedContactPhone: String,
    onCompleteFlow: () -> Unit,
    onCancelFlow: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) } // 1: Breath, 2: Timer, 3: Grounding, 4: Distraction, 5: Trusted, 6: Finish

    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.emergency_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = PrimaryGold,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                )

                IconButton(onClick = onCancelFlow) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Exit",
                        tint = TextSecondary
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            when (step) {
                1 -> BreathExerciseStep(onNext = { step = 2 })
                2 -> DelayTimerStep(onNext = { step = 3 }, onSkip = { step = 3 })
                3 -> GroundingStep(onNext = { step = 4 })
                4 -> DistractionStep(onNext = { step = 5 })
                5 -> TrustedContactStep(
                    name = trustedContactName,
                    phone = trustedContactPhone,
                    onNext = { step = 6 }
                )
                6 -> FinishVictoryStep(onFinish = onCompleteFlow)
            }
        }
    }
}

/**
 * Step 1: 4-7-8 Animated Breathing Exercise
 */
@Composable
fun BreathExerciseStep(onNext: () -> Unit) {
    var phase by remember { mutableStateOf("inhale") } // inhale, hold, exhale
    var secondsLeft by remember { mutableIntStateOf(4) }
    var cyclesCompleted by remember { mutableIntStateOf(0) }

    LaunchedEffect(key1 = phase, key2 = secondsLeft) {
        if (secondsLeft > 1) {
            delay(1000)
            secondsLeft -= 1
        } else {
            when (phase) {
                "inhale" -> {
                    phase = "hold"
                    secondsLeft = 7
                }
                "hold" -> {
                    phase = "exhale"
                    secondsLeft = 8
                }
                "exhale" -> {
                    phase = "inhale"
                    secondsLeft = 4
                    cyclesCompleted += 1
                }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "breath_scale")
    val animatedScale by animateFloatAsState(
        targetValue = when (phase) {
            "inhale" -> 1.35f
            "hold" -> 1.35f
            else -> 0.85f
        },
        animationSpec = tween(
            durationMillis = when (phase) {
                "inhale" -> 4000
                "hold" -> 500
                else -> 8000
            },
            easing = LinearEasing
        ),
        label = "breath_circle_anim"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.emergency_step_breathing),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = PrimaryGold
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.emergency_breath_instruction),
            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(36.dp))

        // Animated Breathing Ring
        Box(
            modifier = Modifier
                .size(200.dp)
                .scale(animatedScale)
                .clip(CircleShape)
                .background(SurfaceDark)
                .border(2.dp, PrimaryGold.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when (phase) {
                        "inhale" -> stringResource(R.string.emergency_breath_inhale)
                        "hold" -> stringResource(R.string.emergency_breath_hold)
                        else -> stringResource(R.string.emergency_breath_exhale)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${secondsLeft}s",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = PrimaryGold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        GoldButton(
            text = "Continue to 10-Min Timer",
            onClick = onNext
        )
    }
}

/**
 * Step 2: 10-Minute Urge-Surfing Delay Timer
 */
@Composable
fun DelayTimerStep(onNext: () -> Unit, onSkip: () -> Unit) {
    var totalSeconds by remember { mutableIntStateOf(600) } // 10 minutes
    var isRunning by remember { mutableStateOf(true) }

    LaunchedEffect(isRunning, totalSeconds) {
        if (isRunning && totalSeconds > 0) {
            delay(1000)
            totalSeconds -= 1
        }
    }

    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val timeFormatted = String.format("%02d:%02d", minutes, seconds)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.emergency_step_timer),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = PrimaryGold
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.emergency_timer_desc),
            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Timer Digits
        IronCard(hasGoldGlow = true) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = timeFormatted,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary,
                        letterSpacing = 2.sp
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Wave dissipation in progress",
                    style = MaterialTheme.typography.labelSmall.copy(color = GoldSoft)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedGoldButton(
                text = if (isRunning) "Pause" else "Resume",
                onClick = { isRunning = !isRunning },
                modifier = Modifier.weight(1f)
            )

            GoldButton(
                text = stringResource(R.string.emergency_timer_skip),
                onClick = onNext,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Step 3: 5-4-3-2-1 Sensory Grounding
 */
@Composable
fun GroundingStep(onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.emergency_step_grounding),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = PrimaryGold
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.emergency_grounding_headline),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GroundingTile(number = "5", text = stringResource(R.string.emergency_grounding_5))
            GroundingTile(number = "4", text = stringResource(R.string.emergency_grounding_4))
            GroundingTile(number = "3", text = stringResource(R.string.emergency_grounding_3))
            GroundingTile(number = "2", text = stringResource(R.string.emergency_grounding_2))
            GroundingTile(number = "1", text = stringResource(R.string.emergency_grounding_1))
        }

        Spacer(modifier = Modifier.height(24.dp))

        GoldButton(
            text = "Proceed to Physical Reset",
            onClick = onNext
        )
    }
}

@Composable
fun GroundingTile(number: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceDark)
            .border(1.dp, SurfaceVariantDark, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(PrimaryGold.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = PrimaryGold
                )
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
        )
    }
}

/**
 * Step 4: Physical Distraction Ideas
 */
@Composable
fun DistractionStep(onNext: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.emergency_step_distraction),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = PrimaryGold
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.emergency_distraction_headline),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        IronCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.emergency_distraction_1), style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                Text(stringResource(R.string.emergency_distraction_2), style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                Text(stringResource(R.string.emergency_distraction_3), style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                Text(stringResource(R.string.emergency_distraction_4), style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        GoldButton(
            text = "Continue to Support Option",
            onClick = onNext
        )
    }
}

/**
 * Step 5: Trusted Contact Connection
 */
@Composable
fun TrustedContactStep(
    name: String,
    phone: String,
    onNext: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.emergency_step_trusted),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = PrimaryGold
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.emergency_trusted_headline),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.emergency_trusted_desc),
            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
        )

        Spacer(modifier = Modifier.height(20.dp))

        IronCard(hasGoldGlow = phone.isNotBlank()) {
            if (phone.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = name.ifBlank { "Trusted Friend" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        )
                        Text(
                            text = phone,
                            style = MaterialTheme.typography.bodySmall.copy(color = GoldSoft)
                        )
                    }

                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Call, null, tint = BackgroundDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.emergency_trusted_call_btn), color = BackgroundDark, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = "No trusted contact stored yet. You can add one in Tracker settings anytime.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        GoldButton(
            text = "Complete Victory & Log",
            onClick = onNext
        )
    }
}

/**
 * Step 6: Finish Victory Step
 */
@Composable
fun FinishVictoryStep(onFinish: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SurfaceDark)
                .border(2.dp, PrimaryGold, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = PrimaryGold,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.emergency_finish_headline),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Black,
                color = TextPrimary
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.emergency_finish_desc),
            style = MaterialTheme.typography.bodyLarge.copy(
                color = TextSecondary,
                lineHeight = 24.sp
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(36.dp))

        GoldButton(
            text = stringResource(R.string.emergency_finish_btn),
            onClick = onFinish
        )
    }
}
