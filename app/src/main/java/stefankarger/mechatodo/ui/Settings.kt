package stefankarger.mechatodo.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.net.toUri
import stefankarger.mechatodo.R
import stefankarger.mechatodo.data.MECHA_TODO_SCHEMA_VERSION
import stefankarger.mechatodo.data.TaskSnapshot
import stefankarger.mechatodo.domain.BaseRank
import stefankarger.mechatodo.domain.NamedMilestone
import stefankarger.mechatodo.domain.RewardRulesV1
import stefankarger.mechatodo.domain.identityForLevel
import stefankarger.mechatodo.domain.nextNamedMilestone
import java.text.NumberFormat

private const val SUPPORT_EMAIL = "support@stefan-karger.de"

/**
 * Settings over the task destination: full window on compact windows, a constrained opaque dialog
 * on larger ones. Back closes it; an open inline editor underneath stays as it is (IDEA section 9).
 */
@Composable
fun SettingsOverlay(snapshot: TaskSnapshot, viewModel: TodoViewModel, onClose: () -> Unit) {
    val compact = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } < 600.dp
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        MatchSystemBarIcons()
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = if (compact) RectangleShape else MaterialTheme.shapes.large,
            modifier = if (compact) {
                Modifier.fillMaxSize()
            } else {
                Modifier.widthIn(max = 560.dp).heightIn(max = 760.dp).padding(24.dp)
            },
        ) {
            SettingsContent(snapshot, viewModel, onClose, Modifier.safeDrawingPadding())
        }
    }
}

/** The dialog has its own window; its status and navigation bar icons follow the light or dark mode too. */
@Composable
private fun MatchSystemBarIcons() {
    val view = LocalView.current
    val light = !isSystemInDarkTheme()
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }
}

@Composable
private fun SettingsContent(snapshot: TaskSnapshot, viewModel: TodoViewModel, onClose: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    var confirmingErase by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconButton(shape = RectangleShape, onClick = onClose) {
                Icon(CrossIcon, contentDescription = stringResource(R.string.close_settings))
            }
        }
        HorizontalDivider()
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            ProgressionSection(snapshot)
            // The collapsible sections form one compact accordion, separated by thin rules.
            Column {
            HorizontalDivider()
            CollapsibleSection(R.string.device_local_data) {
                Text(stringResource(R.string.device_local_data_1))
                Text(stringResource(R.string.device_local_data_2))
                Text(stringResource(R.string.device_local_data_3))
            }
            HorizontalDivider()
            CollapsibleSection(R.string.privacy_policy) {
                val privacyUrl = stringResource(R.string.privacy_url)
                PolicyText(context)
                OutlinedButton(shape = RectangleShape, 
                    onClick = { context.openExternally(Intent(Intent.ACTION_VIEW, privacyUrl.toUri())) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.open_policy_online)) }
            }
            HorizontalDivider()
            CollapsibleSection(R.string.support) {
                Text(stringResource(R.string.support_text, SUPPORT_EMAIL))
                OutlinedButton(shape = RectangleShape, 
                    onClick = { context.openExternally(Intent(Intent.ACTION_SENDTO, "mailto:$SUPPORT_EMAIL".toUri())) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.email_support)) }
            }
            HorizontalDivider()
            CollapsibleSection(R.string.versions) {
                Stat(R.string.version_application, appVersion(context))
                Stat(R.string.version_schema, MECHA_TODO_SCHEMA_VERSION.toString())
                Stat(R.string.version_rules, RewardRulesV1.VERSION.toString())
            }
            HorizontalDivider()
            CollapsibleSection(R.string.erase_local_data) {
                Text(stringResource(R.string.erase_settings_text))
                Button(shape = RectangleShape, 
                    onClick = { confirmingErase = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.erase_local_data)) }
            }
            HorizontalDivider()
            }
        }
    }
    if (confirmingErase) {
        EraseDialog(
            erasing = viewModel.erasing,
            onConfirm = {
                confirmingErase = false
                viewModel.eraseLocalData()
                onClose()
            },
            onDismiss = { confirmingErase = false },
        )
    }
}

