package cz.utb.steppy.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cz.utb.steppy.R
import cz.utb.steppy.data.Settings
import cz.utb.steppy.data.SettingsRepository
import cz.utb.steppy.reminders.Reminder
import cz.utb.steppy.tracking.StepTrackingService
import cz.utb.steppy.ui.StatusBarIcons
import cz.utb.steppy.ui.canShowNotifications
import cz.utb.steppy.ui.formatted
import cz.utb.steppy.ui.needsNotificationPermission
import cz.utb.steppy.ui.openNotificationSettings
import cz.utb.steppy.ui.theme.SteppyTheme

private const val GOAL_STEP = 500
private val GoalPresets = listOf(6_000, 8_000, 10_000, 12_000)

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var canShowNotifications by remember { mutableStateOf(context.canShowNotifications()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { canShowNotifications = context.canShowNotifications() }

    // The user may change it in system settings while the app is in the background
    LifecycleResumeEffect(Unit) {
        canShowNotifications = context.canShowNotifications()
        onPauseOrDispose { }
    }

    LaunchedEffect(settings?.isTrackingEnabled) {
        if (settings?.isTrackingEnabled == true) StepTrackingService.startIfEnabled(context)
    }

    StatusBarIcons(dark = false)
    settings?.let {
        SettingsScreen(
            settings = it,
            canShowNotifications = canShowNotifications,
            onChangeGoal = viewModel::changeDailyGoal,
            onSelectGoal = viewModel::setDailyGoal,
            onSetReminder = { reminder, isOn ->
                viewModel.setReminder(reminder, isOn)
                if (isOn && context.needsNotificationPermission()) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onSetTracking = viewModel::setTrackingEnabled,
            onOpenNotificationSettings = context::openNotificationSettings,
        )
    }
}

@Composable
fun SettingsScreen(
    settings: Settings,
    canShowNotifications: Boolean,
    onChangeGoal: (Int) -> Unit,
    onSelectGoal: (Int) -> Unit,
    onSetReminder: (Reminder, Boolean) -> Unit,
    onSetTracking: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GoalHeader(settings.dailyGoal, onChangeGoal, onSelectGoal)
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            RemindersCard(
                settings = settings,
                canShowNotifications = canShowNotifications,
                onSetReminder = onSetReminder,
                onOpenNotificationSettings = onOpenNotificationSettings,
            )
            SettingsCard(stringResource(R.string.tracking_channel)) {
                SwitchRow(
                    title = stringResource(R.string.settings_tracking),
                    text = stringResource(R.string.settings_tracking_text),
                    isOn = settings.isTrackingEnabled,
                    onChange = onSetTracking,
                )
            }
        }
    }
}

@Composable
private fun GoalHeader(goal: Int, onChange: (Int) -> Unit, onSelect: (Int) -> Unit) {
    val typography = MaterialTheme.typography
    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 26.dp),
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.settings_goal),
                style = typography.bodyLarge,
                modifier = Modifier.padding(top = 22.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GoalButton(
                    icon = R.drawable.ic_minus,
                    description = stringResource(R.string.settings_goal_lower, GOAL_STEP.formatted()),
                    isEnabled = goal > SettingsRepository.GOAL_RANGE.first,
                    onClick = { onChange(-GOAL_STEP) },
                )
                Text(
                    text = goal.formatted(),
                    style = typography.displayMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                GoalButton(
                    icon = R.drawable.ic_plus,
                    description = stringResource(R.string.settings_goal_raise, GOAL_STEP.formatted()),
                    isEnabled = goal < SettingsRepository.GOAL_RANGE.last,
                    onClick = { onChange(GOAL_STEP) },
                )
            }
            GoalPresetRow(goal, onSelect, modifier = Modifier.padding(top = 18.dp))
        }
    }
}

@Composable
private fun GoalButton(
    @DrawableRes icon: Int,
    description: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        enabled = isEnabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = colors.secondary,
            contentColor = colors.onSecondary,
            disabledContainerColor = colors.onSecondary,
            disabledContentColor = colors.onPrimary,
        ),
        modifier = Modifier.size(56.dp),
    ) {
        Icon(painterResource(icon), description)
    }
}

@Composable
private fun GoalPresetRow(goal: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GoalPresets.forEach { preset ->
            val isSelected = preset == goal
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.onPrimary else colors.onSecondary)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(preset) },
                    )
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = preset.formatted(),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) colors.primary else colors.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun RemindersCard(
    settings: Settings,
    canShowNotifications: Boolean,
    onSetReminder: (Reminder, Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SettingsCard(stringResource(R.string.settings_reminders)) {
        SwitchRow(
            title = stringResource(R.string.settings_noon),
            text = stringResource(R.string.settings_noon_text),
            isOn = Reminder.Noon in settings.reminders,
            isEnabled = settings.isTrackingEnabled,
            onChange = { onSetReminder(Reminder.Noon, it) },
        )
        HorizontalDivider(color = colors.background)
        SwitchRow(
            title = stringResource(R.string.settings_evening),
            text = stringResource(R.string.settings_evening_text),
            isOn = Reminder.Evening in settings.reminders,
            isEnabled = settings.isTrackingEnabled,
            onChange = { onSetReminder(Reminder.Evening, it) },
        )
        if (!settings.isTrackingEnabled) {
            Text(
                text = stringResource(R.string.settings_reminders_need_tracking),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else if (!canShowNotifications && settings.reminders.isNotEmpty()) {
            Text(
                text = stringResource(R.string.settings_notifications_blocked),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.padding(top = 4.dp),
            )
            TextButton(onClick = onOpenNotificationSettings) {
                Text(
                    text = stringResource(R.string.settings_allow_notifications),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

/** The whole row reacts to a tap, not only the small switch. */
@Composable
private fun SwitchRow(
    title: String,
    text: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    isEnabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = isOn,
                enabled = isEnabled,
                role = Role.Switch,
                onValueChange = onChange,
            )
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        Switch(
            checked = isOn,
            onCheckedChange = null,
            enabled = isEnabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.secondary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.background,
                uncheckedBorderColor = colors.onSurfaceVariant,
            ),
        )
    }
}

@Preview(widthDp = 390, heightDp = 764, backgroundColor = 0xFFFFF6E3, showBackground = true)
@Composable
private fun SettingsPreview() = SteppyTheme {
    SettingsScreen(
        settings = Settings(10_000, setOf(Reminder.Noon), isTrackingEnabled = true),
        canShowNotifications = true,
        onChangeGoal = {},
        onSelectGoal = {},
        onSetReminder = { _, _ -> },
        onSetTracking = {},
        onOpenNotificationSettings = {},
    )
}
