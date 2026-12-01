package stefankarger.mechatodo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import stefankarger.mechatodo.MechaTodoApplication
import stefankarger.mechatodo.data.StartupResult
import stefankarger.mechatodo.data.TodoRepository

enum class ScreenState { Opening, Ready, LocalDataProblem, UnsupportedClock }

class TodoViewModel(private val repository: TodoRepository) : ViewModel() {
    private val _state = MutableStateFlow(ScreenState.Opening)
    val state: StateFlow<ScreenState> = _state.asStateFlow()

    init {
        open()
    }

    fun retry() {
        repository.close()
        open()
    }

    private fun open() {
        _state.value = ScreenState.Opening
        viewModelScope.launch {
            _state.value = when (repository.open()) {
                StartupResult.Ready -> ScreenState.Ready
                StartupResult.LocalDataProblem -> ScreenState.LocalDataProblem
                StartupResult.UnsupportedClock -> ScreenState.UnsupportedClock
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                TodoViewModel((this[APPLICATION_KEY] as MechaTodoApplication).repository)
            }
        }
    }
}
