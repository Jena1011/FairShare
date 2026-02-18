package com.fairshare.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction

object DatabaseFactory {
    fun init(
        jdbcUrl: String = System.getenv("DATABASE_URL") ?: "jdbc:postgresql://localhost:5432/fairshare",
        user: String = System.getenv("DATABASE_USER") ?: "postgres",
        password: String = System.getenv("DATABASE_PASSWORD") ?: "postgres",
        driverClassName: String = "org.postgresql.Driver",
    ) {
        val config = HikariConfig().apply {
            this.jdbcUrl = jdbcUrl
            this.username = user
            this.password = password
            this.driverClassName = driverClassName
            this.maximumPoolSize = 10
            this.isAutoCommit = false
            this.transactionIsolation = "TRANSACTION_REPEATABLE_READ"
        }
        Database.connect(HikariDataSource(config))
        transaction { SchemaUtils.create(Users, Issues, Proposals, Pledges, Contractors, Bids, BidVotes) }
    }
}
