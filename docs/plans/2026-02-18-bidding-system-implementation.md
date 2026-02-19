# Bidding System Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Add a contracting/bidding mechanism so funded proposals can be executed by professional contractors through structured bidding with pledger voting.

**Architecture:** Extend existing Proposal lifecycle with new states (BIDDING, EXECUTING, COMPLETED, CANCELLED). Add three new entities: Contractor (bidder identity), Bid (execution plan + quote), BidVote (pledger votes). Extend scheduler to handle bidding/voting deadlines. Add new screens for contractor registration, bid submission, and voting.

**Tech Stack:** Kotlin, Ktor Server, Exposed ORM, PostgreSQL, Compose Desktop (Material3), kotlinx-serialization

**Design doc:** `docs/plans/2026-02-18-bidding-system-design.md`

---

### ⚠️ 進度與命名更新（2026-02-19）

**已完成的 Tasks**（via OpenSpec change `proposal-execution-type`）：
- [x] Task 1（ProposalStatus enum）
- [x] Task 2（ExecutionType, ContractorType, DTOs）
- [x] Task 3（API request DTOs）
- [x] Task 4（DB tables）
- [x] Task 8（ProposalRepository 部分擴展）
- [x] Task 12（ProposalRoutes executionType）
- [x] Task 13（SettlementService 狀態轉換）
- [x] Task 18（CreateProposalDialog + proposal card）

**實作時的命名變更**（以下 code samples 尚未更新，以實際程式碼為準）：

| 文件中 | 實際程式碼 |
|--------|-----------|
| `SUCCESS` | `FUNDED` |
| `FAILED` | `FUNDING_FAILED` |
| `deadline` | `fundingDeadline` |
| `ORGANIZATION` | `TEAM` |
| Contractor: `ownerId`, `name` | `userId`, `displayName` |
| Bid: `plan`, `price` | `description`, `amount` |
| BidVote: `voterId` | `userId` |
| BidStatus 無 WITHDRAWN | 有 `WITHDRAWN` |
| BidDto 有 contractorName 等 | BidDto 僅 voteCount，無嵌入 contractor 欄位 |

**剩餘 Tasks**: 5-7, 9-11, 14-17, 19-24（將以 OpenSpec changes 推進）

---

## Task 1: Extend ProposalStatus Enum (shared)

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/fairshare/shared/model/ProposalStatus.kt`

**Step 1: Update enum values**

```kotlin
@Serializable
enum class ProposalStatus {
    FUNDING,
    SUCCESS,
    BIDDING,
    EXECUTING,
    COMPLETED,
    FAILED,
    CANCELLED
}
```

**Step 2: Verify project compiles**

Run: `./gradlew :shared:build`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add shared/src/commonMain/kotlin/com/fairshare/shared/model/ProposalStatus.kt
git commit -m "feat: extend ProposalStatus with BIDDING, EXECUTING, COMPLETED, CANCELLED"
```

---

## Task 2: Add ExecutionType Enum and Contractor/Bid/BidVote DTOs (shared)

**Files:**
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/ExecutionType.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/ContractorType.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/Contractor.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/Bid.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/BidVote.kt`
- Modify: `shared/src/commonMain/kotlin/com/fairshare/shared/model/Proposal.kt`

**Step 1: Create ExecutionType enum**

```kotlin
// ExecutionType.kt
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExecutionType {
    PLATFORM_MANAGED,
    OPEN_BID
}
```

**Step 2: Create ContractorType enum**

```kotlin
// ContractorType.kt
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class ContractorType {
    INDIVIDUAL,
    ORGANIZATION
}
```

**Step 3: Create ContractorDto**

```kotlin
// Contractor.kt
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class ContractorDto(
    val id: String,
    val ownerId: String,
    val type: ContractorType,
    val name: String,
    val description: String,
    val createdAt: String,
)
```

**Step 4: Create BidStatus enum and BidDto**

```kotlin
// Bid.kt
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class BidStatus {
    PENDING,
    SELECTED,
    REJECTED
}

@Serializable
data class BidDto(
    val id: String,
    val proposalId: String,
    val contractorId: String,
    val plan: String,
    val price: Long,
    val status: BidStatus,
    val createdAt: String,
    val contractorName: String? = null,
    val contractorType: ContractorType? = null,
    val contractorDescription: String? = null,
    val voteCount: Int = 0,
)
```

**Step 5: Create BidVoteDto**

```kotlin
// BidVote.kt
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class BidVoteDto(
    val id: String,
    val bidId: String,
    val voterId: String,
    val createdAt: String,
)
```

**Step 6: Extend ProposalDto with new fields**

Add to `ProposalDto`:

```kotlin
@Serializable
data class ProposalDto(
    val id: String,
    val issueId: String,
    val title: String,
    val description: String,
    val deadline: String,
    val creatorId: String,
    val status: ProposalStatus,
    val totalRaised: Long? = null,
    val createdAt: String,
    val supporterCount: Int = 0,
    val executionType: ExecutionType = ExecutionType.PLATFORM_MANAGED,
    val biddingDeadline: String? = null,
    val votingDeadline: String? = null,
)
```

Note: defaults ensure backward compatibility with existing code.

**Step 7: Verify project compiles**

Run: `./gradlew :shared:build`
Expected: BUILD SUCCESSFUL

**Step 8: Commit**

```bash
git add shared/src/commonMain/kotlin/com/fairshare/shared/model/
git commit -m "feat: add ExecutionType, ContractorType enums and Contractor/Bid/BidVote DTOs"
```

---

## Task 3: Add API Request DTOs (shared)

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/fairshare/shared/model/ApiRequests.kt`

**Step 1: Add new request/response DTOs**

Append to `ApiRequests.kt`:

```kotlin
@Serializable
data class CreateContractorRequest(
    val type: ContractorType,
    val name: String,
    val description: String,
)

@Serializable
data class UpdateContractorRequest(
    val name: String,
    val description: String,
)

@Serializable
data class CreateBidRequest(
    val contractorId: String,
    val plan: String,
    val price: Long,
)

@Serializable
data class UpdateBidRequest(
    val plan: String,
    val price: Long,
)

@Serializable
data class VoteBidRequest(
    val bidId: String,
)

@Serializable
data class SelectBidRequest(
    val bidId: String,
)

@Serializable
data class BiddingResultDto(
    val proposalId: String,
    val selectedBidId: String?,
    val bids: List<BidDto>,
)
```

**Step 2: Extend CreateProposalRequest**

Update existing `CreateProposalRequest`:

```kotlin
@Serializable
data class CreateProposalRequest(
    val title: String,
    val description: String,
    val deadline: String,
    val executionType: ExecutionType = ExecutionType.PLATFORM_MANAGED,
    val biddingDeadline: String? = null,
    val votingDeadline: String? = null,
)
```

**Step 3: Verify project compiles**

Run: `./gradlew :shared:build`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add shared/src/commonMain/kotlin/com/fairshare/shared/model/ApiRequests.kt
git commit -m "feat: add request DTOs for contractor, bid, vote APIs"
```

---

## Task 4: Add Database Tables (server)

**Files:**
- Modify: `server/src/main/kotlin/com/fairshare/db/Tables.kt`
- Modify: `server/src/main/kotlin/com/fairshare/db/DatabaseFactory.kt`

**Step 1: Add new tables to Tables.kt**

Add Contractors, Bids, BidVotes tables and extend Proposals:

```kotlin
object Proposals : Table("proposals") {
    val id = uuid("id")
    val issueId = uuid("issue_id").references(Issues.id)
    val title = varchar("title", 500)
    val description = text("description")
    val deadline = timestamp("deadline")
    val creatorId = uuid("creator_id").references(Users.id)
    val status = varchar("status", 20)
    val totalRaised = long("total_raised").nullable()
    val createdAt = timestamp("created_at")
    // New fields
    val executionType = varchar("execution_type", 20).default("PLATFORM_MANAGED")
    val biddingDeadline = timestamp("bidding_deadline").nullable()
    val votingDeadline = timestamp("voting_deadline").nullable()

    override val primaryKey = PrimaryKey(id)
}

object Contractors : Table("contractors") {
    val id = uuid("id")
    val ownerId = uuid("owner_id").references(Users.id)
    val type = varchar("type", 20)        // INDIVIDUAL / ORGANIZATION
    val name = varchar("name", 255)
    val description = text("description")
    val createdAt = timestamp("created_at")

    override val primaryKey = PrimaryKey(id)
}

object Bids : Table("bids") {
    val id = uuid("id")
    val proposalId = uuid("proposal_id").references(Proposals.id)
    val contractorId = uuid("contractor_id").references(Contractors.id)
    val plan = text("plan")
    val price = long("price")
    val status = varchar("status", 20)    // PENDING / SELECTED / REJECTED
    val createdAt = timestamp("created_at")

    override val primaryKey = PrimaryKey(id)

    init {
        uniqueIndex(proposalId, contractorId)
    }
}

object BidVotes : Table("bid_votes") {
    val id = uuid("id")
    val bidId = uuid("bid_id").references(Bids.id)
    val voterId = uuid("voter_id").references(Users.id)
    val createdAt = timestamp("created_at")

    override val primaryKey = PrimaryKey(id)
}
```

**Step 2: Register new tables in DatabaseFactory.kt**

Find the `SchemaUtils.create(...)` call and add the new tables:

```kotlin
SchemaUtils.create(Users, Issues, Proposals, Pledges, Contractors, Bids, BidVotes)
```

**Step 3: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/db/Tables.kt
git add server/src/main/kotlin/com/fairshare/db/DatabaseFactory.kt
git commit -m "feat: add Contractors, Bids, BidVotes tables and extend Proposals"
```

---

## Task 5: ContractorRepository (server)

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/repository/ContractorRepository.kt`

**Step 1: Implement repository**

```kotlin
package com.fairshare.repository

import com.fairshare.db.Contractors
import com.fairshare.shared.model.ContractorDto
import com.fairshare.shared.model.ContractorType
import kotlinx.datetime.Clock
import kotlinx.datetime.toJavaInstant
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class ContractorRepository {

    private fun ResultRow.toContractorDto() = ContractorDto(
        id = this[Contractors.id].toString(),
        ownerId = this[Contractors.ownerId].toString(),
        type = ContractorType.valueOf(this[Contractors.type]),
        name = this[Contractors.name],
        description = this[Contractors.description],
        createdAt = this[Contractors.createdAt].toString(),
    )

    fun findById(id: UUID): ContractorDto? = transaction {
        Contractors.selectAll().where { Contractors.id eq id }
            .singleOrNull()?.toContractorDto()
    }

    fun findByOwner(ownerId: UUID): List<ContractorDto> = transaction {
        Contractors.selectAll().where { Contractors.ownerId eq ownerId }
            .orderBy(Contractors.createdAt, SortOrder.DESC)
            .map { it.toContractorDto() }
    }

    fun create(ownerId: UUID, type: ContractorType, name: String, description: String): ContractorDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now().toJavaInstant()
        Contractors.insert {
            it[Contractors.id] = newId
            it[Contractors.ownerId] = ownerId
            it[Contractors.type] = type.name
            it[Contractors.name] = name
            it[Contractors.description] = description
            it[Contractors.createdAt] = now
        }
        findById(newId)!!
    }

    fun update(id: UUID, name: String, description: String): Boolean = transaction {
        Contractors.update({ Contractors.id eq id }) {
            it[Contractors.name] = name
            it[Contractors.description] = description
        } > 0
    }
}
```

**Step 2: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/repository/ContractorRepository.kt
git commit -m "feat: add ContractorRepository"
```

