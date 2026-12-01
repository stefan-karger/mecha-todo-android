package stefankarger.mechatodo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import stefankarger.mechatodo.R

@Composable
fun MechaTodoApp(viewModel: TodoViewModel = viewModel(factory = TodoViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        val modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)
        when (state) {
            ScreenState.Opening -> OpeningScreen(modifier)
            ScreenState.Ready -> ReadyScreen(modifier)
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
private fun ReadyScreen(modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.section_active),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.empty_active))
    }
}

@Composable
private fun ProblemScreen(@StringRes message: Int, onRetry: () -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(message), style = MaterialTheme.typography.titleMedium)
        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}
