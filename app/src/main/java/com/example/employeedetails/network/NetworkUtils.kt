package com.example.employeedetails.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.employeedetails.model.Employee
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.lang.reflect.Type
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Utility functions for networking, connectivity verification, safe coroutine execution,
 * and robust JSON deserialization accommodating dynamic root schemas and null/missing keys.
 */
object NetworkUtils {

    private val gson: Gson by lazy {
        GsonBuilder()
            .registerTypeAdapter(Employee::class.java, SafeEmployeeDeserializer())
            .create()
    }

    /**
     * Inspects active network capabilities to determine if internet connectivity is available.
     */
    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false

        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false

        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Safely executes a suspend network block on [dispatcher], translating known network,
     * HTTP, and JSON exceptions into structured Kotlin [Result] objects while preserving
     * coroutine cancellation.
     */
    suspend fun <T> safeApiCall(
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
        apiCall: suspend () -> T
    ): Result<T> {
        return withContext(dispatcher) {
            try {
                Result.success(apiCall())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                val readableException = when (throwable) {
                    is UnknownHostException,
                    is ConnectException,
                    is NoRouteToHostException -> {
                        IOException("No internet connection. Please verify your network and retry.", throwable)
                    }
                    is SocketTimeoutException -> {
                        IOException("Connection timed out. Server took too long to respond.", throwable)
                    }
                    is SSLException -> {
                        IOException("Secure HTTPS connection failed. Please check your device date or network.", throwable)
                    }
                    is HttpException -> {
                        val code = throwable.code()
                        IOException("Server returned error ($code): ${throwable.message()}", throwable)
                    }
                    is JsonSyntaxException,
                    is JsonParseException -> {
                        IOException("Received invalid data format from server. Please try again.", throwable)
                    }
                    is IOException -> {
                        IOException(throwable.message ?: "Network communication error occurred.", throwable)
                    }
                    else -> {
                        Exception(throwable.message ?: "An unexpected error occurred.", throwable)
                    }
                }
                Result.failure(readableException)
            }
        }
    }

    /**
     * Robustly parses the employee JSON payload, gracefully handling:
     * 1. Direct root JSON array: `[ { "name": "James", ... } ]`
     * 2. Wrapped root JSON object: `{ "employees": [ ... ] }` or `{ "data": [ ... ] }`
     * 3. Null array entries, null field values, missing keys, and stringified numbers.
     */
    fun parseEmployeesJson(jsonString: String): List<Employee> {
        if (jsonString.isBlank()) return emptyList()

        val jsonElement: JsonElement = JsonParser.parseString(jsonString)
        if (jsonElement.isJsonNull) return emptyList()

        val targetArray: JsonArray? = when {
            jsonElement.isJsonArray -> jsonElement.asJsonArray
            jsonElement.isJsonObject -> extractEmployeeArray(jsonElement.asJsonObject)
            else -> null
        }

        if (targetArray == null) return emptyList()

        return targetArray.mapNotNull { element ->
            if (element == null || element.isJsonNull || !element.isJsonObject) {
                null
            } else {
                gson.fromJson(element, Employee::class.java)
            }
        }
    }

    private fun extractEmployeeArray(jsonObject: JsonObject): JsonArray? {
        val employeesElement = jsonObject.get("employees")
        if (employeesElement != null && employeesElement.isJsonArray) {
            return employeesElement.asJsonArray
        }

        val dataElement = jsonObject.get("data")
        if (dataElement != null && dataElement.isJsonArray) {
            return dataElement.asJsonArray
        }

        val firstArrayEntry = jsonObject.entrySet().firstOrNull { it.value != null && it.value.isJsonArray }
        return firstArrayEntry?.value?.asJsonArray
    }

    /**
     * Custom Gson deserializer ensuring Kotlin non-nullable properties in [Employee]
     * are never populated with nulls and missing/malformed keys fall back safely.
     */
    private class SafeEmployeeDeserializer : JsonDeserializer<Employee> {
        override fun deserialize(
            json: JsonElement?,
            typeOfT: Type?,
            context: JsonDeserializationContext?
        ): Employee {
            if (json == null || !json.isJsonObject) {
                return Employee()
            }
            val obj = json.asJsonObject
            return Employee(
                name = obj.safeString("name"),
                age = obj.safeInt("age"),
                salary = obj.safeInt("salary")
            )
        }

        private fun JsonObject.safeString(key: String): String {
            val element = get(key) ?: return ""
            if (element.isJsonNull || !element.isJsonPrimitive) return ""
            return runCatching { element.asString }.getOrDefault("")
        }

        private fun JsonObject.safeInt(key: String): Int {
            val element = get(key) ?: return 0
            if (element.isJsonNull || !element.isJsonPrimitive) return 0
            val primitive = element.asJsonPrimitive
            return when {
                primitive.isNumber -> runCatching { primitive.asDouble.toInt() }.getOrDefault(0)
                primitive.isString -> {
                    val trimmed = primitive.asString.trim()
                    trimmed.toIntOrNull() ?: trimmed.toDoubleOrNull()?.toInt() ?: 0
                }
                else -> 0
            }
        }
    }
}