---

## Task 6: BidRepository (server)

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/repository/BidRepository.kt`

**Step 1: Implement repository**

```kotlin
package com.fairshare.repository

import com.fairshare.db.Bids
import com.fairshare.db.BidVotes
import com.fairshare.db.Contractors
import com.fairshare.shared.model.BidDto
import com.fairshare.shared.model.BidStatus
import com.fairshare.shared.model.ContractorType
import kotlinx.datetime.Clock
import kotlinx.datetime.toJavaInstant
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class BidRepository {

    private fun ResultRow.toBidDto(voteCount: Int = 0) = BidDto(
        id = this[Bids.id].toString(),
        proposalId = this[Bids.proposalId].toString(),
        contractorId = this[Bids.contractorId].toString(),
        plan = this[Bids.plan],
        price = this[Bids.price],
        status = BidStatus.valueOf(this[Bids.status]),
        createdAt = this[Bids.createdAt].toString(),
        contractorName = this.getOrNull(Contractors.name),
        contractorType = this.getOrNull(Contractors.type)?.let { ContractorType.valueOf(it) },
        contractorDescription = this.getOrNull(Contractors.description),
        voteCount = voteCount,
    )

    fun findByProposal(proposalId: UUID): List<BidDto> = transaction {
        val voteCountExpr = BidVotes.id.count()
        (Bids innerJoin Contractors)
            .leftJoin(BidVotes)
            .select(
                Bids.columns + Contractors.name + Contractors.type + Contractors.description + voteCountExpr
            )
            .where { Bids.proposalId eq proposalId }
            .groupBy(*Bids.columns.toTypedArray(), Contractors.name, Contractors.type, Contractors.description)
            .orderBy(voteCountExpr, SortOrder.DESC)
            .map { it.toBidDto(voteCount = it[voteCountExpr].toInt()) }
    }

    fun findById(id: UUID): BidDto? = transaction {
        (Bids innerJoin Contractors)
            .selectAll()
            .where { Bids.id eq id }
            .singleOrNull()?.toBidDto()
    }

    fun findByContractorAndProposal(contractorId: UUID, proposalId: UUID): BidDto? = transaction {
        (Bids innerJoin Contractors)
            .selectAll()
            .where { (Bids.contractorId eq contractorId) and (Bids.proposalId eq proposalId) }
            .singleOrNull()?.toBidDto()
    }

    fun create(proposalId: UUID, contractorId: UUID, plan: String, price: Long): BidDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now().toJavaInstant()
        Bids.insert {
            it[Bids.id] = newId
            it[Bids.proposalId] = proposalId
            it[Bids.contractorId] = contractorId
            it[Bids.plan] = plan
            it[Bids.price] = price
            it[Bids.status] = BidStatus.PENDING.name
            it[Bids.createdAt] = now
        }
        findById(newId)!!
    }

    fun update(id: UUID, plan: String, price: Long): Boolean = transaction {
        Bids.update({ Bids.id eq id }) {
            it[Bids.plan] = plan
            it[Bids.price] = price
        } > 0
    }

    fun updateStatus(id: UUID, status: BidStatus): Boolean = transaction {
        Bids.update({ Bids.id eq id }) {
            it[Bids.status] = status.name
        } > 0
    }

    fun rejectAllExcept(proposalId: UUID, selectedBidId: UUID) = transaction {
        Bids.update({ (Bids.proposalId eq proposalId) and (Bids.id neq selectedBidId) }) {
            it[Bids.status] = BidStatus.REJECTED.name
        }
    }
}
```

**Step 2: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/repository/BidRepository.kt
git commit -m "feat: add BidRepository"
```

---

## Task 7: BidVoteRepository (server)

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/repository/BidVoteRepository.kt`

**Step 1: Implement repository**

```kotlin
package com.fairshare.repository

import com.fairshare.db.BidVotes
import com.fairshare.db.Bids
import com.fairshare.shared.model.BidVoteDto
import kotlinx.datetime.Clock
import kotlinx.datetime.toJavaInstant
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class BidVoteRepository {

    private fun ResultRow.toBidVoteDto() = BidVoteDto(
        id = this[BidVotes.id].toString(),
        bidId = this[BidVotes.bidId].toString(),
        voterId = this[BidVotes.voterId].toString(),
        createdAt = this[BidVotes.createdAt].toString(),
    )

    fun findByVoterAndProposal(voterId: UUID, proposalId: UUID): BidVoteDto? = transaction {
        (BidVotes innerJoin Bids)
            .select(BidVotes.columns)
            .where { (BidVotes.voterId eq voterId) and (Bids.proposalId eq proposalId) }
            .singleOrNull()?.toBidVoteDto()
    }

    fun create(bidId: UUID, voterId: UUID): BidVoteDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now().toJavaInstant()
        BidVotes.insert {
            it[BidVotes.id] = newId
            it[BidVotes.bidId] = bidId
            it[BidVotes.voterId] = voterId
            it[BidVotes.createdAt] = now
        }
        BidVotes.selectAll().where { BidVotes.id eq newId }
            .single().toBidVoteDto()
    }

    fun deleteByVoterAndProposal(voterId: UUID, proposalId: UUID): Boolean = transaction {
        val voteIds = (BidVotes innerJoin Bids)
            .select(BidVotes.id)
            .where { (BidVotes.voterId eq voterId) and (Bids.proposalId eq proposalId) }
            .map { it[BidVotes.id] }

        if (voteIds.isNotEmpty()) {
            BidVotes.deleteWhere { BidVotes.id inList voteIds } > 0
        } else {
            false
        }
    }
}
```

**Step 2: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/repository/BidVoteRepository.kt
git commit -m "feat: add BidVoteRepository"
```

