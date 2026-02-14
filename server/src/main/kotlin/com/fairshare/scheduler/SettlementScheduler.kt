package com.fairshare.scheduler

import com.fairshare.repository.ProposalRepository
import com.fairshare.service.SettlementService
import kotlinx.coroutines.*
import org.slf4j.LoggerFactory
import java.util.*

class SettlementScheduler(
    private val proposalRepository: ProposalRepository,
    private val settlementService: SettlementService,
) {
    private val logger = LoggerFactory.getLogger(this::class.java)
    private var job: Job? = null

    fun start(scope: CoroutineScope, intervalMs: Long = 60_000) {
        job = scope.launch {
            while (isActive) {
                try {
                    val expired = proposalRepository.findExpiredFunding()
                    expired.forEach { proposal ->
                        try {
                            logger.info("Settling proposal: ${proposal.id}")
                            settlementService.settleProposal(UUID.fromString(proposal.id))
                        } catch (e: Exception) { logger.error("Failed to settle proposal ${proposal.id}", e) }
                    }
                } catch (e: Exception) { logger.error("Settlement scheduler error", e) }
                delay(intervalMs)
            }
        }
    }

    fun stop() { job?.cancel() }
}
