package com.example.employeedetails.viewmodel

import com.example.employeedetails.model.Employee
import com.example.employeedetails.network.ApiService
import com.example.employeedetails.repository.EmployeeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
class EmployeeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadEmployees_success_emitsSuccessStateWithParsedEmployees() = runTest(testDispatcher) {
        val json = """
            {
              "employees": [
                { "name": "James", "age": 27, "salary": 17000 },
                { "name": "Robert", "age": 27, "salary": 25000 }
              ]
            }
        """.trimIndent()
        val fakeApi = FakeApiService {
            Response.success(json.toResponseBody("application/json".toMediaType()))
        }
        val repository = EmployeeRepository(apiService = fakeApi, ioDispatcher = testDispatcher)
        val viewModel = EmployeeViewModel(repository)

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        val employees = (state as UiState.Success<List<Employee>>).data
        assertEquals(2, employees.size)
        assertEquals("James", employees[0].name)
        assertEquals(25000, employees[1].salary)
    }

    @Test
    fun loadEmployees_offlineThenRetry_recoversFromErrorToSuccess() = runTest(testDispatcher) {
        var shouldFail = true
        val json = """{"employees":[{"name":"Emma","age":27,"salary":45000}]}"""
        val fakeApi = FakeApiService {
            if (shouldFail) {
                throw UnknownHostException("Unable to resolve host")
            }
            Response.success(json.toResponseBody("application/json".toMediaType()))
        }
        val repository = EmployeeRepository(apiService = fakeApi, ioDispatcher = testDispatcher)
        val viewModel = EmployeeViewModel(repository)

        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is UiState.Error)

        // Simulate coming back online and tapping Retry
        shouldFail = false
        viewModel.loadEmployees()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is UiState.Success)
        assertEquals("Emma", (state as UiState.Success).data.single().name)
    }

    @Test
    fun loadEmployees_emptyList_emitsEmptyState() = runTest(testDispatcher) {
        val fakeApi = FakeApiService {
            Response.success("""{"employees":[]}""".toResponseBody("application/json".toMediaType()))
        }
        val repository = EmployeeRepository(apiService = fakeApi, ioDispatcher = testDispatcher)
        val viewModel = EmployeeViewModel(repository)

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is UiState.Empty)
    }

    private class FakeApiService(
        private val responseProvider: suspend () -> Response<ResponseBody>
    ) : ApiService {
        override suspend fun getEmployeeDetails(): Response<ResponseBody> = responseProvider()
    }
}