---

## Task 8: Extend ProposalRepository (server)

**Files:**
- Modify: `server/src/main/kotlin/com/fairshare/repository/ProposalRepository.kt`

**Step 1: Update toProposalDto() to include new fields**

In the `toProposalDto()` extension function, add:

```kotlin
executionType = ExecutionType.valueOf(this[Proposals.executionType]),
biddingDeadline = this[Proposals.biddingDeadline]?.toString(),
votingDeadline = this[Proposals.votingDeadline]?.toString(),
```

**Step 2: Update create() to accept new parameters**

```kotlin
fun create(
    issueId: UUID,
    title: String,
    description: String,
    deadline: Instant,
    creatorId: UUID,
    executionType: ExecutionType = ExecutionType.PLATFORM_MANAGED,
    biddingDeadline: Instant? = null,
    votingDeadline: Instant? = null,
): ProposalDto = transaction {
    val newId = UUID.randomUUID()
    val now = Clock.System.now().toJavaInstant()
    Proposals.insert {
        it[Proposals.id] = newId
        it[Proposals.issueId] = issueId
        it[Proposals.title] = title
        it[Proposals.description] = description
        it[Proposals.deadline] = deadline.toJavaInstant()
        it[Proposals.creatorId] = creatorId
        it[Proposals.status] = ProposalStatus.FUNDING.name
        it[Proposals.totalRaised] = null
        it[Proposals.createdAt] = now
        it[Proposals.executionType] = executionType.name
        it[Proposals.biddingDeadline] = biddingDeadline?.toJavaInstant()
        it[Proposals.votingDeadline] = votingDeadline?.toJavaInstant()
    }
    findById(newId)!!
}
```

**Step 3: Add new query methods**

```kotlin
fun findExpiredBidding(): List<ProposalDto> = transaction {
    val now = Clock.System.now().toJavaInstant()
    Proposals.selectAll().where {
        (Proposals.status eq ProposalStatus.BIDDING.name) and
        (Proposals.votingDeadline lessEq now)
    }.map { it.toProposalDto() }
}

fun findBiddingPastBiddingDeadline(): List<ProposalDto> = transaction {
    val now = Clock.System.now().toJavaInstant()
    Proposals.selectAll().where {
        (Proposals.status eq ProposalStatus.BIDDING.name) and
        (Proposals.biddingDeadline lessEq now) and
        (Proposals.votingDeadline greater now)
    }.map { it.toProposalDto() }
}
```

**Step 4: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/repository/ProposalRepository.kt
git commit -m "feat: extend ProposalRepository for bidding fields and queries"
```

---

## Task 9: BiddingService (server)

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/service/BiddingService.kt`

**Step 1: Implement service**

```kotlin
package com.fairshare.service

import com.fairshare.repository.*
import com.fairshare.shared.model.*
import java.util.*

class BiddingService(
    private val proposalRepository: ProposalRepository,
    private val bidRepository: BidRepository,
    private val bidVoteRepository: BidVoteRepository,
    private val pledgeRepository: PledgeRepository,
    private val contractorRepository: ContractorRepository,
) {

    fun submitBid(proposalId: UUID, contractorId: UUID, plan: String, price: Long, userId: UUID): BidDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in BIDDING status" }
        require(proposal.executionType == ExecutionType.OPEN_BID) { "Proposal is not OPEN_BID" }
        require(price <= (proposal.totalRaised ?: 0)) { "Price exceeds total raised" }
        require(proposal.creatorId != userId.toString()) { "Proposer cannot bid on own proposal" }

        val contractor = contractorRepository.findById(contractorId)
            ?: throw IllegalArgumentException("Contractor not found")
        require(contractor.ownerId == userId.toString()) { "Contractor does not belong to user" }

        val existing = bidRepository.findByContractorAndProposal(contractorId, proposalId)
        require(existing == null) { "Contractor already has a bid for this proposal" }

        return bidRepository.create(proposalId, contractorId, plan, price)
    }

    fun updateBid(bidId: UUID, plan: String, price: Long, userId: UUID): Boolean {
        val bid = bidRepository.findById(bidId)
            ?: throw IllegalArgumentException("Bid not found")
        val proposal = proposalRepository.findById(UUID.fromString(bid.proposalId))
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in BIDDING status" }
        require(price <= (proposal.totalRaised ?: 0)) { "Price exceeds total raised" }

        val contractor = contractorRepository.findById(UUID.fromString(bid.contractorId))
            ?: throw IllegalArgumentException("Contractor not found")
        require(contractor.ownerId == userId.toString()) { "Not the owner of this bid" }

        return bidRepository.update(bidId, plan, price)
    }

    fun vote(proposalId: UUID, bidId: UUID, voterId: UUID): BidVoteDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in BIDDING status" }

        val bid = bidRepository.findById(bidId)
            ?: throw IllegalArgumentException("Bid not found")
        require(bid.proposalId == proposalId.toString()) { "Bid does not belong to this proposal" }

        val pledge = pledgeRepository.findByUserAndProposal(voterId, proposalId)
            ?: throw IllegalArgumentException("Only pledgers can vote")

        // Remove existing vote (allow changing vote)
        bidVoteRepository.deleteByVoterAndProposal(voterId, proposalId)

        return bidVoteRepository.create(bidId, voterId)
    }

    fun selectBid(proposalId: UUID, bidId: UUID, userId: UUID): BidDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in BIDDING status" }
        require(proposal.creatorId == userId.toString()) { "Only proposer can select bid" }

        val bid = bidRepository.findById(bidId)
            ?: throw IllegalArgumentException("Bid not found")
        require(bid.proposalId == proposalId.toString()) { "Bid does not belong to this proposal" }

        bidRepository.updateStatus(bidId, BidStatus.SELECTED)
        bidRepository.rejectAllExcept(proposalId, bidId)
        proposalRepository.updateStatus(proposalId, ProposalStatus.EXECUTING, proposal.totalRaised)

        return bidRepository.findById(bidId)!!
    }

    fun tallyVotes(proposalId: UUID): BiddingResultDto {
        val bids = bidRepository.findByProposal(proposalId)
        if (bids.isEmpty()) {
            return BiddingResultDto(proposalId.toString(), null, bids)
        }

        val maxVotes = bids.maxOf { it.voteCount }
        if (maxVotes == 0) {
            return BiddingResultDto(proposalId.toString(), null, bids)
        }

        val topBids = bids.filter { it.voteCount == maxVotes }

        return if (topBids.size == 1) {
            // Clear winner
            val winnerId = UUID.fromString(topBids.first().id)
            bidRepository.updateStatus(winnerId, BidStatus.SELECTED)
            bidRepository.rejectAllExcept(proposalId, winnerId)
            proposalRepository.updateStatus(proposalId, ProposalStatus.EXECUTING, null)
            BiddingResultDto(proposalId.toString(), topBids.first().id, bidRepository.findByProposal(proposalId))
        } else {
            // Tie — proposer needs to choose
            BiddingResultDto(proposalId.toString(), null, bids)
        }
    }

    fun completeProposal(proposalId: UUID, userId: UUID) {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.EXECUTING) { "Proposal is not in EXECUTING status" }
        require(proposal.creatorId == userId.toString()) { "Only proposer can mark as complete" }

        proposalRepository.updateStatus(proposalId, ProposalStatus.COMPLETED, proposal.totalRaised)
    }

    fun cancelProposal(proposalId: UUID, userId: UUID) {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.creatorId == userId.toString()) { "Only proposer can cancel" }

        proposalRepository.updateStatus(proposalId, ProposalStatus.CANCELLED, null)
    }
}
```

