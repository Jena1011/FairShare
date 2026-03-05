package com.fairshare.db

import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.kotlin.datetime.timestamp

object Users : Table("users") {
    val id = uuid("id")
    val name = varchar("name", 255)
    val email = varchar("email", 255)
    val avatarUrl = varchar("avatar_url", 1024).nullable()
    val provider = varchar("provider", 50)
    val providerId = varchar("provider_id", 255)
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
}

object Issues : Table("issues") {
    val id = uuid("id")
    val title = varchar("title", 500)
    val description = text("description")
    val tags = text("tags")
    val creatorId = uuid("creator_id").references(Users.id)
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
}

object Proposals : Table("proposals") {
    val id = uuid("id")
    val issueId = uuid("issue_id").references(Issues.id)
    val title = varchar("title", 500)
    val description = text("description")
    val fundingDeadline = timestamp("funding_deadline")
    val creatorId = uuid("creator_id").references(Users.id)
    val status = varchar("status", 20)
    val executionType = varchar("execution_type", 30).default("PLATFORM_MANAGED")
    val biddingDeadline = timestamp("bidding_deadline").nullable()
    val votingDeadline = timestamp("voting_deadline").nullable()
    val totalRaised = long("total_raised").nullable()
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
}

object Pledges : Table("pledges") {
    val id = uuid("id")
    val proposalId = uuid("proposal_id").references(Proposals.id)
    val userId = uuid("user_id").references(Users.id)
    val budgetCap = long("budget_cap")
    val personalCap = long("personal_cap")
    val actualAmount = long("actual_amount").nullable()
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
    init { uniqueIndex("uq_pledge_proposal_user", proposalId, userId) }
}

object Contractors : Table("contractors") {
    val id = uuid("id")
    val userId = uuid("user_id").references(Users.id)
    val displayName = varchar("display_name", 255)
    val type = varchar("type", 30)
    val description = text("description").default("")
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
}

object Bids : Table("bids") {
    val id = uuid("id")
    val proposalId = uuid("proposal_id").references(Proposals.id)
    val contractorId = uuid("contractor_id").references(Contractors.id)
    val amount = long("amount")
    val description = text("description")
    val status = varchar("status", 20).default("PENDING")
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
}

object BidVotes : Table("bid_votes") {
    val id = uuid("id")
    val bidId = uuid("bid_id").references(Bids.id)
    val userId = uuid("user_id").references(Users.id)
    val createdAt = timestamp("created_at")
    override val primaryKey = PrimaryKey(id)
    init { uniqueIndex("uq_bid_vote_bid_user", bidId, userId) }
}
