package com.fairshare

import com.fairshare.db.DatabaseFactory
import com.fairshare.plugins.configureRouting
import com.fairshare.plugins.configureSecurity
import com.fairshare.repository.*
import com.fairshare.service.BiddingService
import com.fairshare.service.MockPaymentService
import com.fairshare.service.SettlementService
import com.fairshare.shared.model.*
import com.fairshare.routes.OAuthLoginRequest
import com.fairshare.routes.TokenResponse
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation as ClientContentNegotiation
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation as ServerContentNegotiation
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import org.junit.Before
import kotlin.test.*

class IntegrationTest {

    @Before
    fun setup() {
        DatabaseFactory.init(
            jdbcUrl = "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
            user = "sa",
            password = "",
            driverClassName = "org.h2.Driver"
        )
    }

    private fun Application.testModule() {
        val userRepository = UserRepository()
        val issueRepository = IssueRepository()
        val proposalRepository = ProposalRepository()
        val pledgeRepository = PledgeRepository()
        val paymentService = MockPaymentService()
        val settlementService = SettlementService(proposalRepository, pledgeRepository, paymentService)

        install(ServerContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            })
        }

        configureSecurity()
        val contractorRepository = ContractorRepository()
        val bidRepository = BidRepository()
        val bidVoteRepository = BidVoteRepository()
        val biddingService = BiddingService(bidRepository, bidVoteRepository, proposalRepository, pledgeRepository, contractorRepository)
        configureRouting(userRepository, issueRepository, proposalRepository, pledgeRepository, settlementService, contractorRepository, bidRepository, biddingService)
    }

    private fun ApplicationTestBuilder.jsonClient() = createClient {
        install(ClientContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            })
        }
    }

    private suspend fun loginUser(
        client: io.ktor.client.HttpClient,
        providerId: String,
        name: String,
        email: String,
    ): TokenResponse {
        val response = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(OAuthLoginRequest(provider = "google", providerId = providerId, name = name, email = email))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        return response.body<TokenResponse>()
    }

    private suspend fun createIssueHelper(
        client: io.ktor.client.HttpClient,
        token: String,
        title: String,
        description: String,
    ): IssueDto {
        val response = client.post("/issues") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(CreateIssueRequest(title = title, description = description))
        }
        assertEquals(HttpStatusCode.Created, response.status)
        return response.body<IssueDto>()
    }

    private suspend fun createProposalHelper(
        client: io.ktor.client.HttpClient,
        token: String,
        issueId: String,
        title: String,
    ): ProposalDto {
        val response = client.post("/issues/$issueId/proposals") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(CreateProposalRequest(title = title, description = "Test proposal", fundingDeadline = "2026-12-31T23:59:59Z"))
        }
        assertEquals(HttpStatusCode.Created, response.status)
        return response.body<ProposalDto>()
    }

    private suspend fun createPledgeHelper(
        client: io.ktor.client.HttpClient,
        token: String,
        proposalId: String,
        budgetCap: Long,
        personalCap: Long,
    ): PledgeDto {
        val response = client.post("/proposals/$proposalId/pledges") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(CreatePledgeRequest(budgetCap = budgetCap, personalCap = personalCap))
        }
        assertEquals(HttpStatusCode.Created, response.status)
        return response.body<PledgeDto>()
    }

    @Test
    fun testFullApiFlow() = testApplication {
        application { testModule() }
        val client = jsonClient()

        // Step 1: Login - Create three users
        val userA = loginUser(client, "user_a_google_id", "Alice", "alice@test.com")
        val userB = loginUser(client, "user_b_google_id", "Bob", "bob@test.com")
        val userC = loginUser(client, "user_c_google_id", "Charlie", "charlie@test.com")

        // Step 2: Create an issue
        val issue = createIssueHelper(client, userA.token, "Community Fund", "Fair allocation")

        // Step 3: Create a proposal
        val proposal = createProposalHelper(client, userA.token, issue.id, "Fair Allocation Proposal")

        // Step 4: Create pledges — "personal caps not binding" scenario
        // All 3 users: budgetCap=30萬, personalCap=20萬
        // Expected: each pays 10萬, total=30萬, IQR mean=30萬 → SUCCESS
        val pledgeA = createPledgeHelper(client, userA.token, proposal.id, 30_000_000L, 20_000_000L)
        val pledgeB = createPledgeHelper(client, userB.token, proposal.id, 30_000_000L, 20_000_000L)
        val pledgeC = createPledgeHelper(client, userC.token, proposal.id, 30_000_000L, 20_000_000L)

        // Step 5: Settle
        val settleResponse = client.post("/proposals/${proposal.id}/settle") {
            header(HttpHeaders.Authorization, "Bearer ${userA.token}")
        }
        assertEquals(HttpStatusCode.OK, settleResponse.status)
        val result = settleResponse.body<SettlementResultDto>()

        // Step 6: Verify EXECUTING (PLATFORM_MANAGED default → EXECUTING on success)
        assertEquals(proposal.id, result.proposalId)
        assertEquals(ProposalStatus.EXECUTING, result.status)
        assertEquals(30_000_000L, result.totalRaised)
        assertEquals(3, result.pledgeResults.size)

        val resultA = result.pledgeResults.find { it.pledgeId == pledgeA.id }!!
        val resultB = result.pledgeResults.find { it.pledgeId == pledgeB.id }!!
        val resultC = result.pledgeResults.find { it.pledgeId == pledgeC.id }!!

        assertEquals(10_000_000L, resultA.actualAmount)
        assertEquals(10_000_000L, resultB.actualAmount)
        assertEquals(10_000_000L, resultC.actualAmount)

        // Verify proposal status in DB
        val finalProposal = client.get("/proposals/${proposal.id}").body<ProposalDto>()
        assertEquals(ProposalStatus.EXECUTING, finalProposal.status)
        assertEquals(30_000_000L, finalProposal.totalRaised)
    }

    @Test
    fun testDesignDocFailedThreshold() = testApplication {
        application { testModule() }
        val client = jsonClient()

        val userA = loginUser(client, "dd_user_a", "DD A", "dda@test.com")
        val userB = loginUser(client, "dd_user_b", "DD B", "ddb@test.com")
        val userC = loginUser(client, "dd_user_c", "DD C", "ddc@test.com")

        val issue = createIssueHelper(client, userA.token, "Design Doc Test", "Testing design doc example")
        val proposal = createProposalHelper(client, userA.token, issue.id, "Design Doc Proposal")

        // 甲: budgetCap=30萬, personalCap=8萬
        createPledgeHelper(client, userA.token, proposal.id, 30_000_000L, 8_000_000L)
        // 乙: budgetCap=60萬, personalCap=15萬
        createPledgeHelper(client, userB.token, proposal.id, 60_000_000L, 15_000_000L)
        // 丙: budgetCap=90萬, personalCap=25萬
        createPledgeHelper(client, userC.token, proposal.id, 90_000_000L, 25_000_000L)

        // Settle — should FAIL: totalRaised=48萬 < IQR mean=60萬
        val settleResponse = client.post("/proposals/${proposal.id}/settle") {
            header(HttpHeaders.Authorization, "Bearer ${userA.token}")
        }
        assertEquals(HttpStatusCode.OK, settleResponse.status)
        val result = settleResponse.body<SettlementResultDto>()

        assertEquals(ProposalStatus.FUNDING_FAILED, result.status)
        assertEquals(0L, result.totalRaised)

        val finalProposal = client.get("/proposals/${proposal.id}").body<ProposalDto>()
        assertEquals(ProposalStatus.FUNDING_FAILED, finalProposal.status)
    }

    @Test
    fun testAuthenticationRequired() = testApplication {
        application { testModule() }
        val client = jsonClient()

        // Try to create issue without auth
        val unauthorized = client.post("/issues") {
            contentType(ContentType.Application.Json)
            setBody(CreateIssueRequest(title = "Unauthorized", description = "Should fail"))
        }
        assertEquals(HttpStatusCode.Unauthorized, unauthorized.status)

        // Login then create issue
        val user = loginUser(client, "auth_test_user", "Auth Test", "auth@test.com")
        val authorized = client.post("/issues") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer ${user.token}")
            setBody(CreateIssueRequest(title = "Authorized", description = "Should succeed"))
        }
        assertEquals(HttpStatusCode.Created, authorized.status)
    }

    @Test
    fun testPledgeUpdateFlow() = testApplication {
        application { testModule() }
        val client = jsonClient()

        val user = loginUser(client, "pledge_update_user", "Update Test", "update@test.com")
        val issue = createIssueHelper(client, user.token, "Update Test Issue", "Testing pledge update")
        val proposal = createProposalHelper(client, user.token, issue.id, "Update Test Proposal")

        // Create pledge
        val pledge = createPledgeHelper(client, user.token, proposal.id, 100_000L, 150_000L)

        // Update pledge
        val updateResponse = client.put("/proposals/${proposal.id}/pledges/${pledge.id}") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer ${user.token}")
            setBody(UpdatePledgeRequest(budgetCap = 120_000L, personalCap = 180_000L))
        }
        assertEquals(HttpStatusCode.OK, updateResponse.status)

        // Duplicate pledge should fail
        val duplicateResponse = client.post("/proposals/${proposal.id}/pledges") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer ${user.token}")
            setBody(CreatePledgeRequest(budgetCap = 200_000L, personalCap = 250_000L))
        }
        assertEquals(HttpStatusCode.Conflict, duplicateResponse.status)
    }
}
