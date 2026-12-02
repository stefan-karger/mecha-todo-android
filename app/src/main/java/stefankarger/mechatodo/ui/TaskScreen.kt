package stefankarger.mechatodo.ui

import android.os.SystemClock
import androidx.annotation.StringRes
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import stefankarger.mechatodo.R
import stefankarger.mechatodo.data.CompletionResult
import stefankarger.mechatodo.data.TaskSnapshot
import stefankarger.mechatodo.data.Todo
import stefankarger.mechatodo.data.TodoStatus
import kotlinx.coroutines.delay
import stefankarger.mechatodo.domain.DailyIndicators
import stefankarger.mechatodo.domain.LinkState
import stefankarger.mechatodo.domain.Progression
import stefankarger.mechatodo.domain.activeCapacity
import stefankarger.mechatodo.domain.identityForLevel
import stefankarger.mechatodo.ui.theme.palette
import java.text.NumberFormat
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun MechaTodoApp(viewModel: TodoViewModel = viewModel(factory = TodoViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The Scaffold owns system bars and display cutouts; each screen adds the keyboard inset once.
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { innerPadding ->
        val modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
        when (val current = state) {
            ScreenState.Opening -> OpeningScreen(modifier.imePadding())
            is ScreenState.Ready -> TaskScreen(current.snapshot, viewModel, modifier)
            is ScreenState.LocalDataProblem -> LocalDataProblemScreen(current.reason, viewModel, modifier.imePadding())
            ScreenState.UnsupportedClock ->
                ProblemScreen(R.string.unsupported_clock, viewModel::retry, modifier.imePadding())
        }
    }
}

@Composable
private fun OpeningScreen(modifier: Modifier) {
    val description = stringResource(R.string.opening_local_data)
    Box(modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = description })
    }
}

