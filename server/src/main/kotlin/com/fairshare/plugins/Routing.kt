package com.fairshare.plugins

import com.fairshare.repository.*
import com.fairshare.routes.*
import com.fairshare.service.SettlementService
import io.ktor.server.application.*
import io.ktor.server.routing.*

fun Application.configureRouting(
    userRepository: UserRepository,
    issueRepository: IssueRepository,
    proposalRepository: ProposalRepository,
    pledgeRepository: PledgeRepository,
    settlementService: SettlementService,
) {
    routing {
        authRoutes(userRepository)
        issueRoutes(issueRepository)
        proposalRoutes(proposalRepository, settlementService)
        pledgeRoutes(pledgeRepository, proposalRepository)
        userRoutes(userRepository, issueRepository, proposalRepository, pledgeRepository)
    }
}
