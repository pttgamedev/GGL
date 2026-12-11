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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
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
    var selectedRole by remember { mutableStateOf(initialRole) }
    var showExtraModes by remember { mutableStateOf(initialRole.isExtraMode) }
    val previewPalette = GglPalettes.resolve(selectedRole, ThemeChoice.AUTO)
    val visibleRoles = if (showExtraModes) UserRole.entries else UserRole.CORE_MODES

    CompositionLocalProvider(LocalGglPalette provides previewPalette) {
        TropicalTwilightBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                Image(
                    painter = painterResource(R.drawable.ggl_logo_neon_sunset),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(2.5.dp, previewPalette.inkOutline, RoundedCornerShape(22.dp))
                )

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    color = previewPalette.textPrimary
                )
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = previewPalette.goldAccent
                )
                Text(
                    text = stringResource(R.string.onboarding_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = previewPalette.textMuted
                )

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

                RoleSelectionList(
                    selectedRole = selectedRole,
                    onSelectRole = { selectedRole = it },
                    roles = visibleRoles
                )

                TextButton(
                    onClick = {
                        showExtraModes = !showExtraModes
                        if (!showExtraModes && selectedRole.isExtraMode) {
                            selectedRole = UserRole.GUY
                        }
                    }
                ) {
                    Text(
                        text = stringResource(
                            if (showExtraModes) R.string.onboarding_hide_more_modes else R.string.onboarding_more_modes
                        ),
                        color = previewPalette.secondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(2.dp))
                VicePopButton(
                    text = stringResource(R.string.onboarding_start_btn),
                    onClick = {
                        val extras = if (selectedRole.isExtraMode) setOf(selectedRole) else emptySet()
                        onComplete(displayName, selectedRole, extras)
                    },
                    modifier = Modifier.fillMaxWidth()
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
        UserRole.BROMANCE to (R.string.role_bromance to R.string.role_bromance_desc)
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
                            fontSize = 12.sp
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
