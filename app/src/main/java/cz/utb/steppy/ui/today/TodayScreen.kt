package cz.utb.steppy.ui.today

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cz.utb.steppy.R
import cz.utb.steppy.data.Quote
import cz.utb.steppy.tracking.StepTrackingService
import cz.utb.steppy.tracking.canCountSteps
import cz.utb.steppy.ui.StatusBarIcons
import cz.utb.steppy.ui.formatted
import cz.utb.steppy.ui.needsNotificationPermission
import cz.utb.steppy.ui.openAppSettings
import cz.utb.steppy.ui.shortDayName
import cz.utb.steppy.ui.theme.PaleGreen
import cz.utb.steppy.ui.theme.SteppyTheme
import java.time.LocalDate

/** Whether the app is able to count steps on this phone. */
enum class StepAccess { Granted, PermissionNeeded, SensorMissing, TurnedOff }

/** Connects the screen to its ViewModel, the runtime permission and the step sensor. */
@Composable
fun TodayRoute(viewModel: TodayViewModel = viewModel(factory = TodayViewModel.Factory)) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var hasPermission by remember { mutableStateOf(context.canCountSteps()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        // After repeated denial Android no longer shows the dialog, only app settings can help
        if (!granted && activity != null && !activity.canAskForStepsAgain()) {
            context.openAppSettings()
        }
    }

    // The user may change the permission in system settings while the app is in the background
    LifecycleResumeEffect(Unit) {
        hasPermission = context.canCountSteps()
        onPauseOrDispose { }
    }

    // Without this permission the counting works too, only its notification is hidden
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    var askedForNotifications by rememberSaveable { mutableStateOf(false) }

    val isTrackingEnabled = state?.isTrackingEnabled == true
    LaunchedEffect(lifecycleOwner, hasPermission, isTrackingEnabled) {
        if (!hasPermission || !isTrackingEnabled || !viewModel.isSensorAvailable) {
            return@LaunchedEffect
        }
        if (!askedForNotifications && context.needsNotificationPermission()) {
            askedForNotifications = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // The user may have stopped the service, so it is started on every return to the app
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            StepTrackingService.startIfEnabled(context)
        }
    }

    state?.let {
        TodayScreen(
            state = it,
            access = when {
                !viewModel.isSensorAvailable -> StepAccess.SensorMissing
                !it.isTrackingEnabled -> StepAccess.TurnedOff
                hasPermission -> StepAccess.Granted
                else -> StepAccess.PermissionNeeded
            },
            onAllowAccess = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
            },
            onResumeTracking = viewModel::resumeTracking,
            onRetryQuote = viewModel::loadQuote,
        )
    }
}

@Composable
fun TodayScreen(
    state: TodayUiState,
    access: StepAccess,
    onAllowAccess: () -> Unit,
    onResumeTracking: () -> Unit,
    onRetryQuote: () -> Unit,
) {
    StatusBarIcons(dark = state.isGoalMet)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TodayHeader(state)
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when (access) {
                StepAccess.Granted -> Unit
                StepAccess.PermissionNeeded -> ActionCard(
                    title = stringResource(R.string.permission_title),
                    text = stringResource(R.string.permission_text),
                    button = stringResource(R.string.permission_allow),
                    onClick = onAllowAccess,
                )
                StepAccess.TurnedOff -> ActionCard(
                    title = stringResource(R.string.turned_off_title),
                    text = stringResource(R.string.turned_off_text),
                    button = stringResource(R.string.turned_off_resume),
                    onClick = onResumeTracking,
                )
                StepAccess.SensorMissing -> InfoCard(
                    title = stringResource(R.string.sensor_missing_title),
                    text = stringResource(R.string.sensor_missing_text),
                )
            }
            QuoteSection(state.quote, onRetryQuote)
            WeekCard(state.week)
        }
    }
}

@Composable
private fun TodayHeader(state: TodayUiState) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val background = if (state.isGoalMet) colors.secondary else colors.primary
    val content = if (state.isGoalMet) colors.onSecondary else colors.onPrimary

    Surface(
        color = background,
        contentColor = content,
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 26.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.nav_today),
                    style = typography.headlineSmall,
                    modifier = Modifier
                        .alignByBaseline()
                        .semantics { heading() },
                )
                Text(
                    text = state.date.formatted(),
                    style = typography.bodyMedium,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            BasicText(
                text = state.steps.formatted(),
                style = typography.displayLarge.copy(color = content),
                maxLines = 1,
                // Shrinks the number instead of cutting it off on narrow screens
                autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = 88.sp),
                modifier = Modifier.padding(top = 18.dp),
            )
            Text(
                text = stringResource(R.string.steps_of_goal, state.goal.formatted()),
                style = typography.bodyLarge,
                modifier = Modifier.padding(top = 4.dp),
            )
            StepTrail(
                progress = state.steps.toFloat() / state.goal,
                filledColor = if (state.isGoalMet) colors.primary else colors.secondary,
                emptyColor = PaleGreen,
                description = stringResource(R.string.goal_progress_description, state.percent),
                modifier = Modifier.padding(top = 18.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = progressText(state),
                    style = typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.percent, state.percent),
                    style = typography.titleMedium,
                    color = if (state.isGoalMet) content else colors.secondary,
                )
            }
        }
    }
}