@Composable
private fun TaskScreen(snapshot: TaskSnapshot, viewModel: TodoViewModel, modifier: Modifier) {
    // Keyed by the erase count: a committed erasure brings back the default disclosures.
    var activeOpen by rememberSaveable(viewModel.eraseCount) { mutableStateOf(true) }
    var standbyOpen by rememberSaveable(viewModel.eraseCount) { mutableStateOf(false) }
    var completedOpen by rememberSaveable(viewModel.eraseCount) { mutableStateOf(false) }
    LaunchedEffect(standbyOpen, completedOpen) { viewModel.setHistoryOpen(standbyOpen, completedOpen) }
    val listState = rememberLazyListState()
    // When a focused row leaves its section (completed, reopened or deleted), focus moves to that
    // section's header instead of being lost (IDEA section 10).
    val headerFocus = remember { TodoStatus.entries.associateWith { FocusRequester() } }
    var refocus by remember { mutableStateOf<FocusRequester?>(null) }
    LaunchedEffect(refocus) {
        val target = refocus ?: return@LaunchedEffect
        withFrameNanos { }
        runCatching { target.requestFocus() }
        refocus = null
    }
    val row: @Composable (Todo) -> Unit = { todo ->
        val editing = viewModel.editing?.takeIf { it.id == todo.id }
        val focus = remember { RowFocus() }
        val status by rememberUpdatedState(todo.status)
        val editingId by rememberUpdatedState(viewModel.editing?.id)
        DisposableEffect(todo.id) {
            onDispose { if (focus.heldUntilRemoval() && editingId != todo.id) refocus = headerFocus.getValue(status) }
        }
        Box(
            Modifier.onFocusChanged {
                // A completing or deleting row disables its controls, which drops focus before the row leaves.
                focus.update(it.hasFocus, leaving = todo.id in viewModel.pendingChecks || todo.id in viewModel.deleting)
            },
        ) {
            if (editing != null) {
                TaskEditor(todo, editing, viewModel.pendingChecks[todo.id], viewModel)
            } else {
                TaskRow(
                    todo = todo,
                    pendingCheck = viewModel.pendingChecks[todo.id],
                    deleting = todo.id in viewModel.deleting,
                    onSetCompleted = viewModel::setCompleted,
                    onEdit = viewModel::startEdit,
                    onDelete = viewModel::deleteTask,
                )
            }
        }
    }
    BackHandler(enabled = viewModel.editing != null) { viewModel.back() }
    LifecycleStartEffect(Unit) {
        viewModel.checkUndoExpiry()
        onStopOrDispose { viewModel.flushDrafts() }
    }
    viewModel.interruption?.let { UnsavedEditDialog(viewModel::resolveInterruption) }

    DayRefreshEffects(viewModel::refreshDay)
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    if (settingsOpen) SettingsOverlay(snapshot, viewModel) { settingsOpen = false }
    val sections: LazyListScope.() -> Unit = {
        section(
            key = "active",
            title = R.string.section_active,
            countLabel = "${snapshot.active.size} / ${snapshot.activeCapacity}",
            todos = snapshot.active,
            empty = R.string.empty_active,
            open = activeOpen,
            onToggle = { activeOpen = !activeOpen },
            focus = headerFocus.getValue(TodoStatus.Active),
            row = row,
        )
        section(
            key = "standby",
            title = R.string.section_standby,
            countLabel = snapshot.standbyCount.toString(),
            todos = snapshot.standby,
            empty = R.string.empty_standby,
            open = standbyOpen,
            onToggle = { standbyOpen = !standbyOpen },
            focus = headerFocus.getValue(TodoStatus.Standby),
            row = row,
            more = if (snapshot.hasMoreStandby) R.string.show_more_standby else null,
            onMore = viewModel::showMoreStandby,
        )
        section(
            key = "completed",
            title = R.string.section_completed,
            countLabel = snapshot.completedCount.toString(),
            todos = snapshot.completed,
            empty = R.string.empty_completed,
            open = completedOpen,
            onToggle = { completedOpen = !completedOpen },
            focus = headerFocus.getValue(TodoStatus.Completed),
            row = row,
            more = if (snapshot.hasMoreCompleted) R.string.show_more_completed else null,
            onMore = viewModel::showMoreCompleted,
        )
    }
    val top: @Composable () -> Unit = {
        Hud(snapshot.progression, onOpenSettings = { settingsOpen = true })
        snapshot.daily?.let { DailyIndicatorRow(it) }
        HorizontalDivider()
    }
    // One left-aligned column, centered on wide windows (IDEA section 9). Its height is measured
    // without the keyboard, so opening the keyboard never switches the layout under the user.
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        val singleScroll = maxHeight < SingleScrollBelow * LocalDensity.current.fontScale.coerceAtLeast(1f)
        // A restored editor overrides the saved disclosure and scroll position (IDEA section 8, Q28).
        val reveal = viewModel.reveal
        LaunchedEffect(reveal, snapshot) {
            if (reveal == null) return@LaunchedEffect
            when (reveal.status) {
                TodoStatus.Active -> activeOpen = true
                TodoStatus.Standby -> standbyOpen = true
                TodoStatus.Completed -> completedOpen = true
            }
            val index = lazyIndexOf(reveal.todoId, snapshot, activeOpen, standbyOpen, completedOpen)
            if (index >= 0) {
                listState.scrollToItem(index + if (singleScroll) 1 else 0)
                viewModel.consumeReveal()
            }
        }
        Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxSize().imePadding()) {
            if (singleScroll) {
                // Short windows and large text: HUD and composer scroll with the tasks, so the
                // task area stays usable and every control stays reachable.
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState) {
                    item(key = "top") { Column { top() } }
                    sections()
                    item(key = "composer") {
                        Column {
                            HorizontalDivider()
                            Composer(viewModel)
                        }
                    }
                }
            } else {
                top()
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState) { sections() }
                HorizontalDivider()
                Composer(viewModel)
            }
        }
    }
}