**Step 2: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/service/BiddingService.kt
git commit -m "feat: add BiddingService with bid/vote/tally/select/complete logic"
```

---

## Task 10: ContractorRoutes (server)

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/routes/ContractorRoutes.kt`

**Step 1: Implement routes**

```kotlin
package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.ContractorRepository
import com.fairshare.shared.model.CreateContractorRequest
import com.fairshare.shared.model.UpdateContractorRequest
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.contractorRoutes(contractorRepository: ContractorRepository) {

    authenticate("auth-jwt") {
        route("/contractors") {
            post {
                val userId = call.principal<JWTPrincipal>()!!.userId()
                val request = call.receive<CreateContractorRequest>()
                val contractor = contractorRepository.create(
                    ownerId = userId,
                    type = request.type,
                    name = request.name,
                    description = request.description,
                )
                call.respond(HttpStatusCode.Created, contractor)
            }

            get("/me") {
                val userId = call.principal<JWTPrincipal>()!!.userId()
                val contractors = contractorRepository.findByOwner(userId)
                call.respond(contractors)
            }
        }

        route("/contractors/{id}") {
            get {
                val id = UUID.fromString(call.parameters["id"])
                val contractor = contractorRepository.findById(id)
                    ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Contractor not found"))
                call.respond(contractor)
            }

            put {
                val id = UUID.fromString(call.parameters["id"])
                val userId = call.principal<JWTPrincipal>()!!.userId()
                val contractor = contractorRepository.findById(id)
                    ?: return@put call.respond(HttpStatusCode.NotFound, mapOf("error" to "Contractor not found"))
                if (contractor.ownerId != userId.toString()) {
                    return@put call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not owner"))
                }
                val request = call.receive<UpdateContractorRequest>()
                contractorRepository.update(id, request.name, request.description)
                val updated = contractorRepository.findById(id)!!
                call.respond(updated)
            }
        }
    }
}
```

**Step 2: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/routes/ContractorRoutes.kt
git commit -m "feat: add ContractorRoutes (CRUD)"
```

---

## Task 11: BidRoutes (server)

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/routes/BidRoutes.kt`

**Step 1: Implement routes**

```kotlin
package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.BidRepository
import com.fairshare.service.BiddingService
import com.fairshare.shared.model.CreateBidRequest
import com.fairshare.shared.model.SelectBidRequest
import com.fairshare.shared.model.UpdateBidRequest
import com.fairshare.shared.model.VoteBidRequest
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.bidRoutes(bidRepository: BidRepository, biddingService: BiddingService) {

    authenticate("auth-jwt") {

        // List bids for a proposal
        get("/proposals/{proposalId}/bids") {
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val bids = bidRepository.findByProposal(proposalId)
            call.respond(bids)
        }

        // Submit a bid
        post("/proposals/{proposalId}/bids") {
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val userId = call.principal<JWTPrincipal>()!!.userId()
            val request = call.receive<CreateBidRequest>()
            try {
                val bid = biddingService.submitBid(
                    proposalId, UUID.fromString(request.contractorId),
                    request.plan, request.price, userId
                )
                call.respond(HttpStatusCode.Created, bid)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid request")))
            }
        }

        // Update a bid
        put("/bids/{bidId}") {
            val bidId = UUID.fromString(call.parameters["bidId"])
            val userId = call.principal<JWTPrincipal>()!!.userId()
            val request = call.receive<UpdateBidRequest>()
            try {
                biddingService.updateBid(bidId, request.plan, request.price, userId)
                val updated = bidRepository.findById(bidId)!!
                call.respond(updated)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid request")))
            }
        }

        // Vote for a bid
        post("/proposals/{proposalId}/vote") {
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val userId = call.principal<JWTPrincipal>()!!.userId()
            val request = call.receive<VoteBidRequest>()
            try {
                val vote = biddingService.vote(proposalId, UUID.fromString(request.bidId), userId)
                call.respond(HttpStatusCode.Created, vote)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid request")))
            }
        }

        // Proposer selects bid (tie-breaking)
        post("/proposals/{proposalId}/select-bid") {
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val userId = call.principal<JWTPrincipal>()!!.userId()
            val request = call.receive<SelectBidRequest>()
            try {
                val bid = biddingService.selectBid(proposalId, UUID.fromString(request.bidId), userId)
                call.respond(bid)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid request")))
            }
        }

        // Mark proposal as completed
        post("/proposals/{proposalId}/complete") {
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val userId = call.principal<JWTPrincipal>()!!.userId()
            try {
                biddingService.completeProposal(proposalId, userId)
                call.respond(mapOf("status" to "COMPLETED"))
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid request")))
            }
        }

        // Cancel proposal
        post("/proposals/{proposalId}/cancel") {
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val userId = call.principal<JWTPrincipal>()!!.userId()
            try {
                biddingService.cancelProposal(proposalId, userId)
                call.respond(mapOf("status" to "CANCELLED"))
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid request")))
            }
        }
    }
}
```

