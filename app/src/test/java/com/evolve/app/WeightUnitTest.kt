package com.evolve.app

import com.evolve.app.data.WeightUnit
import com.evolve.app.data.formatWeight
import com.evolve.app.data.parseWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightUnitTest {

    @Test
    fun `kg se muestra igual`() {
        assertEquals("40", WeightUnit.KG.number(40.0))
        assertEquals("62.5 kg", WeightUnit.KG.label(62.5))
    }

    @Test
    fun `kg a libras con un decimal`() {
        assertEquals("220.5", WeightUnit.LB.number(100.0))
        assertEquals("88.2 lb", WeightUnit.LB.label(40.0))
    }

    @Test
    fun `libras capturadas vuelven a kg`() {
        val kg = WeightUnit.LB.toKg(220.46226218)
        assertEquals(100.0, kg, 0.0001)
        assertEquals(40.0, WeightUnit.LB.toKg(WeightUnit.LB.fromKg(40.0)), 1e-9)
    }

    @Test
    fun `formato quita decimales sobrantes`() {
        assertEquals("40", formatWeight(40.0))
        assertEquals("40.3", formatWeight(40.25))
        assertEquals("0", formatWeight(0.0))
    }

    @Test
    fun `acepta coma o punto decimal`() {
        assertEquals(62.5, parseWeight(" 62,5 ")!!, 0.0)
        assertEquals(62.5, parseWeight("62.5")!!, 0.0)
        assertNull(parseWeight("abc"))
    }

    @Test
    fun `nombre desconocido usa kg`() {
        assertEquals(WeightUnit.KG, WeightUnit.fromName(null))
        assertEquals(WeightUnit.KG, WeightUnit.fromName("STONE"))
        assertEquals(WeightUnit.LB, WeightUnit.fromName("LB"))
    }
}
