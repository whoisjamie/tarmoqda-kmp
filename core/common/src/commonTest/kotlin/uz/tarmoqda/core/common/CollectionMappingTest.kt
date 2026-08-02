package uz.tarmoqda.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CollectionMappingTest {
    @Test
    fun mapsEveryValidElement() {
        assertEquals(listOf(2, 4, 6), listOf(1, 2, 3).mapAllOrNull { it * 2 })
    }

    @Test
    fun rejectsTheWholeCollectionWhenOneElementIsInvalid() {
        assertNull(listOf("1", "invalid", "3").mapAllOrNull(String::toIntOrNull))
    }
}