/** Identity, the next named milestone and the XP numbers, as in Web V1's Settings progression. */
@Composable
private fun ProgressionSection(snapshot: TaskSnapshot) {
    val progression = snapshot.progression
    val numbers = NumberFormat.getIntegerInstance()
    val levelDigits = NumberFormat.getIntegerInstance().apply {
        minimumIntegerDigits = 3
        isGroupingUsed = false
    }
    val identity = identityForLevel(progression.level)
    val rank = stringResource(rankName(identity.rank))
    Section(R.string.progression) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            RankBadge(progression.level, size = 96.dp)
            Text(
                if (identity.designation == null) rank else "$rank // ${identity.designation}",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (identity.rank == BaseRank.Marshal) {
            Stat(R.string.designation, identity.designation ?: stringResource(R.string.designation_none))
        }
        when (val next = nextNamedMilestone(progression.level)) {
            is NamedMilestone.Rank -> Stat(
                R.string.next_rank,
                stringResource(R.string.milestone_value, stringResource(rankName(next.rank)), levelDigits.format(next.level)),
            )
            is NamedMilestone.Designation -> Stat(
                R.string.next_designation,
                stringResource(R.string.milestone_value, next.designation, levelDigits.format(next.level)),
            )
            null -> Stat(R.string.named_progression, stringResource(R.string.named_progression_final))
        }
        Stat(R.string.level, numbers.format(progression.level))
        Stat(R.string.lifetime_xp, numbers.format(progression.lifetimeXp))
        Stat(
            R.string.current_level,
            stringResource(R.string.hud_xp, numbers.format(progression.xpForCurrentLevel), numbers.format(progression.xpForNextLevel)),
        )
        Stat(R.string.rules_version, RewardRulesV1.VERSION.toString())
    }
}

@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/**
 * A Settings section below Progression, closed by default so every section fits in view. The
 * header toggles it; its chevron points right when closed and down when open (Q40).
 */
@Composable
private fun CollapsibleSection(title: Int, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (open) 90f else 0f, label = "chevron")
    val state = stringResource(if (open) R.string.state_expanded else R.string.state_collapsed)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = if (open) 16.dp else 0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable { open = !open }
                .semantics(mergeDescendants = true) {
                    heading()
                    stateDescription = state
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(ChevronIcon, contentDescription = null, modifier = Modifier.size(20.dp).rotate(rotation))
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        }
        if (open) content()
    }
}

/** A right-pointing chevron, the classic disclosure marker. */
private val ChevronIcon: ImageVector = ImageVector.Builder(
    name = "chevron",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.5f, strokeLineCap = StrokeCap.Square) {
        moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f)
    }
}.build()

/**
 * A label and its value side by side. With large text on a narrow window the label goes above the
 * value, so neither breaks inside a word.
 */
@Composable
private fun Stat(label: Int, value: String) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < StatRowMinWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
            Column {
                Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(value, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Narrower than this (scaled with the font size), a Stat stacks its label above its value. */
private val StatRowMinWidth = 300.dp

/**
 * The bundled privacy policy in the app's language, word for word the same as the public page
 * (res/raw/privacy_policy.txt, generated by scripts/privacy-policy-to-text.mjs).
 */
@Composable
private fun PolicyText(context: Context) {
    val blocks = remember(context) {
        context.resources.openRawResource(R.raw.privacy_policy).bufferedReader().use { it.readText() }
            .replace("\r\n", "\n") // A Windows checkout may store the file with CRLF line endings.
            .split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (block in blocks) {
            when {
                block.startsWith("# ") -> Unit // The section heading already names the policy.
                block.startsWith("## ") -> Text(
                    block.removePrefix("## "),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
                else -> Text(block, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun appVersion(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""

/** Opens a link or the email app only when the user asks; no task content is ever attached. */
private fun Context.openExternally(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No browser or email app is installed; the address stays visible in the text.
    }
}