/**
 * Whether a row held focus when it left the list. Removing a focused row first reports the focus
 * loss and then disposes the row, so a loss in the same moment, or while the row was already
 * leaving, still counts as held.
 */
private class RowFocus {
    private var focused = false
    private var lostAt = Long.MIN_VALUE / 2

    fun update(hasFocus: Boolean, leaving: Boolean) {
        if (focused && !hasFocus) {
            if (leaving) return
            lostAt = SystemClock.uptimeMillis()
        }
        focused = hasFocus
    }

    fun heldUntilRemoval() = focused || SystemClock.uptimeMillis() - lostAt < 100
}

/** The content column's maximum width on wide windows (Web V1: 680 CSS px). */
private val ContentMaxWidth = 680.dp

/** Below this window height (scaled with the font size) the whole screen scrolls as one list. */
private val SingleScrollBelow = 480.dp

/** Level, progress inside the current level, and that level's XP span (IDEA section 3.4). */
@Composable
internal fun Hud(progression: Progression, onOpenSettings: (() -> Unit)? = null) {
    val numbers = NumberFormat.getIntegerInstance()
    val level = NumberFormat.getIntegerInstance().apply {
        minimumIntegerDigits = 3
        isGroupingUsed = false
    }.format(progression.level)
    val current = numbers.format(progression.xpForCurrentLevel)
    val span = numbers.format(progression.xpForNextLevel)
    val identity = identityForLevel(progression.level)
    val rank = stringResource(rankName(identity.rank))
    val spoken = identity.designation?.let { stringResource(R.string.identity_with_designation, rank, it) } ?: rank
    val description = stringResource(R.string.hud_description, numbers.format(progression.level), spoken, current, span)
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(
        Modifier
            .weight(1f)
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RankBadge(progression.level, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.hud_level, level), style = MaterialTheme.typography.titleMedium)
                // Rank and designation wrap instead of being cut; "//" is visual only.
                Text(
                    if (identity.designation == null) rank else "$rank // ${identity.designation}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(stringResource(R.string.hud_xp, current, span), style = MaterialTheme.typography.labelLarge)
        }
        LinearProgressIndicator(
            progress = { progression.progress },
            color = palette.progress,
            trackColor = palette.raisedSurface,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (onOpenSettings != null) {
        IconButton(shape = RectangleShape, onClick = onOpenSettings) {
            Icon(SettingsIcon, contentDescription = stringResource(R.string.settings))
        }
    }
    }
}

/** LINK and the one-away COMBO hint, side by side; they wrap instead of overlapping. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DailyIndicatorRow(daily: DailyIndicators) {
    if (daily.link == null && daily.comboTarget == null) return
    val numbers = NumberFormat.getIntegerInstance()
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (daily.link) {
            LinkState.Ready -> IndicatorChip(stringResource(R.string.link_ready))
            LinkState.Active -> IndicatorChip(stringResource(R.string.link_active))
            null -> Unit
        }
        daily.comboTarget?.let { target ->
            IndicatorChip(stringResource(R.string.combo_hint, numbers.format(target - 1), numbers.format(target)))
        }
    }
}

@Composable
private fun IndicatorChip(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

/**
 * Keeps the daily indicators on the current calendar day: on every start, on time, date and
 * timezone changes, and at the next local midnight while the screen is shown. No alarm or
 * background work is needed (IDEA section 4).
 */
