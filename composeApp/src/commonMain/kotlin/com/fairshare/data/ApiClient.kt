package com.fairshare.data

import com.fairshare.shared.model.*
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class DevLoginRequest(val name: String)

@Serializable
private data class DevLoginResponse(val token: String, val userId: String)

object ApiClient {
    private const val BASE_URL = "http://localhost:8080"

    private val client = HttpClient {
        expectSuccess = true
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true; isLenient = true })
        }
    }

    private fun HttpRequestBuilder.withAuth() {
        AuthManager.token.value?.let { bearerAuth(it) }
    }

    suspend fun devLogin(name: String): UserDto {
        val response: DevLoginResponse = client.post("$BASE_URL/auth/dev-login") {
            contentType(ContentType.Application.Json)
            setBody(DevLoginRequest(name))
        }.body()
        val user = UserDto(
            id = response.userId,
            name = name,
            email = "${name.lowercase()}@dev.fairshare",
            provider = "dev",
        )
        AuthManager.login(response.token, user)
        return user
    }

    suspend fun getIssues(offset: Long = 0, limit: Int = 20): List<IssueDto> =
        client.get("$BASE_URL/issues") { parameter("offset", offset); parameter("limit", limit) }.body()

    suspend fun getIssue(id: String): IssueDto =
        client.get("$BASE_URL/issues/$id").body()

    suspend fun createIssue(request: CreateIssueRequest): IssueDto =
        client.post("$BASE_URL/issues") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    suspend fun getProposals(issueId: String): List<ProposalDto> =
        client.get("$BASE_URL/issues/$issueId/proposals").body()

    suspend fun getProposal(id: String): ProposalDto =
        client.get("$BASE_URL/proposals/$id").body()

    suspend fun createProposal(issueId: String, request: CreateProposalRequest): ProposalDto =
        client.post("$BASE_URL/issues/$issueId/proposals") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    suspend fun createPledge(proposalId: String, request: CreatePledgeRequest): PledgeDto =
        client.post("$BASE_URL/proposals/$proposalId/pledges") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    suspend fun getProposalStatus(proposalId: String): ProposalStatusDto =
        client.get("$BASE_URL/proposals/$proposalId/status") { withAuth() }.body()

    suspend fun getMyPledges(): List<PledgeDto> =
        client.get("$BASE_URL/users/me/pledges") { withAuth() }.body()

    suspend fun getMyIssues(): List<IssueDto> =
        client.get("$BASE_URL/users/me/issues") { withAuth() }.body()

    suspend fun getMyProposals(): List<ProposalDto> =
        client.get("$BASE_URL/users/me/proposals") { withAuth() }.body()

    // Contractor API
    suspend fun createContractor(request: CreateContractorRequest): ContractorDto =
        client.post("$BASE_URL/contractors") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    suspend fun getMyContractors(): List<ContractorDto> =
        client.get("$BASE_URL/contractors/me") { withAuth() }.body()

    suspend fun updateContractor(id: String, request: UpdateContractorRequest): ContractorDto =
        client.put("$BASE_URL/contractors/$id") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    // Bidding API
    suspend fun getBids(proposalId: String): List<BidDto> =
        client.get("$BASE_URL/proposals/$proposalId/bids") { withAuth() }.body()

    suspend fun createBid(proposalId: String, request: CreateBidRequest): BidDto =
        client.post("$BASE_URL/proposals/$proposalId/bids") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    suspend fun updateBid(bidId: String, request: UpdateBidRequest): BidDto =
        client.put("$BASE_URL/bids/$bidId") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    suspend fun voteBid(proposalId: String, request: VoteBidRequest): BidVoteDto =
        client.post("$BASE_URL/proposals/$proposalId/vote") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    suspend fun selectBid(proposalId: String, request: SelectBidRequest): BidDto =
        client.post("$BASE_URL/proposals/$proposalId/select-bid") { withAuth(); contentType(ContentType.Application.Json); setBody(request) }.body()

    suspend fun completeProposal(proposalId: String) =
        client.post("$BASE_URL/proposals/$proposalId/complete") { withAuth() }.body<Map<String, String>>()

    suspend fun cancelProposal(proposalId: String) =
        client.post("$BASE_URL/proposals/$proposalId/cancel") { withAuth() }.body<Map<String, String>>()
}
