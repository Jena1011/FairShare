package com.fairshare.scheduler

import com.fairshare.repository.ProposalRepository
import com.fairshare.service.BiddingService
import com.fairshare.service.SettlementService
import kotlinx.coroutines.*
import org.slf4j.LoggerFactory
import java.util.*

class SettlementScheduler(
    private val proposalRepository: ProposalRepository,
    private val settlementService: SettlementService,
    private val biddingService: BiddingService,
) {
    private val logger = LoggerFactory.getLogger(this::class.java)
    private var job: Job? = null

    fun start(scope: CoroutineScope, intervalMs: Long = 60_000) {
        job = scope.launch {
            while (isActive) {
                try {
                    val expiredFunding = proposalRepository.findExpiredFunding()
                    expiredFunding.forEach { proposal ->
                        try {
                            logger.info("Settling proposal: ${proposal.id}")
                            settlementService.settleProposal(UUID.fromString(proposal.id))
                        } catch (e: Exception) { logger.error("Failed to settle proposal ${proposal.id}", e) }
                    }

                    val expiredVoting = proposalRepository.findExpiredVoting()
                    expiredVoting.forEach { proposal ->
                        try {
                            logger.info("Tallying votes for proposal: ${proposal.id}")
                            biddingService.tallyVotes(UUID.fromString(proposal.id))
                        } catch (e: Exception) { logger.error("Failed to tally votes for proposal ${proposal.id}", e) }
                    }

                    // Phase 3: log bidding deadline expiry (informational)
                    val pastBidding = proposalRepository.findExpiredBidding()
                    if (pastBidding.isNotEmpty()) {
                        logger.info("[Scheduler] ${pastBidding.size} proposal(s) past biddingDeadline, voting still open")
                    }
                } catch (e: Exception) { logger.error("Settlement scheduler error", e) }
                delay(intervalMs)
            }
        }
    }

    fun stop() { job?.cancel() }
}
