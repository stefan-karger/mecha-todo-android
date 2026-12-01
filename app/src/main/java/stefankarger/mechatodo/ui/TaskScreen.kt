package stefankarger.mechatodo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import stefankarger.mechatodo.R
import stefankarger.mechatodo.data.TaskSnapshot
import stefankarger.mechatodo.data.Todo

@Composable
fun MechaTodoApp(viewModel: TodoViewModel = viewModel(factory = TodoViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        val modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
        when (val current = state) {
            ScreenState.Opening -> OpeningScreen(modifier)
            is ScreenState.Ready -> TaskScreen(current.snapshot, viewModel, modifier)
            ScreenState.LocalDataProblem ->
                ProblemScreen(R.string.local_data_problem, viewModel::retry, modifier)
            ScreenState.UnsupportedClock ->
                ProblemScreen(R.string.unsupported_clock, viewModel::retry, modifier)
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
    var activeOpen by rememberSaveable { mutableStateOf(true) }
    var standbyOpen by rememberSaveable { mutableStateOf(false) }
    var completedOpen by rememberSaveable { mutableStateOf(false) }

    Column(modifier) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            section(
                key = "active",
                title = R.string.section_active,
                countLabel = "${snapshot.active.size} / ${snapshot.activeCapacity}",
                todos = snapshot.active,
                empty = R.string.empty_active,
                open = activeOpen,
                onToggle = { activeOpen = !activeOpen },
            )
            section(
                key = "standby",
                title = R.string.section_standby,
                countLabel = snapshot.standby.size.toString(),
                todos = snapshot.standby,
                empty = R.string.empty_standby,
                open = standbyOpen,
                onToggle = { standbyOpen = !standbyOpen },
            )
            section(
                key = "completed",
                title = R.string.section_completed,
                countLabel = snapshot.completed.size.toString(),
                todos = snapshot.completed,
                empty = R.string.empty_completed,
                open = completedOpen,
                onToggle = { completedOpen = !completedOpen },
            )
        }
        HorizontalDivider()
        Composer(viewModel)
    }
}

private fun LazyListScope.section(
    key: String,
    @StringRes title: Int,
    countLabel: String,
    todos: List<Todo>,
    @StringRes empty: Int,
    open: Boolean,
    onToggle: () -> Unit,
) {
    item(key = "header-$key") { SectionHeader(title, countLabel, open, onToggle) }
    if (!open) return
    if (todos.isEmpty()) {
        item(key = "empty-$key") {
            Text(
                stringResource(empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    } else {
        items(todos, key = { it.id }) { todo -> TaskRow(todo) }
    }
}

@Composable
private fun SectionHeader(@StringRes title: Int, countLabel: String, open: Boolean, onToggle: () -> Unit) {
    val state = stringResource(if (open) R.string.state_expanded else R.string.state_collapsed)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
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

@Composable
private fun TaskRow(todo: Todo) {
    Text(
        todo.text,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun Composer(viewModel: TodoViewModel) {
    val keyboard = LocalSoftwareKeyboardController.current
    val error = viewModel.composerError
    val feedback = viewModel.feedback
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = viewModel.composer,
                onValueChange = viewModel::onComposerChange,
                label = { Text(stringResource(R.string.composer_label)) },
                readOnly = viewModel.adding,
                isError = error != null,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.add { keyboard?.hide() } }),
                modifier = Modifier
                    .weight(1f)
                    .onPreviewKeyEvent { event ->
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
            Button(onClick = { viewModel.add { keyboard?.hide() } }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.add))
            }
        }
        val message = error ?: feedback
        if (message != null) {
            Text(
                stringResource(message),
                color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun ProblemScreen(@StringRes message: Int, onRetry: () -> Unit, modifier: Modifier) {
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(message), style = MaterialTheme.typography.titleMedium)
        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}
