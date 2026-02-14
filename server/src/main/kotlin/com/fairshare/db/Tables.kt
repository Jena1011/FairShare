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
    val deadline = timestamp("deadline")
    val creatorId = uuid("creator_id").references(Users.id)
    val status = varchar("status", 20)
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