@Composable
private fun DayRefreshEffects(onRefresh: () -> Unit) {
    val context = LocalContext.current
    val currentRefresh by rememberUpdatedState(onRefresh)
    var schedule by remember { mutableIntStateOf(0) }
    LifecycleStartEffect(Unit) {
        currentRefresh()
        onStopOrDispose { }
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                currentRefresh()
                schedule++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(schedule) {
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
        delay(Duration.between(now, midnight).toMillis() + 1)
        currentRefresh()
        schedule++
    }
}

/** The LazyColumn index of a task row, following the same order as the sections below. */
private fun lazyIndexOf(
    id: String,
    snapshot: TaskSnapshot,
    activeOpen: Boolean,
    standbyOpen: Boolean,
    completedOpen: Boolean,
): Int {
    var index = 0
    val sections = listOf(
        Triple(activeOpen, snapshot.active, false),
        Triple(standbyOpen, snapshot.standby, snapshot.hasMoreStandby),
        Triple(completedOpen, snapshot.completed, snapshot.hasMoreCompleted),
    )
    for ((open, todos, more) in sections) {
        index++
        if (!open) continue
        val position = todos.indexOfFirst { it.id == id }
        if (position >= 0) return index + position
        index += if (todos.isEmpty() && !more) 1 else todos.size + if (more) 1 else 0
    }
    return -1
}

private fun LazyListScope.section(
    key: String,
    @StringRes title: Int,
    countLabel: String,
    todos: List<Todo>,
    @StringRes empty: Int,
    open: Boolean,
    onToggle: () -> Unit,
    focus: FocusRequester,
    row: @Composable (Todo) -> Unit,
    @StringRes more: Int? = null,
    onMore: () -> Unit = {},
) {
    item(key = "header-$key") { SectionHeader(title, countLabel, open, onToggle, focus) }
    if (!open) return
    if (more != null) {
        items(todos, key = { it.id }) { todo -> row(todo) }
        item(key = "more-$key") {
            TextButton(shape = RectangleShape, onClick = onMore, modifier = Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp)) {
                Text(stringResource(more))
            }
        }
        return
    }
    if (todos.isEmpty()) {
        item(key = "empty-$key") {
            Text(
                stringResource(empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    } else {
        items(todos, key = { it.id }) { todo -> row(todo) }
    }
}

@Composable
private fun SectionHeader(@StringRes title: Int, countLabel: String, open: Boolean, onToggle: () -> Unit, focus: FocusRequester) {
    val state = stringResource(if (open) R.string.state_expanded else R.string.state_collapsed)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .focusRequester(focus)
            .clickable(onClick = onToggle)
            .semantics(mergeDescendants = true) {
                heading()
                stateDescription = state
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Text(countLabel, style = MaterialTheme.typography.labelLarge)
    }
}

/** A task with its completion control. [pendingCheck] is the requested state while a write runs. */
@Composable
private fun TaskRow(
    todo: Todo,
    pendingCheck: Boolean?,
    deleting: Boolean,
    onSetCompleted: (String, Boolean) -> Unit,
    onEdit: (String, String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val completed = todo.status == TodoStatus.Completed
    val checked = pendingCheck ?: completed
    val action = stringResource(if (completed) R.string.reopen_task else R.string.complete_task, todo.text)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onSetCompleted(todo.id, it) },
            enabled = pendingCheck == null,
            modifier = Modifier.semantics { contentDescription = action },
        )
        Text(
            todo.text,
            textDecoration = if (checked) TextDecoration.LineThrough else null,
            color = if (completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(
                    enabled = pendingCheck == null && !deleting,
                    onClickLabel = stringResource(R.string.edit_task, todo.text),
                    role = Role.Button,
                ) { onEdit(todo.id, todo.text) }
                .padding(end = 12.dp, top = 12.dp, bottom = 12.dp),
        )
        DeleteButton(todo.text, enabled = pendingCheck == null && !deleting) { onDelete(todo.id) }
    }
}

@Composable
private fun DeleteButton(task: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(shape = RectangleShape, onClick = onClick, enabled = enabled) {
        Icon(CrossIcon, contentDescription = stringResource(R.string.delete_task, task))
    }
}

/** A plain cross for Delete and Close, drawn here instead of adding an icon library. */
internal val CrossIcon: ImageVector = ImageVector.Builder(
    name = "cross",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(6.4f, 5f); lineTo(12f, 10.6f); lineTo(17.6f, 5f); lineTo(19f, 6.4f); lineTo(13.4f, 12f)
        lineTo(19f, 17.6f); lineTo(17.6f, 19f); lineTo(12f, 13.4f); lineTo(6.4f, 19f); lineTo(5f, 17.6f)
        lineTo(10.6f, 12f); lineTo(5f, 6.4f); close()
    }
}.build()

/** Three sliders for Settings. */
private val SettingsIcon: ImageVector = ImageVector.Builder(
    name = "settings",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    for ((y, knob) in listOf(6f to 15f, 12f to 8f, 18f to 13f)) {
        path(fill = SolidColor(Color.Black)) {
            moveTo(3f, y - 1f); lineTo(21f, y - 1f); lineTo(21f, y + 1f); lineTo(3f, y + 1f); close()
            moveTo(knob - 2f, y - 3f); lineTo(knob + 2f, y - 3f); lineTo(knob + 2f, y + 3f); lineTo(knob - 2f, y + 3f); close()
        }
    }
}.build()

/**
 * The single inline editor. Save, IME Done or hardware Enter outside composition saves; Cancel or
 * Escape discards. Losing focus does neither (IDEA section 9).
 */
@Composable
private fun TaskEditor(todo: Todo, state: EditState, pendingCheck: Boolean?, viewModel: TodoViewModel) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(todo.id) { if (state.focus) focus.requestFocus() }
    val completed = todo.status == TodoStatus.Completed
    val action = stringResource(if (completed) R.string.reopen_task else R.string.complete_task, todo.text)
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
        Checkbox(
            checked = pendingCheck ?: completed,
            onCheckedChange = { viewModel.setCompleted(todo.id, it) },
            enabled = pendingCheck == null,
            modifier = Modifier.semantics { contentDescription = action },
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.value,
                onValueChange = viewModel::onEditChange,
                label = { Text(stringResource(R.string.edit_task, todo.text)) },
                readOnly = state.saving,
                isError = state.error != null,
                supportingText = state.error?.let { error -> { Text(stringResource(error)) } },
                maxLines = 6,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { viewModel.saveEdit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .onPreviewKeyEvent { event ->
                        when {
                            moveFocusOnTab(event, focusManager) -> true
                            event.key == Key.Escape -> {
                                if (event.type == KeyEventType.KeyDown) viewModel.cancelEdit()
                                true
                            }
                            event.key == Key.Enter && state.value.composition == null -> {
                                if (event.type == KeyEventType.KeyDown) viewModel.saveEdit()
                                true
                            }
                            else -> false
                        }
                    },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(shape = RectangleShape, onClick = { viewModel.saveEdit() }, enabled = !state.saving, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.save))
                }
                OutlinedButton(shape = RectangleShape, onClick = viewModel::cancelEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
        DeleteButton(todo.text, enabled = pendingCheck == null && !state.saving) { viewModel.deleteTask(todo.id) }
    }
}

