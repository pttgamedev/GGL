package com.ggl.girlguylove.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceInfoIconButton
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.theme.GglPalettes
import com.ggl.girlguylove.ui.theme.LocalGglPalette

@Composable
fun OnboardingScreen(
    initialName: String,
    initialRole: UserRole,
    onComplete: (String, UserRole, Set<UserRole>) -> Unit
) {
    var displayName by remember { mutableStateOf(if (initialName == "Player") "" else initialName) }
    var selectedRole by remember { mutableStateOf<UserRole?>(null) }
    val previewPalette = selectedRole?.let { GglPalettes.resolve(it, ThemeChoice.AUTO) } ?: GglPalettes.NeonSunset

    CompositionLocalProvider(LocalGglPalette provides previewPalette) {
        TropicalTwilightBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 140.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(6.dp))
                Image(
                    painter = painterResource(R.drawable.ggl_logo_neon_sunset),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(2.5.dp, previewPalette.inkOutline, RoundedCornerShape(22.dp))
                )

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    color = previewPalette.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = previewPalette.goldAccent
                    )
                    ViceInfoIconButton(
                        title = stringResource(R.string.onboarding_title),
                        message = stringResource(R.string.onboarding_vibe_clean)
                    )
                }

                VicePopCard {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(stringResource(R.string.onboarding_name_label)) },
                        placeholder = { Text(stringResource(R.string.onboarding_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Two Big Visual Core Role Cards (Female ♀ & Male ♂)
                CoreOnboardingRoleCard(
                    role = UserRole.GIRL,
                    title = stringResource(R.string.role_girl),
                    duties = stringResource(R.string.onboarding_girl_duties),
                    isSelected = selectedRole == UserRole.GIRL,
                    icon = Icons.Default.Female,
                    onClick = { selectedRole = UserRole.GIRL }
                )

                CoreOnboardingRoleCard(
                    role = UserRole.GUY,
                    title = stringResource(R.string.role_guy),
                    duties = stringResource(R.string.onboarding_guy_duties),
                    isSelected = selectedRole == UserRole.GUY,
                    icon = Icons.Default.Male,
                    onClick = { selectedRole = UserRole.GUY }
                )

                Spacer(Modifier.height(4.dp))
                VicePopButton(
                    text = if (selectedRole != null) {
                        stringResource(R.string.onboarding_start_btn)
                    } else {
                        stringResource(R.string.onboarding_choose_role_prompt)
                    },
                    leadingIcon = Icons.Default.PlayArrow,
                    onClick = { selectedRole?.let { onComplete(displayName, it, emptySet()) } },
                    enabled = selectedRole != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CoreOnboardingRoleCard(
    role: UserRole,
    title: String,
    duties: String,
    isSelected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val rolePalette = GglPalettes.resolve(role, ThemeChoice.AUTO)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) rolePalette.cardTop else rolePalette.cardBottom)
            .border(
                width = if (isSelected) 3.dp else 1.5.dp,
                color = if (isSelected) rolePalette.primary else rolePalette.inkOutline,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Big Female / Male emblem circle
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) rolePalette.bannerBrush else rolePalette.cardBrush)
                    .border(2.5.dp, rolePalette.inkOutline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isSelected) rolePalette.inkOutline else rolePalette.primary,
                    modifier = Modifier.size(44.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title.uppercase(),
                        color = rolePalette.primary,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(rolePalette.goldAccent)
                                .border(1.5.dp, Color(0xFF090412), CircleShape)
                                .padding(horizontal = 9.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "✓",
                                color = Color(0xFF090412),
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                Text(
                    text = duties,
                    color = rolePalette.textPrimary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
fun RoleSelectionList(
    selectedRole: UserRole,
    onSelectRole: (UserRole) -> Unit,
    roles: List<UserRole> = UserRole.entries
) {
    val metadata = mapOf(
        UserRole.GIRL to (R.string.role_girl to R.string.role_girl_desc),
        UserRole.GUY to (R.string.role_guy to R.string.role_guy_desc),
        UserRole.GAY to (R.string.role_gay to R.string.role_gay_desc),
        UserRole.SINGLE to (R.string.role_single to R.string.role_single_desc),
        UserRole.BROMANCE to (R.string.role_bromance to R.string.role_bromance_desc),
        UserRole.FAMILY to (R.string.role_family to R.string.role_family_desc)
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        roles.forEach { role ->
            val (titleRes, descRes) = metadata.getValue(role)
            val rolePalette = GglPalettes.resolve(role, ThemeChoice.AUTO)
            val isSelected = selectedRole == role
            val shape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (isSelected) rolePalette.cardTop else rolePalette.cardBottom)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.5.dp,
                        color = if (isSelected) rolePalette.primary else rolePalette.inkOutline,
                        shape = shape
                    )
                    .clickable { onSelectRole(role) }
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(titleRes),
                            color = rolePalette.primary,
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp
                        )
                        Text(
                            text = stringResource(descRes),
                            color = rolePalette.textMuted,
                            fontSize = 13.sp
                        )
                    }
                    if (isSelected) {
                        Text(
                            text = "✓",
                            color = rolePalette.goldAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }
    }
}