**Step 2: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/routes/BidRoutes.kt
git commit -m "feat: add BidRoutes (submit, update, vote, select, complete, cancel)"
```

---

## Task 12: Extend ProposalRoutes for executionType (server)

**Files:**
- Modify: `server/src/main/kotlin/com/fairshare/routes/ProposalRoutes.kt`

**Step 1: Update create proposal handler**

In the `POST /issues/{issueId}/proposals` handler, update to parse and pass new fields:

```kotlin
post {
    val issueId = UUID.fromString(call.parameters["issueId"])
    val userId = call.principal<JWTPrincipal>()!!.userId()
    val request = call.receive<CreateProposalRequest>()
    val deadline = Instant.parse(request.deadline)

    val biddingDeadline = request.biddingDeadline?.let { Instant.parse(it) }
    val votingDeadline = request.votingDeadline?.let { Instant.parse(it) }

    if (request.executionType == ExecutionType.OPEN_BID) {
        requireNotNull(biddingDeadline) { "biddingDeadline required for OPEN_BID" }
        requireNotNull(votingDeadline) { "votingDeadline required for OPEN_BID" }
        require(biddingDeadline > deadline) { "biddingDeadline must be after deadline" }
        require(votingDeadline > biddingDeadline) { "votingDeadline must be after biddingDeadline" }
    }

    val proposal = proposalRepository.create(
        issueId = issueId,
        title = request.title,
        description = request.description,
        deadline = deadline,
        creatorId = userId,
        executionType = request.executionType,
        biddingDeadline = biddingDeadline,
        votingDeadline = votingDeadline,
    )
    call.respond(HttpStatusCode.Created, proposal)
}
```

**Step 2: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/routes/ProposalRoutes.kt
git commit -m "feat: extend create-proposal to accept executionType and bidding/voting deadlines"
```

---

## Task 13: Extend SettlementService for post-settlement transitions (server)

**Files:**
- Modify: `server/src/main/kotlin/com/fairshare/service/SettlementService.kt`

**Step 1: Update settleProposal to handle post-settlement state transitions**

After settlement succeeds, check `executionType`:

```kotlin
// After determining success:
if (success) {
    val executionType = ExecutionType.valueOf(proposal.executionType?.let { it } ?: "PLATFORM_MANAGED")
    val newStatus = when (executionType) {
        ExecutionType.PLATFORM_MANAGED -> ProposalStatus.EXECUTING
        ExecutionType.OPEN_BID -> ProposalStatus.BIDDING
    }
    proposalRepository.updateStatus(proposalId, newStatus, totalRaised)
} else {
    proposalRepository.updateStatus(proposalId, ProposalStatus.FAILED, 0)
}
```

Note: This replaces the existing logic that sets status to `SUCCESS`. `SUCCESS` is now a transient state — settlement goes directly to `BIDDING` or `EXECUTING`.

**Step 2: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/service/SettlementService.kt
git commit -m "feat: settlement transitions to BIDDING or EXECUTING based on executionType"
```

---

## Task 14: Extend SettlementScheduler for voting deadline (server)

**Files:**
- Modify: `server/src/main/kotlin/com/fairshare/scheduler/SettlementScheduler.kt`

**Step 1: Add voting deadline processing**

In the scheduler loop, after processing expired FUNDING proposals, add:

```kotlin
// Process expired voting deadlines
val expiredBidding = proposalRepository.findExpiredBidding()
for (proposal in expiredBidding) {
    try {
        val result = biddingService.tallyVotes(UUID.fromString(proposal.id))
        if (result.selectedBidId != null) {
            logger.info("Proposal ${proposal.id}: bid ${result.selectedBidId} selected")
        } else {
            logger.info("Proposal ${proposal.id}: no clear winner, awaiting proposer decision")
        }
    } catch (e: Exception) {
        logger.error("Failed to tally votes for proposal ${proposal.id}: ${e.message}")
    }
}
```

**Step 2: Update constructor to accept BiddingService**

```kotlin
class SettlementScheduler(
    private val proposalRepository: ProposalRepository,
    private val settlementService: SettlementService,
    private val biddingService: BiddingService,
)
```

**Step 3: Verify project compiles**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/scheduler/SettlementScheduler.kt
git commit -m "feat: extend scheduler to tally votes on voting deadline"
```

---

## Task 15: Wire up new components in Application.kt (server)

**Files:**
- Modify: `server/src/main/kotlin/com/fairshare/Application.kt`

**Step 1: Instantiate new repositories and services**