/** Save, Discard or Keep editing, shown before an action would leave a changed editor. */
@Composable
private fun UnsavedEditDialog(onChoice: (InterruptionChoice) -> Unit) {
    AlertDialog(
        onDismissRequest = { onChoice(InterruptionChoice.KeepEditing) },
        title = { Text(stringResource(R.string.unsaved_title)) },
        text = { Text(stringResource(R.string.unsaved_text)) },
        confirmButton = {
            TextButton(shape = RectangleShape, onClick = { onChoice(InterruptionChoice.Save) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                TextButton(shape = RectangleShape, onClick = { onChoice(InterruptionChoice.Discard) }) { Text(stringResource(R.string.discard)) }
                TextButton(shape = RectangleShape, onClick = { onChoice(InterruptionChoice.KeepEditing) }) {
                    Text(stringResource(R.string.keep_editing))
                }
            }
        },
    )
}

/**
 * Tab and Shift-Tab move focus to the next or previous control. Multi-line text fields would
 * otherwise type a tab character and trap keyboard users (IDEA section 10).
 */
private fun moveFocusOnTab(event: KeyEvent, focusManager: FocusManager): Boolean {
    if (event.key != Key.Tab) return false
    if (event.type == KeyEventType.KeyDown) {
        focusManager.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
    }
    return true
}

/** Narrower than this (scaled with the font size), Add moves below the composer field. */
private val ComposerRowMinWidth = 300.dp

/** The space OutlinedTextField keeps above its border for the floating label. */
private val OutlinedTextFieldLabelSpace = 8.dp

@Composable
private fun Composer(viewModel: TodoViewModel) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val error = viewModel.composerError
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val field: @Composable (Modifier) -> Unit = { fieldModifier ->
            OutlinedTextField(
                value = viewModel.composer,
                onValueChange = viewModel::onComposerChange,
                label = { Text(stringResource(R.string.composer_label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                readOnly = viewModel.adding,
                isError = error != null,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.add { keyboard?.hide() } }),
                modifier = fieldModifier
                    .onPreviewKeyEvent { event ->
                        if (moveFocusOnTab(event, focusManager)) return@onPreviewKeyEvent true
                        // Hardware Enter adds and keeps focus; Enter that commits composed text is left to the IME.
                        if (event.key != Key.Enter || viewModel.composer.composition != null) {
                            return@onPreviewKeyEvent false
                        }
                        if (event.type == KeyEventType.KeyDown) {
                            val hardware = event.nativeKeyEvent.device?.isVirtual == false
                            viewModel.add { if (!hardware) keyboard?.hide() }
                        }
                        true
                    },
            )
        }
        val add: @Composable (Modifier) -> Unit = { buttonModifier ->
            Button(
                shape = RectangleShape,
                onClick = { viewModel.add { keyboard?.hide() } },
                modifier = buttonModifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.add))
            }
        }
        BoxWithConstraints {
            if (maxWidth < ComposerRowMinWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
                // Large text on a narrow window: a full-width field with Add below it.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    field(Modifier.fillMaxWidth())
                    add(Modifier.fillMaxWidth())
                }
            } else {
                // Add matches the field: same top edge (below the space kept for the floating label) and same height.
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    field(Modifier.weight(1f))
                    add(Modifier.padding(top = OutlinedTextFieldLabelSpace).fillMaxHeight())
                }
            }
        }
        viewModel.draftWarning?.let { warning ->
            Text(stringResource(warning), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        viewModel.undoOffer?.let { UndoRow(it.snapshot.text, viewModel::undo) }
        val message = when {
            error != null -> stringResource(error)
            else -> when (val feedback = viewModel.feedback) {
                null -> null
                is Feedback.Message -> stringResource(feedback.text)
                is Feedback.Completed -> completionFeedback(feedback.result)
            }
        }
        if (message != null) {
            Text(
                message,
                color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/**
 * The deletion and its Undo, kept apart from ordinary feedback so a newer message can never hide
 * or relabel the deletion it restores.
 */
@Composable
private fun UndoRow(task: String, onUndo: () -> Unit) {
    val undoLabel = stringResource(R.string.undo_delete_of, task)
    Row(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.deleted_label, task), modifier = Modifier.weight(1f))
        TextButton(shape = RectangleShape, 
            onClick = onUndo,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = undoLabel },
        ) { Text(stringResource(R.string.undo)) }
    }
}

/** "TASK COMPLETE · +15 XP · LINK +5 · LEVEL 5 · CAPACITY 9 · 1 STANDBY TASK PROMOTED" (Web V1 completionFeedback). */
@Composable
private fun completionFeedback(result: CompletionResult.Completed): String {
    val award = result.award ?: return stringResource(R.string.feedback_already_credited)
    val numbers = NumberFormat.getIntegerInstance()
    val parts = mutableListOf(
        stringResource(R.string.feedback_complete),
        stringResource(R.string.feedback_xp, numbers.format(award.totalXp)),
    )
    if (award.linkBonus > 0) parts += stringResource(R.string.feedback_link, numbers.format(award.linkBonus))
    if (award.comboBonus > 0) parts += stringResource(R.string.feedback_combo, numbers.format(award.comboBonus))
    // Priority: a new rank, else a new designation, else a level increase (IDEA section 3.5).
    val locale = LocalConfiguration.current.locales[0]
    val before = identityForLevel(result.before.level)
    val after = identityForLevel(result.after.level)
    when {
        after.rank != before.rank ->
            parts += stringResource(R.string.feedback_rank, stringResource(rankName(after.rank)).uppercase(locale))
        after.designation != null && after.designation != before.designation ->
            parts += stringResource(R.string.feedback_designation, after.designation.uppercase(locale))
        result.after.level > result.before.level ->
            parts += stringResource(R.string.feedback_level, numbers.format(result.after.level))
    }
    val capacity = activeCapacity(result.after.level)
    if (capacity > activeCapacity(result.before.level)) {
        parts += stringResource(R.string.feedback_capacity, numbers.format(capacity))
    }
    if (result.promoted > 0) {
        parts += pluralStringResource(R.plurals.feedback_promoted, result.promoted, numbers.format(result.promoted))
    }
    return parts.joinToString(" · ")
}

/**
 * The blocking screen for data that could not be opened, trusted or read. It never shows an
 * out-of-date list. Retry and confirmed erasure stay available, except that data from a newer
 * app version is never offered for erasure here.
 */
@Composable
private fun LocalDataProblemScreen(reason: ProblemReason, viewModel: TodoViewModel, modifier: Modifier) {
    var confirming by remember { mutableStateOf(false) }
    val message = when (reason) {
        ProblemReason.OpenFailed -> R.string.local_data_problem
        ProblemReason.LoadFailed -> R.string.load_failed
        ProblemReason.LoadFailedAfterSave -> R.string.saved_reload
        ProblemReason.NewerVersion -> R.string.newer_version
        ProblemReason.ErasedReloadFailed -> R.string.erased_reload_failed
        ProblemReason.ResetIncomplete -> R.string.reset_incomplete
    }
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(message), style = MaterialTheme.typography.titleMedium)
        if (reason == ProblemReason.OpenFailed) Text(stringResource(R.string.local_data_problem_hint))
        (viewModel.feedback as? Feedback.Message)?.takeIf { it.text == R.string.unsupported_clock }?.let {
            Text(stringResource(it.text), color = MaterialTheme.colorScheme.error)
        }
        Button(shape = RectangleShape, onClick = viewModel::retry, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.retry)) }
        if (reason != ProblemReason.NewerVersion) {
            OutlinedButton(shape = RectangleShape, onClick = { confirming = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.erase_local_data))
            }
        }
    }
    if (confirming) {
        EraseDialog(
            erasing = viewModel.erasing,
            onConfirm = {
                confirming = false
                viewModel.eraseLocalData()
            },
            onDismiss = { confirming = false },
        )
    }
}

/** Confirms full erasure. Cancel and Back change nothing (IDEA section 7, Confirmed erasure). */
@Composable
fun EraseDialog(erasing: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.erase_title)) },
        text = { Text(stringResource(R.string.erase_body)) },
        confirmButton = {
            TextButton(shape = RectangleShape, onClick = onConfirm, enabled = !erasing) {
                Text(stringResource(if (erasing) R.string.erasing else R.string.erase_local_data), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(shape = RectangleShape, onClick = onDismiss, enabled = !erasing) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun ProblemScreen(@StringRes message: Int, onRetry: () -> Unit, modifier: Modifier) {
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(message), style = MaterialTheme.typography.titleMedium)
        Button(shape = RectangleShape, onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}
