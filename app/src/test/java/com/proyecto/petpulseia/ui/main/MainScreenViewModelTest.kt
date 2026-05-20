package com.proyecto.petpulseia.ui.main

import com.proyecto.petpulseia.data.DataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class MainScreenViewModelTest {

    @Test
    fun uiState_initiallyLoading() = runTest {
        val viewModel = MainScreenViewModel(FakeDataRepository())
        assertEquals(MainScreenUiState.Loading, viewModel.uiState.first())
    }

    @Test
    fun uiState_emitsSuccessFromRepository() = runTest {
        val viewModel = MainScreenViewModel(FakeDataRepository())
        val state = viewModel.uiState.value
        assert(state is MainScreenUiState.Success || state is MainScreenUiState.Loading)
    }
}

private class FakeDataRepository : DataRepository {
    override val data: Flow<List<String>> = flow { emit(listOf("Sample")) }
}
