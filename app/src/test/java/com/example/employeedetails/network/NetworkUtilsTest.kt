package com.example.employeedetails.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying JSON parsing resilience for both root-array and wrapped-object payloads,
 * as well as null/missing keys and malformed numeric fields.
 */
class NetworkUtilsTest {

    @Test
    fun parseEmployeesJson_wrappedInEmployeesObject_parsesCorrectly() {
        val json = """
            {
              "employees": [
                { "name": "James", "age": 27, "salary": 17000 },
                { "name": "Emma", "age": 27, "salary": 45000 }
              ]
            }
        """.trimIndent()

        val result = NetworkUtils.parseEmployeesJson(json)
        assertEquals(2, result.size)
        assertEquals("James", result[0].name)
        assertEquals(27, result[0].age)
        assertEquals(17000, result[0].salary)
        assertEquals("Emma", result[1].name)
        assertEquals(45000, result[1].salary)
    }

    @Test
    fun parseEmployeesJson_directRootArray_parsesCorrectly() {
        val json = """
            [
              { "name": "Robert", "age": 30, "salary": 25000 },
              { "name": "Kumar", "age": 28, "salary": 14000 }
            ]
        """.trimIndent()

        val result = NetworkUtils.parseEmployeesJson(json)
        assertEquals(2, result.size)
        assertEquals("Robert", result[0].name)
        assertEquals(30, result[0].age)
        assertEquals(25000, result[0].salary)
    }

    @Test
    fun parseEmployeesJson_wrappedInDataObject_parsesCorrectly() {
        val json = """
            {
              "data": [
                { "name": "Ganesh", "age": 35, "salary": 35000 }
              ]
            }
        """.trimIndent()

        val result = NetworkUtils.parseEmployeesJson(json)
        assertEquals(1, result.size)
        assertEquals("Ganesh", result[0].name)
    }

    @Test
    fun parseEmployeesJson_nullAndMissingKeys_defaultsSafelyWithoutCrash() {
        val json = """
            {
              "employees": [
                null,
                { "name": null, "age": null, "salary": null },
                { "age": 29 },
                {},
                { "name": "Krish", "age": "27", "salary": "15000" },
                { "name": "Test", "age": "N/A", "salary": "unknown" }
              ]
            }
        """.trimIndent()

        val result = NetworkUtils.parseEmployeesJson(json)
        assertEquals(5, result.size)

        // All-null fields fallback cleanly without null Kotlin properties
        assertEquals("", result[0].name)
        assertEquals(0, result[0].age)
        assertEquals(0, result[0].salary)
        assertEquals("?", result[0].initial)
        assertEquals("Unknown", result[0].displayName("Unknown"))

        // Missing name & salary
        assertEquals("", result[1].name)
        assertEquals(29, result[1].age)
        assertEquals(0, result[1].salary)

        // Completely empty object
        assertEquals("", result[2].name)
        assertEquals(0, result[2].age)
        assertEquals(0, result[2].salary)

        // Stringified numeric fields
        assertEquals("Krish", result[3].name)
        assertEquals(27, result[3].age)
        assertEquals(15000, result[3].salary)

        // Invalid numeric strings
        assertEquals("Test", result[4].name)
        assertEquals(0, result[4].age)
        assertEquals(0, result[4].salary)
    }

    @Test
    fun parseEmployeesJson_emptyBlankOrNullPayload_returnsEmptyList() {
        assertTrue(NetworkUtils.parseEmployeesJson("").isEmpty())
        assertTrue(NetworkUtils.parseEmployeesJson("   ").isEmpty())
        assertTrue(NetworkUtils.parseEmployeesJson("null").isEmpty())
        assertTrue(NetworkUtils.parseEmployeesJson("""{"employees": null}""").isEmpty())
    }
}