```kotlin
val contractorRepository = ContractorRepository()
val bidRepository = BidRepository()
val bidVoteRepository = BidVoteRepository()
val biddingService = BiddingService(
    proposalRepository, bidRepository, bidVoteRepository,
    pledgeRepository, contractorRepository
)
```

**Step 2: Update SettlementScheduler constructor**

```kotlin
val scheduler = SettlementScheduler(proposalRepository, settlementService, biddingService)
```

**Step 3: Register new routes**

Inside the routing block:

```kotlin
contractorRoutes(contractorRepository)
bidRoutes(bidRepository, biddingService)
```

**Step 4: Verify project compiles and server starts**

Run: `./gradlew :server:build -x test`
Expected: BUILD SUCCESSFUL

Run: `./gradlew :server:run` (verify it starts without errors, then stop)

**Step 5: Commit**

```bash
git add server/src/main/kotlin/com/fairshare/Application.kt
git commit -m "feat: wire up contractor, bid repositories, bidding service, and new routes"
```

---

## Task 16: Extend ApiClient (composeApp)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/fairshare/data/ApiClient.kt`

**Step 1: Add contractor API methods**

```kotlin
suspend fun createContractor(request: CreateContractorRequest): ContractorDto =
    client.post("$BASE_URL/contractors") {
        withAuth()
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()

suspend fun getMyContractors(): List<ContractorDto> =
    client.get("$BASE_URL/contractors/me") { withAuth() }.body()

suspend fun updateContractor(id: String, request: UpdateContractorRequest): ContractorDto =
    client.put("$BASE_URL/contractors/$id") {
        withAuth()
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()
```

**Step 2: Add bid API methods**

```kotlin
suspend fun getBids(proposalId: String): List<BidDto> =
    client.get("$BASE_URL/proposals/$proposalId/bids") { withAuth() }.body()

suspend fun createBid(proposalId: String, request: CreateBidRequest): BidDto =
    client.post("$BASE_URL/proposals/$proposalId/bids") {
        withAuth()
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()

suspend fun updateBid(bidId: String, request: UpdateBidRequest): BidDto =
    client.put("$BASE_URL/bids/$bidId") {
        withAuth()
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()

suspend fun voteBid(proposalId: String, request: VoteBidRequest): BidVoteDto =
    client.post("$BASE_URL/proposals/$proposalId/vote") {
        withAuth()
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()

suspend fun selectBid(proposalId: String, request: SelectBidRequest): BidDto =
    client.post("$BASE_URL/proposals/$proposalId/select-bid") {
        withAuth()
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()

suspend fun completeProposal(proposalId: String): Unit =
    client.post("$BASE_URL/proposals/$proposalId/complete") { withAuth() }.body()

suspend fun cancelProposal(proposalId: String): Unit =
    client.post("$BASE_URL/proposals/$proposalId/cancel") { withAuth() }.body()
```

**Step 3: Verify project compiles**

Run: `./gradlew :composeApp:build -x test`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/fairshare/data/ApiClient.kt
git commit -m "feat: add contractor, bid, vote API methods to ApiClient"
```

---

## Task 17: Add new Screens to Navigation (composeApp)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/fairshare/ui/navigation/NavGraph.kt`
- Modify: `composeApp/src/desktopMain/kotlin/com/fairshare/Main.kt`

**Step 1: Add new Screen entries**

```kotlin
sealed class Screen {
    data object IssueList : Screen()
    data class IssueDetail(val issueId: String) : Screen()
    data class ProposalDetail(val proposalId: String) : Screen()
    data class Pledge(val proposalId: String) : Screen()
    data object Profile : Screen()
    data class SettlementResult(val proposalId: String) : Screen()
    // New screens
    data object ContractorRegistration : Screen()
    data class BidSubmission(val proposalId: String) : Screen()
    data class BidList(val proposalId: String) : Screen()
}
```

**Step 2: Add route dispatching in Main.kt**

Add cases in the `when (currentScreen)` block:

```kotlin
is Screen.ContractorRegistration -> ContractorRegistrationScreen(
    onBack = { goBack() },
)
is Screen.BidSubmission -> BidSubmissionScreen(
    proposalId = (currentScreen as Screen.BidSubmission).proposalId,
    onBack = { goBack() },
)
is Screen.BidList -> BidListScreen(
    proposalId = (currentScreen as Screen.BidList).proposalId,
    onBack = { goBack() },
    onNavigateTo = { navigateTo(it) },
)
```

**Step 3: Commit (screens will be created in subsequent tasks)**

```bash
git add composeApp/src/commonMain/kotlin/com/fairshare/ui/navigation/NavGraph.kt
git add composeApp/src/desktopMain/kotlin/com/fairshare/Main.kt
git commit -m "feat: add ContractorRegistration, BidSubmission, BidList to navigation"
```

---

## Task 18: Update CreateProposalDialog (composeApp)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/IssueDetailScreen.kt`

**Step 1: Add executionType selector to CreateProposalDialog**

Inside the dialog, add:
- A segmented button or radio group for `PLATFORM_MANAGED` / `OPEN_BID`
- When `OPEN_BID` selected, show two additional date inputs: biddingDeadline, votingDeadline
- Pass all values to `CreateProposalRequest`

Key UI elements:
- Radio: 「平台執行」(PLATFORM_MANAGED) / 「公開招標」(OPEN_BID)
- Conditional fields for bidding/voting deadlines (same format as existing deadline input)
- Validation: biddingDeadline > deadline, votingDeadline > biddingDeadline

**Step 2: Update proposal card to show executionType label**

Add a small chip/label on each proposal card:
- `PLATFORM_MANAGED` → "平台執行" chip
- `OPEN_BID` → "公開招標" chip

**Step 3: Verify project compiles**

