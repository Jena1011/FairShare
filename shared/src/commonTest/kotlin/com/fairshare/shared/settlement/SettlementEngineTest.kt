package com.fairshare.shared.settlement

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettlementEngineTest {

    @Test
    fun `design doc example - three supporters`() {
        val pledges = listOf(
            PledgeInput(id = "甲", budgetCap = 300_000_00, personalCap = 80_000_00),
            PledgeInput(id = "乙", budgetCap = 600_000_00, personalCap = 150_000_00),
            PledgeInput(id = "丙", budgetCap = 900_000_00, personalCap = 250_000_00),
        )
        val result = SettlementEngine.settle(pledges)
        assertEquals(80_000_00L, result.payments["甲"])
        assertEquals(150_000_00L, result.payments["乙"])
        assertEquals(250_000_00L, result.payments["丙"])
        assertEquals(480_000_00L, result.totalRaised)
    }

    @Test
    fun `single supporter`() {
        val pledges = listOf(
            PledgeInput(id = "A", budgetCap = 100_000_00, personalCap = 50_000_00),
        )
        val result = SettlementEngine.settle(pledges)
        assertEquals(50_000_00L, result.payments["A"])
        assertEquals(50_000_00L, result.totalRaised)
    }

    @Test
    fun `no supporters`() {
        val result = SettlementEngine.settle(emptyList())
        assertEquals(0L, result.totalRaised)
        assertTrue(result.payments.isEmpty())
    }

    @Test
    fun `personal caps not binding`() {
        val pledges = listOf(
            PledgeInput(id = "A", budgetCap = 300_000_00, personalCap = 200_000_00),
            PledgeInput(id = "B", budgetCap = 300_000_00, personalCap = 200_000_00),
            PledgeInput(id = "C", budgetCap = 300_000_00, personalCap = 200_000_00),
        )
        val result = SettlementEngine.settle(pledges)
        assertEquals(100_000_00L, result.payments["A"])
        assertEquals(100_000_00L, result.payments["B"])
        assertEquals(100_000_00L, result.payments["C"])
        assertEquals(300_000_00L, result.totalRaised)
    }

    @Test
    fun `same budget different personal caps`() {
        val pledges = listOf(
            PledgeInput(id = "A", budgetCap = 600_000_00, personalCap = 50_000_00),
            PledgeInput(id = "B", budgetCap = 600_000_00, personalCap = 300_000_00),
            PledgeInput(id = "C", budgetCap = 600_000_00, personalCap = 300_000_00),
        )
        val result = SettlementEngine.settle(pledges)
        // A pays 50萬 (hit personal cap in first round)
        // Remaining 450萬 / 2 people = 225萬 each → B and C each pay 50+225=275萬
        // Total = 50 + 275 + 275 = 600萬
        assertEquals(50_000_00L, result.payments["A"])
        assertEquals(275_000_00L, result.payments["B"])
        assertEquals(275_000_00L, result.payments["C"])
        assertEquals(600_000_00L, result.totalRaised)
    }

    @Test
    fun `iqr mean - basic case`() {
        val budgetCaps = listOf(300_000_00L, 600_000_00L, 900_000_00L)
        val iqrMean = SettlementEngine.calculateIqrMean(budgetCaps)
        assertEquals(600_000_00L, iqrMean)
    }

    @Test
    fun `iqr mean - with outliers`() {
        val budgetCaps = listOf(100_000_00L, 100_000_00L, 100_000_00L, 100_000_00L, 10_000_000_00L)
        val iqrMean = SettlementEngine.calculateIqrMean(budgetCaps)
        assertEquals(100_000_00L, iqrMean)
    }

    @Test
    fun `iqr mean - single value`() {
        assertEquals(500_000_00L, SettlementEngine.calculateIqrMean(listOf(500_000_00L)))
    }

    @Test
    fun `iqr mean - two values`() {
        assertEquals(150_000_00L, SettlementEngine.calculateIqrMean(listOf(100_000_00L, 200_000_00L)))
    }

    @Test
    fun `design doc example - settlement fails threshold`() {
        val pledges = listOf(
            PledgeInput(id = "甲", budgetCap = 300_000_00, personalCap = 80_000_00),
            PledgeInput(id = "乙", budgetCap = 600_000_00, personalCap = 150_000_00),
            PledgeInput(id = "丙", budgetCap = 900_000_00, personalCap = 250_000_00),
        )
        val result = SettlementEngine.settle(pledges)
        val iqrMean = SettlementEngine.calculateIqrMean(pledges.map { it.budgetCap })
        assertTrue(result.totalRaised < iqrMean, "48萬 < 60萬 should fail")
    }
}
