package com.fairshare.shared.settlement

data class PledgeInput(val id: String, val budgetCap: Long, val personalCap: Long)

data class SettlementResult(val totalRaised: Long, val payments: Map<String, Long>)

object SettlementEngine {
    fun settle(pledges: List<PledgeInput>): SettlementResult {
        if (pledges.isEmpty()) return SettlementResult(0L, emptyMap())

        val sorted = pledges.sortedBy { it.budgetCap }
        val paid = mutableMapOf<String, Long>()
        sorted.forEach { paid[it.id] = 0L }

        var totalRaised = 0L
        val activeIds = sorted.map { it.id }.toMutableSet()
        val pledgeMap = sorted.associateBy { it.id }

        val layers = sorted.map { it.budgetCap }.distinct()

        for (layerBudget in layers) {
            if (activeIds.isEmpty()) break

            var gap = layerBudget - totalRaised
            if (gap <= 0) continue

            while (gap > 0 && activeIds.isNotEmpty()) {
                val activeCount = activeIds.size
                val perPerson = gap / activeCount
                if (perPerson == 0L) break

                val minRemaining = activeIds.minOf { id ->
                    pledgeMap[id]!!.personalCap - paid[id]!!
                }

                if (minRemaining <= 0L) {
                    activeIds.removeAll { id -> (pledgeMap[id]!!.personalCap - paid[id]!!) <= 0L }
                    continue
                }

                if (minRemaining < perPerson) {
                    val payment = minRemaining
                    activeIds.forEach { id -> paid[id] = paid[id]!! + payment }
                    totalRaised += payment * activeCount
                    gap -= payment * activeCount
                    activeIds.removeAll { id -> (pledgeMap[id]!!.personalCap - paid[id]!!) <= 0L }
                } else {
                    activeIds.forEach { id -> paid[id] = paid[id]!! + perPerson }
                    totalRaised += perPerson * activeCount
                    val remainder = gap - perPerson * activeCount
                    if (remainder > 0 && activeIds.isNotEmpty()) {
                        val firstId = activeIds.first()
                        paid[firstId] = paid[firstId]!! + remainder
                        totalRaised += remainder
                    }
                    gap = 0
                    activeIds.removeAll { id -> pledgeMap[id]!!.budgetCap <= layerBudget }
                    activeIds.removeAll { id -> (pledgeMap[id]!!.personalCap - paid[id]!!) <= 0L }
                }
            }
        }

        return SettlementResult(totalRaised, paid.toMap())
    }

    fun calculateIqrMean(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        if (values.size == 1) return values.first()

        val sorted = values.sorted()
        val n = sorted.size
        val q1Index = (n - 1) * 0.25
        val q3Index = (n - 1) * 0.75
        val q1 = interpolate(sorted, q1Index)
        val q3 = interpolate(sorted, q3Index)

        val iqrValues = sorted.filter { it.toDouble() >= q1 && it.toDouble() <= q3 }
        return if (iqrValues.isEmpty()) sorted.average().toLong()
        else iqrValues.average().toLong()
    }

    private fun interpolate(sorted: List<Long>, index: Double): Double {
        val lower = index.toInt()
        val upper = lower + 1
        if (upper >= sorted.size) return sorted[lower].toDouble()
        val fraction = index - lower
        return sorted[lower] + fraction * (sorted[upper] - sorted[lower])
    }
}