@Composable
private fun progressText(state: TodayUiState): String {
    val difference = state.steps - state.goal
    return when {
        difference == 0 -> stringResource(R.string.goal_met)
        difference > 0 -> pluralStringResource(
            R.plurals.goal_exceeded,
            difference,
            difference.formatted(),
        )
        else -> pluralStringResource(
            R.plurals.steps_remaining,
            -difference,
            (-difference).formatted(),
        )
    }
}

@Composable
private fun ActionCard(title: String, text: String, button: String, onClick: () -> Unit) {
    InfoCard(title, text) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .heightIn(min = 52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
        ) {
            Text(
                text = button,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, text: String, action: @Composable () -> Unit = {}) {
    Surface(shape = RoundedCornerShape(24.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            action()
        }
    }
}

@Composable
private fun QuoteSection(state: QuoteState, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val uriHandler = LocalUriHandler.current

    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
        when (state) {
            QuoteState.Loading -> Text(
                text = stringResource(R.string.quote_loading),
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )

            QuoteState.Error -> {
                Text(
                    text = stringResource(R.string.quote_error_title),
                    style = typography.titleMedium,
                    color = colors.onBackground,
                )
                Text(
                    text = stringResource(R.string.quote_error_text),
                    style = typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.retry), style = typography.titleMedium)
                }
            }

            is QuoteState.Success -> {
                Text(
                    text = stringResource(R.string.quote_text, state.quote.text),
                    style = typography.titleLarge,
                    color = colors.onBackground,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.quote.author,
                        style = typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    // Free use of the API requires a link to its website
                    TextButton(onClick = { uriHandler.openUri("https://zenquotes.io/") }) {
                        Text(stringResource(R.string.quote_source), style = typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekCard(week: List<WeekDay>) {
    val metCount = week.count { it.status == DayStatus.Met }
    Surface(shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.last_seven_days),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.goal_met_count, metCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day -> DayMark(day, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayMark(day: WeekDay, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(
        when (day.status) {
            DayStatus.Met -> R.string.day_met
            DayStatus.Missed -> R.string.day_missed
            DayStatus.InProgress -> R.string.day_in_progress
        },
    )
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val circle = when (day.status) {
            DayStatus.Met -> Modifier.background(colors.primary, CircleShape)
            DayStatus.Missed -> Modifier.border(3.dp, colors.outline, CircleShape)
            DayStatus.InProgress -> Modifier.border(3.dp, colors.secondary, CircleShape)
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .then(circle)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            if (day.status == DayStatus.Met) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = day.date.shortDayName(),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

private fun Activity.canAskForStepsAgain(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        ActivityCompat.shouldShowRequestPermissionRationale(
            this,
            Manifest.permission.ACTIVITY_RECOGNITION,
        )

private fun previewState(steps: Int, quote: QuoteState): TodayUiState {
    val date = LocalDate.of(2026, 12, 30)
    return TodayUiState(
        date = date,
        steps = steps,
        goal = 10_000,
        week = List(7) { index ->
            val status = when {
                index == 6 && steps < 10_000 -> DayStatus.InProgress
                index == 1 || index == 4 -> DayStatus.Missed
                else -> DayStatus.Met
            }
            WeekDay(date.minusDays(6L - index), status)
        },
        quote = quote,
        isTrackingEnabled = true,
    )
}

private val PreviewQuote = QuoteState.Success(
    Quote("The journey of a thousand miles begins with one step.", "Lao Tzu"),
)

@Preview(name = "During the day", widthDp = 390, heightDp = 764, backgroundColor = 0xFFFFF6E3, showBackground = true)
@Composable
private fun TodayPreview() = SteppyTheme {
    TodayScreen(previewState(6_482, PreviewQuote), StepAccess.Granted, {}, {}, {})
}

@Preview(name = "Goal met", widthDp = 390, heightDp = 764, backgroundColor = 0xFFFFF6E3, showBackground = true)
@Composable
private fun GoalMetPreview() = SteppyTheme {
    TodayScreen(previewState(10_246, PreviewQuote), StepAccess.Granted, {}, {}, {})
}

@Preview(name = "First launch offline", widthDp = 390, heightDp = 764, backgroundColor = 0xFFFFF6E3, showBackground = true)
@Composable
private fun FirstLaunchPreview() = SteppyTheme {
    TodayScreen(previewState(0, QuoteState.Error), StepAccess.PermissionNeeded, {}, {}, {})
}
