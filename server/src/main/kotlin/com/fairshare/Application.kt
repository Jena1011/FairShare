package com.fairshare

import com.fairshare.db.DatabaseFactory
import com.fairshare.plugins.*
import com.fairshare.repository.*
import com.fairshare.scheduler.SettlementScheduler
import com.fairshare.service.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.cors.routing.*

fun main() {
    // Force UTC to eliminate JDBC/Exposed timezone conversion issues
    java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))

    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        module()
    }.start(wait = true)
}

fun Application.module() {
    DatabaseFactory.init()
    val userRepository = UserRepository()
    val issueRepository = IssueRepository()
    val proposalRepository = ProposalRepository()
    val pledgeRepository = PledgeRepository()
    val contractorRepository = ContractorRepository()
    val bidRepository = BidRepository()
    val bidVoteRepository = BidVoteRepository()
    val paymentService = MockPaymentService()
    val settlementService = SettlementService(proposalRepository, pledgeRepository, paymentService)
    val biddingService = BiddingService(bidRepository, bidVoteRepository, proposalRepository, pledgeRepository, contractorRepository)

    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
    }

    configureSerialization()
    configureSecurity()
    configureRouting(userRepository, issueRepository, proposalRepository, pledgeRepository, settlementService, contractorRepository, bidRepository, biddingService)

    val scheduler = SettlementScheduler(proposalRepository, settlementService, biddingService)
    scheduler.start(this)
}