Run: `./gradlew :composeApp:build -x test`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/IssueDetailScreen.kt
git commit -m "feat: add executionType selection to CreateProposalDialog and proposal cards"
```

---

## Task 19: ContractorRegistrationScreen (composeApp)

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/ContractorRegistrationScreen.kt`

**Step 1: Implement screen**

Form with:
- Type selector: radio group for 「個人」(INDIVIDUAL) / 「組織」(ORGANIZATION)
- Name input field
- Description input field (multiline)
- Submit button → calls `ApiClient.createContractor(...)`
- On success, navigate back

Also show list of user's existing contractor identities (from `ApiClient.getMyContractors()`).

**Step 2: Verify project compiles**

Run: `./gradlew :composeApp:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/ContractorRegistrationScreen.kt
git commit -m "feat: add ContractorRegistrationScreen"
```

---

## Task 20: BidSubmissionScreen (composeApp)

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/BidSubmissionScreen.kt`

**Step 1: Implement screen**

Form with:
- Contractor selector: dropdown of user's contractor identities (from `getMyContractors()`)
  - If no contractors, show message and button to navigate to ContractorRegistration
- Plan input field (multiline)
- Price input field (converts to cents, validates ≤ totalRaised)
- Display proposal totalRaised as reference
- Submit button → calls `ApiClient.createBid(...)`
- On success, navigate back

**Step 2: Verify project compiles**

Run: `./gradlew :composeApp:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/BidSubmissionScreen.kt
git commit -m "feat: add BidSubmissionScreen"
```

---

## Task 21: BidListScreen with voting (composeApp)

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/BidListScreen.kt`

**Step 1: Implement screen**

- Lists all bids for a proposal (from `ApiClient.getBids(proposalId)`)
- Each bid card shows: contractor name, contractor type, plan summary, price, vote count
- Vote button on each bid card → calls `ApiClient.voteBid(...)`
- Highlight the bid the current user voted for
- If user is proposer and tie-breaking is needed, show "選擇此投標" button on each bid

**Step 2: Verify project compiles**

Run: `./gradlew :composeApp:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/BidListScreen.kt
git commit -m "feat: add BidListScreen with voting and tie-breaking"
```

---

## Task 22: Update ProposalDetailScreen for bidding states (composeApp)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/ProposalDetailScreen.kt`

**Step 1: Add status-dependent UI**

Update button logic based on proposal status:

- `FUNDING`: "我要支持" (existing)
- `BIDDING`:
  - "查看投標" → navigate to BidListScreen
  - "我要投標" → navigate to BidSubmissionScreen (only if user has contractor identity)
- `EXECUTING`: Show "執行中" status, if user is proposer show "標記完成" button
- `COMPLETED`: Show "已完成" status
- `CANCELLED`: Show "已取消" status

Also display `executionType` label and bidding/voting deadlines.

**Step 2: Verify project compiles**

Run: `./gradlew :composeApp:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/ProposalDetailScreen.kt
git commit -m "feat: update ProposalDetailScreen for bidding lifecycle states"
```

---

## Task 23: Add contractor link to ProfileScreen (composeApp)

**Files:**
- Modify: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/ProfileScreen.kt`

**Step 1: Add contractor section**

Add a new section "我的接案身份" that:
- Lists user's contractor identities
- Button "登記接案身份" → navigate to ContractorRegistration

**Step 2: Verify project compiles**

Run: `./gradlew :composeApp:build -x test`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/ProfileScreen.kt
git commit -m "feat: add contractor identity section to ProfileScreen"
```

---

## Task 24: Full integration verification

**Step 1: Start server**

Run: `./gradlew :server:run`
Expected: Server starts on port 8080, new tables created

**Step 2: Start client**

Run: `./gradlew :composeApp:run`
Expected: App launches without errors

**Step 3: Manual test flow**

1. Dev login as Alice
2. Create issue
3. Create OPEN_BID proposal (set deadline, biddingDeadline, votingDeadline)
4. Create PLATFORM_MANAGED proposal (only deadline)
5. Verify proposal cards show correct executionType labels
6. Dev login as Bob, pledge on the OPEN_BID proposal
7. Register as contractor (Bob)
8. Dev login as Charlie, pledge, register as contractor
9. Manually settle the proposal (POST /proposals/{id}/settle)
10. Verify proposal enters BIDDING state
11. Bob submits bid, Charlie submits bid
12. Bob and Charlie vote
13. Verify voting works and tallying produces correct result

**Step 4: Commit any fixes found during testing**

```bash
git add -A
git commit -m "fix: integration test fixes for bidding system"
```

---

## Summary

| Task | Component | Description |
|------|-----------|-------------|
| 1 | shared | Extend ProposalStatus enum |
| 2 | shared | Add ExecutionType, ContractorType, DTOs |
| 3 | shared | Add API request/response DTOs |
| 4 | server | Add DB tables (Contractors, Bids, BidVotes) |
| 5 | server | ContractorRepository |
| 6 | server | BidRepository |
| 7 | server | BidVoteRepository |
| 8 | server | Extend ProposalRepository |
| 9 | server | BiddingService |
| 10 | server | ContractorRoutes |
| 11 | server | BidRoutes |
| 12 | server | Extend ProposalRoutes |
| 13 | server | Extend SettlementService |
| 14 | server | Extend SettlementScheduler |
| 15 | server | Wire up in Application.kt |
| 16 | composeApp | Extend ApiClient |
| 17 | composeApp | Navigation updates |
| 18 | composeApp | Update CreateProposalDialog |
| 19 | composeApp | ContractorRegistrationScreen |
| 20 | composeApp | BidSubmissionScreen |
| 21 | composeApp | BidListScreen with voting |
| 22 | composeApp | Update ProposalDetailScreen |
| 23 | composeApp | Update ProfileScreen |
| 24 | — | Full integration verification |
