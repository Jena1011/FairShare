# FairShare Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Build an MVP of FairShare — a public project proposal and crowdfunding platform with a layered cost-sharing settlement algorithm.

**Architecture:** Kotlin Multiplatform project with CMP (Compose Multiplatform) frontend, Ktor backend, and Exposed ORM over PostgreSQL. A shared KMP module defines DTOs used by both client and server. The core settlement algorithm lives in the shared module for testability.

**Tech Stack:** Kotlin 2.0+, Compose Multiplatform, Ktor 2.x, Exposed ORM, PostgreSQL, JWT auth, Gradle (version catalog)

**Design doc:** `docs/plans/2026-02-15-fairshare-design.md`

---

## Task 1: Project Scaffolding

**Goal:** Set up the Kotlin Multiplatform Gradle project with three modules: `shared`, `server`, `composeApp`.

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts` (root)
- Create: `gradle/libs.versions.toml`
- Create: `shared/build.gradle.kts`
- Create: `server/build.gradle.kts`
- Create: `composeApp/build.gradle.kts`
- Create: `.gitignore`

**Step 1: Create root `settings.gradle.kts`**

```kotlin
// settings.gradle.kts
rootProject.name = "FairShare"

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

include(":shared")
include(":server")
include(":composeApp")
```

**Step 2: Create `gradle/libs.versions.toml`**

```toml
[versions]
kotlin = "2.1.0"
ktor = "3.0.3"
exposed = "0.57.0"
compose-multiplatform = "1.7.3"
coroutines = "1.9.0"
serialization = "1.7.3"
postgresql = "42.7.4"
hikari = "6.2.1"
logback = "1.5.15"
datetime = "0.6.1"
uuid = "0.8.4"

[libraries]
# Ktor Server
ktor-server-core = { module = "io.ktor:ktor-server-core", version.ref = "ktor" }
ktor-server-netty = { module = "io.ktor:ktor-server-netty", version.ref = "ktor" }
ktor-server-content-negotiation = { module = "io.ktor:ktor-server-content-negotiation", version.ref = "ktor" }
ktor-server-auth = { module = "io.ktor:ktor-server-auth", version.ref = "ktor" }
ktor-server-auth-jwt = { module = "io.ktor:ktor-server-auth-jwt", version.ref = "ktor" }
ktor-server-cors = { module = "io.ktor:ktor-server-cors", version.ref = "ktor" }
ktor-server-status-pages = { module = "io.ktor:ktor-server-status-pages", version.ref = "ktor" }
ktor-serialization-json = { module = "io.ktor:ktor-serialization-kotlinx-json", version.ref = "ktor" }
ktor-server-test = { module = "io.ktor:ktor-server-test-host", version.ref = "ktor" }

# Ktor Client (for CMP)
ktor-client-core = { module = "io.ktor:ktor-client-core", version.ref = "ktor" }
ktor-client-cio = { module = "io.ktor:ktor-client-cio", version.ref = "ktor" }
ktor-client-content-negotiation = { module = "io.ktor:ktor-client-content-negotiation", version.ref = "ktor" }
ktor-client-auth = { module = "io.ktor:ktor-client-auth", version.ref = "ktor" }

# Exposed
exposed-core = { module = "org.jetbrains.exposed:exposed-core", version.ref = "exposed" }
exposed-dao = { module = "org.jetbrains.exposed:exposed-dao", version.ref = "exposed" }
exposed-jdbc = { module = "org.jetbrains.exposed:exposed-jdbc", version.ref = "exposed" }
exposed-json = { module = "org.jetbrains.exposed:exposed-json", version.ref = "exposed" }
exposed-kotlin-datetime = { module = "org.jetbrains.exposed:exposed-kotlin-datetime", version.ref = "exposed" }

# Database
postgresql = { module = "org.postgresql:postgresql", version.ref = "postgresql" }
hikari = { module = "com.zaxxer:HikariCP", version.ref = "hikari" }

# Kotlin
kotlinx-coroutines-core = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-core", version.ref = "coroutines" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "serialization" }
kotlinx-datetime = { module = "org.jetbrains.kotlinx:kotlinx-datetime", version.ref = "datetime" }

# Logging
logback = { module = "ch.qos.logback:logback-classic", version.ref = "logback" }

# Testing
kotlin-test = { module = "org.jetbrains.kotlin:kotlin-test", version.ref = "kotlin" }

[plugins]
kotlin-multiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
compose-multiplatform = { id = "org.jetbrains.compose", version.ref = "compose-multiplatform" }
compose-compiler = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ktor = { id = "io.ktor.plugin", version.ref = "ktor" }
```

**Step 3: Create root `build.gradle.kts`**

```kotlin
// build.gradle.kts
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ktor) apply false
}
```

**Step 4: Create `shared/build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
```

**Step 5: Create `server/build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktor)
    application
}

application {
    mainClass.set("com.fairshare.ApplicationKt")
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.server.auth.jwt)
    implementation(libs.ktor.server.cors)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.serialization.json)

    implementation(libs.exposed.core)
    implementation(libs.exposed.dao)
    implementation(libs.exposed.jdbc)
    implementation(libs.exposed.json)
    implementation(libs.exposed.kotlin.datetime)

    implementation(libs.postgresql)
    implementation(libs.hikari)
    implementation(libs.logback)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.ktor.server.test)
}
```

**Step 6: Create `composeApp/build.gradle.kts`** (minimal placeholder)

```kotlin
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvm("desktop")

    sourceSets {
        val desktopMain by getting

        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.cio)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }

        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.fairshare.MainKt"
    }
}
```

**Step 7: Create `.gitignore`**

```
.gradle/
build/
.idea/
*.iml
local.properties
.env
```

**Step 8: Create placeholder source dirs and verify build**

Create minimal source files so the build compiles:
- `shared/src/commonMain/kotlin/com/fairshare/shared/Placeholder.kt` — `package com.fairshare.shared`
- `server/src/main/kotlin/com/fairshare/Application.kt` — minimal Ktor `main` with empty `embeddedServer`
- `composeApp/src/desktopMain/kotlin/com/fairshare/Main.kt` — minimal `main` with empty window

Run: `./gradlew build`
Expected: BUILD SUCCESSFUL

**Step 9: Initialize git and commit**

```bash
git init
git add -A
git commit -m "chore: scaffold KMP project with shared, server, composeApp modules"
```

---

## Task 2: Shared DTOs and Domain Models

**Goal:** Define all shared data transfer objects in the `shared` module, usable by both server and client.

**Files:**
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/User.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/Issue.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/Proposal.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/Pledge.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/ProposalStatus.kt`
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/model/ApiRequests.kt`
- Delete: `shared/src/commonMain/kotlin/com/fairshare/shared/Placeholder.kt`

**Step 1: Create `ProposalStatus.kt`**

```kotlin
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProposalStatus {
    FUNDING, SUCCESS, FAILED
}
```

**Step 2: Create DTOs**

`User.kt`:
```kotlin
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
    val provider: String,
)
```

`Issue.kt`:
```kotlin
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class IssueDto(
    val id: String,
    val title: String,
    val description: String,
    val tags: List<String>,
    val creatorId: String,
    val createdAt: String,
    val proposalCount: Int = 0,
    val totalSupporters: Int = 0,
)
```

`Proposal.kt`:
```kotlin
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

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
)
```

`Pledge.kt`:
```kotlin
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class PledgeDto(
    val id: String,
    val proposalId: String,
    val userId: String,
    val budgetCap: Long,
    val personalCap: Long,
    val actualAmount: Long? = null,
    val createdAt: String,
)
```

`ApiRequests.kt`:
```kotlin
package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class CreateIssueRequest(
    val title: String,
    val description: String,
    val tags: List<String> = emptyList(),
)

@Serializable
data class CreateProposalRequest(
    val title: String,
    val description: String,
    val deadline: String,
)

@Serializable
data class CreatePledgeRequest(
    val budgetCap: Long,
    val personalCap: Long,
)

@Serializable
data class UpdatePledgeRequest(
    val budgetCap: Long,
    val personalCap: Long,
)

@Serializable
data class SettlementResultDto(
    val proposalId: String,
    val status: ProposalStatus,
    val totalRaised: Long,
    val threshold: Long,
    val pledgeResults: List<PledgeResultDto>,
)

@Serializable
data class PledgeResultDto(
    val pledgeId: String,
    val userId: String,
    val budgetCap: Long,
    val personalCap: Long,
    val actualAmount: Long,
)

@Serializable
data class ProposalStatusDto(
    val proposalId: String,
    val status: ProposalStatus,
    val supporterCount: Int,
    val estimatedTotal: Long,
    val iqrThreshold: Long,
)
```

**Step 3: Verify shared module compiles**

Run: `./gradlew :shared:build`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add shared/
git commit -m "feat(shared): add DTO models for User, Issue, Proposal, Pledge"
```

---

## Task 3: Settlement Algorithm (TDD)

**Goal:** Implement the layered cost-sharing settlement algorithm in the `shared` module with comprehensive tests.

**Files:**
- Create: `shared/src/commonMain/kotlin/com/fairshare/shared/settlement/SettlementEngine.kt`
- Create: `shared/src/commonTest/kotlin/com/fairshare/shared/settlement/SettlementEngineTest.kt`

**Step 1: Write the failing tests**

```kotlin
// shared/src/commonTest/kotlin/com/fairshare/shared/settlement/SettlementEngineTest.kt
package com.fairshare.shared.settlement

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettlementEngineTest {

    // --- 設計文件中的範例 ---
    @Test
    fun `design doc example - three supporters`() {
        val pledges = listOf(
            PledgeInput(id = "甲", budgetCap = 300_000_00, personalCap = 80_000_00),
            PledgeInput(id = "乙", budgetCap = 600_000_00, personalCap = 150_000_00),
            PledgeInput(id = "丙", budgetCap = 900_000_00, personalCap = 250_000_00),
        )
        val result = SettlementEngine.settle(pledges)

        assertEquals(80_000_00L, result.payments["甲"])
        assertEquals(150_000_00L, result.payments["乙"])
        assertEquals(250_000_00L, result.payments["丙"])
        assertEquals(480_000_00L, result.totalRaised)
    }

    // --- 邊界情況：只有一人 ---
    @Test
    fun `single supporter`() {
        val pledges = listOf(
            PledgeInput(id = "A", budgetCap = 100_000_00, personalCap = 50_000_00),
        )
        val result = SettlementEngine.settle(pledges)

        assertEquals(50_000_00L, result.payments["A"])
        assertEquals(50_000_00L, result.totalRaised)
    }

    // --- 邊界情況：無支持者 ---
    @Test
    fun `no supporters`() {
        val result = SettlementEngine.settle(emptyList())
        assertEquals(0L, result.totalRaised)
        assertTrue(result.payments.isEmpty())
    }

    // --- personalCap 足夠大，不構成約束 ---
    @Test
    fun `personal caps not binding`() {
        val pledges = listOf(
            PledgeInput(id = "A", budgetCap = 300_000_00, personalCap = 200_000_00),
            PledgeInput(id = "B", budgetCap = 300_000_00, personalCap = 200_000_00),
            PledgeInput(id = "C", budgetCap = 300_000_00, personalCap = 200_000_00),
        )
        val result = SettlementEngine.settle(pledges)

        // 所有人認為 30 萬，3 人均攤 = 10 萬/人
        assertEquals(100_000_00L, result.payments["A"])
        assertEquals(100_000_00L, result.payments["B"])
        assertEquals(100_000_00L, result.payments["C"])
        assertEquals(300_000_00L, result.totalRaised)
    }

    // --- 所有人預算相同但 personalCap 不同 ---
    @Test
    fun `same budget different personal caps`() {
        val pledges = listOf(
            PledgeInput(id = "A", budgetCap = 600_000_00, personalCap = 50_000_00),
            PledgeInput(id = "B", budgetCap = 600_000_00, personalCap = 300_000_00),
            PledgeInput(id = "C", budgetCap = 600_000_00, personalCap = 300_000_00),
        )
        val result = SettlementEngine.settle(pledges)

        // 60 萬 / 3 = 20 萬/人，但 A 只出 5 萬
        // 第一輪：全員付 5 萬 → totalRaised = 15 萬，A 出局
        // 剩餘 gap = 60 萬 - 15 萬 = 45 萬，2 人 → 22.5 萬/人
        // B 和 C 的 remaining = 25 萬 < 22.5 萬? 不，25 萬 > 22.5 萬 → 各付 22.5 萬
        assertEquals(50_000_00L, result.payments["A"])
        assertEquals(225_000_00L, result.payments["B"])
        assertEquals(225_000_00L, result.payments["C"])
        assertEquals(500_000_00L, result.totalRaised)
    }

    // --- IQR 平均值計算 ---
    @Test
    fun `iqr mean - basic case`() {
        // [30, 60, 90] → Q1=30, Q3=90, IQR 內所有值 → 平均 = 60
        val budgetCaps = listOf(300_000_00L, 600_000_00L, 900_000_00L)
        val iqrMean = SettlementEngine.calculateIqrMean(budgetCaps)
        assertEquals(600_000_00L, iqrMean)
    }

    @Test
    fun `iqr mean - with outliers`() {
        // [10, 10, 10, 10, 1000] → Q1=10, Q3=10, IQR mean = 10
        val budgetCaps = listOf(
            100_000_00L, 100_000_00L, 100_000_00L,
            100_000_00L, 10_000_000_00L,
        )
        val iqrMean = SettlementEngine.calculateIqrMean(budgetCaps)
        assertEquals(100_000_00L, iqrMean)
    }

    @Test
    fun `iqr mean - single value`() {
        val iqrMean = SettlementEngine.calculateIqrMean(listOf(500_000_00L))
        assertEquals(500_000_00L, iqrMean)
    }

    @Test
    fun `iqr mean - two values`() {
        val iqrMean = SettlementEngine.calculateIqrMean(listOf(100_000_00L, 200_000_00L))
        assertEquals(150_000_00L, iqrMean)
    }

    // --- 成敗判定 ---
    @Test
    fun `design doc example - settlement fails`() {
        val pledges = listOf(
            PledgeInput(id = "甲", budgetCap = 300_000_00, personalCap = 80_000_00),
            PledgeInput(id = "乙", budgetCap = 600_000_00, personalCap = 150_000_00),
            PledgeInput(id = "丙", budgetCap = 900_000_00, personalCap = 250_000_00),
        )
        val result = SettlementEngine.settle(pledges)
        val iqrMean = SettlementEngine.calculateIqrMean(pledges.map { it.budgetCap })
        // IQR mean of [30, 60, 90] = 60 萬, totalRaised = 48 萬 → FAIL
        assertTrue(result.totalRaised < iqrMean)
    }
}
```

**Step 2: Run tests to verify they fail**

Run: `./gradlew :shared:test`
Expected: FAIL — `SettlementEngine` does not exist yet.

**Step 3: Implement SettlementEngine**

```kotlin
// shared/src/commonMain/kotlin/com/fairshare/shared/settlement/SettlementEngine.kt
package com.fairshare.shared.settlement

data class PledgeInput(
    val id: String,
    val budgetCap: Long,
    val personalCap: Long,
)

data class SettlementResult(
    val totalRaised: Long,
    val payments: Map<String, Long>,
)

object SettlementEngine {

    /**
     * 逐層分攤演算法。
     *
     * 將所有 Pledge 依 budgetCap 由小到大排序，從最低層開始：
     * 1. 計算該層需要的 gap = budgetCap - totalRaised
     * 2. 平均分攤 gap 給所有仍在 active 的成員
     * 3. 若有人的 remainingPersonalCap < perPerson，以最小者為本輪分攤額
     * 4. 移除已達上限者，重複處理直到完成該層或無人可付
     */
    fun settle(pledges: List<PledgeInput>): SettlementResult {
        if (pledges.isEmpty()) return SettlementResult(0L, emptyMap())

        val sorted = pledges.sortedBy { it.budgetCap }
        val paid = mutableMapOf<String, Long>()
        sorted.forEach { paid[it.id] = 0L }

        var totalRaised = 0L
        val activeIds = sorted.map { it.id }.toMutableSet()
        val pledgeMap = sorted.associateBy { it.id }

        // 取得所有不重複的 budgetCap 層級
        val layers = sorted.map { it.budgetCap }.distinct()

        for (layerBudget in layers) {
            if (activeIds.isEmpty()) break

            var gap = layerBudget - totalRaised
            if (gap <= 0) continue

            // 在同一層內可能需要多輪（因為 personalCap 約束）
            while (gap > 0 && activeIds.isNotEmpty()) {
                val activeCount = activeIds.size
                val perPerson = gap / activeCount

                if (perPerson == 0L) break

                // 找出 active 成員中 remainingCap 最小者
                val minRemaining = activeIds.minOf { id ->
                    pledgeMap[id]!!.personalCap - paid[id]!!
                }

                if (minRemaining <= 0L) {
                    // 移除已無剩餘的成員
                    activeIds.removeAll { id ->
                        (pledgeMap[id]!!.personalCap - paid[id]!!) <= 0L
                    }
                    continue
                }

                if (minRemaining < perPerson) {
                    // 以最小 remainingCap 為本輪分攤額
                    val payment = minRemaining
                    activeIds.forEach { id -> paid[id] = paid[id]!! + payment }
                    totalRaised += payment * activeCount
                    gap -= payment * activeCount

                    // 移除達上限者
                    activeIds.removeAll { id ->
                        (pledgeMap[id]!!.personalCap - paid[id]!!) <= 0L
                    }
                } else {
                    // perPerson 在所有人能力範圍內
                    activeIds.forEach { id -> paid[id] = paid[id]!! + perPerson }
                    totalRaised += perPerson * activeCount

                    // 處理整除餘數
                    val remainder = gap - perPerson * activeCount
                    if (remainder > 0 && activeIds.isNotEmpty()) {
                        // 分配餘數給第一個人（微量）
                        val firstId = activeIds.first()
                        paid[firstId] = paid[firstId]!! + remainder
                        totalRaised += remainder
                    }

                    gap = 0 // 該層完成

                    // 移除 budgetCap == layerBudget 且不參與更高層的成員
                    activeIds.removeAll { id ->
                        pledgeMap[id]!!.budgetCap <= layerBudget
                    }
                    // 也移除已達 personalCap 上限者
                    activeIds.removeAll { id ->
                        (pledgeMap[id]!!.personalCap - paid[id]!!) <= 0L
                    }
                }
            }
        }

        return SettlementResult(totalRaised, paid.toMap())
    }

    /**
     * 計算 IQR 平均值（Q1 到 Q3 之間的值的平均）。
     * 用於判定募資成敗的門檻。
     */
    fun calculateIqrMean(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        if (values.size == 1) return values.first()

        val sorted = values.sorted()
        val n = sorted.size

        val q1Index = (n - 1) * 0.25
        val q3Index = (n - 1) * 0.75

        val q1 = interpolate(sorted, q1Index)
        val q3 = interpolate(sorted, q3Index)

        val iqrValues = sorted.filter { it.toDouble() >= q1 && it.toDouble() <= q3 }

        return if (iqrValues.isEmpty()) {
            sorted.average().toLong()
        } else {
            iqrValues.average().toLong()
        }
    }

    private fun interpolate(sorted: List<Long>, index: Double): Double {
        val lower = index.toInt()
        val upper = lower + 1
        if (upper >= sorted.size) return sorted[lower].toDouble()
        val fraction = index - lower
        return sorted[lower] + fraction * (sorted[upper] - sorted[lower])
    }
}
```

**Step 4: Run tests to verify they pass**

Run: `./gradlew :shared:test`
Expected: ALL PASS

**Step 5: Commit**

```bash
git add shared/
git commit -m "feat(shared): implement layered settlement algorithm with IQR threshold"
```

---

## Task 4: Server — Database Schema with Exposed

**Goal:** Define Exposed table objects and database initialization for PostgreSQL.

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/db/Tables.kt`
- Create: `server/src/main/kotlin/com/fairshare/db/DatabaseFactory.kt`

**Step 1: Create `Tables.kt`**

```kotlin
// server/src/main/kotlin/com/fairshare/db/Tables.kt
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
    val tags = text("tags") // JSON array stored as text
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
    val status = varchar("status", 20) // FUNDING, SUCCESS, FAILED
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

    init {
        uniqueIndex("uq_pledge_proposal_user", proposalId, userId)
    }
}
```

**Step 2: Create `DatabaseFactory.kt`**

```kotlin
// server/src/main/kotlin/com/fairshare/db/DatabaseFactory.kt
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
    ) {
        val config = HikariConfig().apply {
            this.jdbcUrl = jdbcUrl
            this.username = user
            this.password = password
            this.driverClassName = "org.postgresql.Driver"
            this.maximumPoolSize = 10
            this.isAutoCommit = false
            this.transactionIsolation = "TRANSACTION_REPEATABLE_READ"
        }

        Database.connect(HikariDataSource(config))

        transaction {
            SchemaUtils.create(Users, Issues, Proposals, Pledges)
        }
    }
}
```

**Step 3: Verify server compiles**

Run: `./gradlew :server:compileKotlin`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add server/
git commit -m "feat(server): add Exposed table definitions and DatabaseFactory"
```

---

## Task 5: Server — Repository Layer

**Goal:** Implement data access repositories for all entities.

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/repository/UserRepository.kt`
- Create: `server/src/main/kotlin/com/fairshare/repository/IssueRepository.kt`
- Create: `server/src/main/kotlin/com/fairshare/repository/ProposalRepository.kt`
- Create: `server/src/main/kotlin/com/fairshare/repository/PledgeRepository.kt`

**Step 1: Create `UserRepository.kt`**

```kotlin
package com.fairshare.repository

import com.fairshare.db.Users
import com.fairshare.shared.model.UserDto
import kotlinx.datetime.Clock
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class UserRepository {

    fun findById(id: UUID): UserDto? = transaction {
        Users.selectAll().where { Users.id eq id }
            .map { it.toUserDto() }
            .singleOrNull()
    }

    fun findByProvider(provider: String, providerId: String): UserDto? = transaction {
        Users.selectAll().where {
            (Users.provider eq provider) and (Users.providerId eq providerId)
        }.map { it.toUserDto() }.singleOrNull()
    }

    fun create(name: String, email: String, avatarUrl: String?, provider: String, providerId: String): UserDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()

        Users.insert {
            it[id] = newId
            it[Users.name] = name
            it[Users.email] = email
            it[Users.avatarUrl] = avatarUrl
            it[Users.provider] = provider
            it[Users.providerId] = providerId
            it[createdAt] = now
        }

        UserDto(
            id = newId.toString(),
            name = name,
            email = email,
            avatarUrl = avatarUrl,
            provider = provider,
        )
    }

    private fun ResultRow.toUserDto() = UserDto(
        id = this[Users.id].toString(),
        name = this[Users.name],
        email = this[Users.email],
        avatarUrl = this[Users.avatarUrl],
        provider = this[Users.provider],
    )
}
```

**Step 2: Create `IssueRepository.kt`**

```kotlin
package com.fairshare.repository

import com.fairshare.db.Issues
import com.fairshare.db.Pledges
import com.fairshare.db.Proposals
import com.fairshare.shared.model.IssueDto
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class IssueRepository {

    fun findAll(offset: Long = 0, limit: Int = 20): List<IssueDto> = transaction {
        Issues.selectAll()
            .orderBy(Issues.createdAt, SortOrder.DESC)
            .limit(limit).offset(offset)
            .map { it.toIssueDto() }
    }

    fun findById(id: UUID): IssueDto? = transaction {
        Issues.selectAll().where { Issues.id eq id }
            .map { it.toIssueDto() }
            .singleOrNull()
    }

    fun create(title: String, description: String, tags: List<String>, creatorId: UUID): IssueDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()

        Issues.insert {
            it[id] = newId
            it[Issues.title] = title
            it[Issues.description] = description
            it[Issues.tags] = Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.builtins.serializer<String>()), tags)
            it[Issues.creatorId] = creatorId
            it[createdAt] = now
        }

        IssueDto(
            id = newId.toString(),
            title = title,
            description = description,
            tags = tags,
            creatorId = creatorId.toString(),
            createdAt = now.toString(),
        )
    }

    fun findByCreator(creatorId: UUID): List<IssueDto> = transaction {
        Issues.selectAll().where { Issues.creatorId eq creatorId }
            .orderBy(Issues.createdAt, SortOrder.DESC)
            .map { it.toIssueDto() }
    }

    private fun ResultRow.toIssueDto(): IssueDto {
        val issueId = this[Issues.id]
        val proposalCount = Proposals.selectAll().where { Proposals.issueId eq issueId }.count().toInt()
        val totalSupporters = if (proposalCount > 0) {
            Pledges.innerJoin(Proposals)
                .selectAll().where { Proposals.issueId eq issueId }
                .map { it[Pledges.userId] }.distinct().size
        } else 0

        return IssueDto(
            id = issueId.toString(),
            title = this[Issues.title],
            description = this[Issues.description],
            tags = try {
                Json.decodeFromString<List<String>>(this[Issues.tags])
            } catch (_: Exception) {
                emptyList()
            },
            creatorId = this[Issues.creatorId].toString(),
            createdAt = this[Issues.createdAt].toString(),
            proposalCount = proposalCount,
            totalSupporters = totalSupporters,
        )
    }
}
```

**Step 3: Create `ProposalRepository.kt`**

```kotlin
package com.fairshare.repository

import com.fairshare.db.Pledges
import com.fairshare.db.Proposals
import com.fairshare.shared.model.ProposalDto
import com.fairshare.shared.model.ProposalStatus
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class ProposalRepository {

    fun findByIssue(issueId: UUID): List<ProposalDto> = transaction {
        Proposals.selectAll().where { Proposals.issueId eq issueId }
            .orderBy(Proposals.createdAt, SortOrder.DESC)
            .map { it.toProposalDto() }
    }

    fun findById(id: UUID): ProposalDto? = transaction {
        Proposals.selectAll().where { Proposals.id eq id }
            .map { it.toProposalDto() }
            .singleOrNull()
    }

    fun create(issueId: UUID, title: String, description: String, deadline: Instant, creatorId: UUID): ProposalDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()

        Proposals.insert {
            it[id] = newId
            it[Proposals.issueId] = issueId
            it[Proposals.title] = title
            it[Proposals.description] = description
            it[Proposals.deadline] = deadline
            it[Proposals.creatorId] = creatorId
            it[status] = ProposalStatus.FUNDING.name
            it[totalRaised] = null
            it[createdAt] = now
        }

        ProposalDto(
            id = newId.toString(),
            issueId = issueId.toString(),
            title = title,
            description = description,
            deadline = deadline.toString(),
            creatorId = creatorId.toString(),
            status = ProposalStatus.FUNDING,
            createdAt = now.toString(),
        )
    }

    fun findExpiredFunding(): List<ProposalDto> = transaction {
        val now = Clock.System.now()
        Proposals.selectAll().where {
            (Proposals.status eq ProposalStatus.FUNDING.name) and (Proposals.deadline lessEq now)
        }.map { it.toProposalDto() }
    }

    fun updateStatus(id: UUID, status: ProposalStatus, totalRaised: Long?) = transaction {
        Proposals.update({ Proposals.id eq id }) {
            it[Proposals.status] = status.name
            it[Proposals.totalRaised] = totalRaised
        }
    }

    fun findByCreator(creatorId: UUID): List<ProposalDto> = transaction {
        Proposals.selectAll().where { Proposals.creatorId eq creatorId }
            .orderBy(Proposals.createdAt, SortOrder.DESC)
            .map { it.toProposalDto() }
    }

    private fun ResultRow.toProposalDto(): ProposalDto {
        val proposalId = this[Proposals.id]
        val supporterCount = Pledges.selectAll().where { Pledges.proposalId eq proposalId }.count().toInt()

        return ProposalDto(
            id = proposalId.toString(),
            issueId = this[Proposals.issueId].toString(),
            title = this[Proposals.title],
            description = this[Proposals.description],
            deadline = this[Proposals.deadline].toString(),
            creatorId = this[Proposals.creatorId].toString(),
            status = ProposalStatus.valueOf(this[Proposals.status]),
            totalRaised = this[Proposals.totalRaised],
            createdAt = this[Proposals.createdAt].toString(),
            supporterCount = supporterCount,
        )
    }
}
```

**Step 4: Create `PledgeRepository.kt`**

```kotlin
package com.fairshare.repository

import com.fairshare.db.Pledges
import com.fairshare.shared.model.PledgeDto
import kotlinx.datetime.Clock
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class PledgeRepository {

    fun findByProposal(proposalId: UUID): List<PledgeDto> = transaction {
        Pledges.selectAll().where { Pledges.proposalId eq proposalId }
            .map { it.toPledgeDto() }
    }

    fun findByUser(userId: UUID): List<PledgeDto> = transaction {
        Pledges.selectAll().where { Pledges.userId eq userId }
            .orderBy(Pledges.createdAt, SortOrder.DESC)
            .map { it.toPledgeDto() }
    }

    fun findByUserAndProposal(userId: UUID, proposalId: UUID): PledgeDto? = transaction {
        Pledges.selectAll().where {
            (Pledges.userId eq userId) and (Pledges.proposalId eq proposalId)
        }.map { it.toPledgeDto() }.singleOrNull()
    }

    fun create(proposalId: UUID, userId: UUID, budgetCap: Long, personalCap: Long): PledgeDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()

        Pledges.insert {
            it[id] = newId
            it[Pledges.proposalId] = proposalId
            it[Pledges.userId] = userId
            it[Pledges.budgetCap] = budgetCap
            it[Pledges.personalCap] = personalCap
            it[actualAmount] = null
            it[createdAt] = now
        }

        PledgeDto(
            id = newId.toString(),
            proposalId = proposalId.toString(),
            userId = userId.toString(),
            budgetCap = budgetCap,
            personalCap = personalCap,
            createdAt = now.toString(),
        )
    }

    fun update(id: UUID, budgetCap: Long, personalCap: Long): Boolean = transaction {
        Pledges.update({ Pledges.id eq id }) {
            it[Pledges.budgetCap] = budgetCap
            it[Pledges.personalCap] = personalCap
        } > 0
    }

    fun updateActualAmounts(amounts: Map<UUID, Long>) = transaction {
        amounts.forEach { (pledgeId, amount) ->
            Pledges.update({ Pledges.id eq pledgeId }) {
                it[actualAmount] = amount
            }
        }
    }

    private fun ResultRow.toPledgeDto() = PledgeDto(
        id = this[Pledges.id].toString(),
        proposalId = this[Pledges.proposalId].toString(),
        userId = this[Pledges.userId].toString(),
        budgetCap = this[Pledges.budgetCap],
        personalCap = this[Pledges.personalCap],
        actualAmount = this[Pledges.actualAmount],
        createdAt = this[Pledges.createdAt].toString(),
    )
}
```

**Step 5: Verify compiles**

Run: `./gradlew :server:compileKotlin`
Expected: BUILD SUCCESSFUL

**Step 6: Commit**

```bash
git add server/
git commit -m "feat(server): add repository layer for User, Issue, Proposal, Pledge"
```

---

## Task 6: Server — Settlement Service

**Goal:** Wire the settlement engine into a server-side service that reads from DB, runs the algorithm, and writes results back.

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/service/SettlementService.kt`
- Create: `server/src/main/kotlin/com/fairshare/service/PaymentService.kt`

**Step 1: Create `PaymentService.kt` (mock interface)**

```kotlin
package com.fairshare.service

import java.util.*

data class PaymentResult(val success: Boolean, val transactionId: String?)

interface PaymentService {
    suspend fun charge(userId: UUID, amount: Long): PaymentResult
    suspend fun refund(userId: UUID, amount: Long): PaymentResult
}

class MockPaymentService : PaymentService {
    override suspend fun charge(userId: UUID, amount: Long) =
        PaymentResult(success = true, transactionId = "mock-${UUID.randomUUID()}")

    override suspend fun refund(userId: UUID, amount: Long) =
        PaymentResult(success = true, transactionId = "mock-refund-${UUID.randomUUID()}")
}
```

**Step 2: Create `SettlementService.kt`**

```kotlin
package com.fairshare.service

import com.fairshare.repository.PledgeRepository
import com.fairshare.repository.ProposalRepository
import com.fairshare.shared.model.ProposalStatus
import com.fairshare.shared.model.SettlementResultDto
import com.fairshare.shared.model.PledgeResultDto
import com.fairshare.shared.settlement.PledgeInput
import com.fairshare.shared.settlement.SettlementEngine
import java.util.*

class SettlementService(
    private val proposalRepository: ProposalRepository,
    private val pledgeRepository: PledgeRepository,
    private val paymentService: PaymentService,
) {
    fun settleProposal(proposalId: UUID): SettlementResultDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found: $proposalId")

        if (proposal.status != ProposalStatus.FUNDING) {
            throw IllegalStateException("Proposal already settled: ${proposal.status}")
        }

        val pledges = pledgeRepository.findByProposal(proposalId)
        if (pledges.isEmpty()) {
            proposalRepository.updateStatus(proposalId, ProposalStatus.FAILED, 0L)
            return SettlementResultDto(
                proposalId = proposalId.toString(),
                status = ProposalStatus.FAILED,
                totalRaised = 0,
                threshold = 0,
                pledgeResults = emptyList(),
            )
        }

        val inputs = pledges.map {
            PledgeInput(id = it.id, budgetCap = it.budgetCap, personalCap = it.personalCap)
        }

        val result = SettlementEngine.settle(inputs)
        val iqrMean = SettlementEngine.calculateIqrMean(inputs.map { it.budgetCap })

        val success = result.totalRaised >= iqrMean
        val status = if (success) ProposalStatus.SUCCESS else ProposalStatus.FAILED

        val pledgeResults = pledges.map { pledge ->
            val actualAmount = if (success) result.payments[pledge.id] ?: 0L else 0L
            PledgeResultDto(
                pledgeId = pledge.id,
                userId = pledge.userId,
                budgetCap = pledge.budgetCap,
                personalCap = pledge.personalCap,
                actualAmount = actualAmount,
            )
        }

        // 更新 DB
        val amountMap = pledges.associate { pledge ->
            UUID.fromString(pledge.id) to (if (success) result.payments[pledge.id] ?: 0L else 0L)
        }
        pledgeRepository.updateActualAmounts(amountMap)
        proposalRepository.updateStatus(
            proposalId,
            status,
            if (success) result.totalRaised else 0L,
        )

        return SettlementResultDto(
            proposalId = proposalId.toString(),
            status = status,
            totalRaised = if (success) result.totalRaised else 0L,
            threshold = iqrMean,
            pledgeResults = pledgeResults,
        )
    }
}
```

**Step 3: Verify compiles**

Run: `./gradlew :server:compileKotlin`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add server/
git commit -m "feat(server): add SettlementService and MockPaymentService"
```

---

## Task 7: Server — Ktor Routes and Application Setup

**Goal:** Wire up all REST API endpoints in Ktor and set up the application entry point.

**Files:**
- Create: `server/src/main/kotlin/com/fairshare/routes/IssueRoutes.kt`
- Create: `server/src/main/kotlin/com/fairshare/routes/ProposalRoutes.kt`
- Create: `server/src/main/kotlin/com/fairshare/routes/PledgeRoutes.kt`
- Create: `server/src/main/kotlin/com/fairshare/routes/UserRoutes.kt`
- Create: `server/src/main/kotlin/com/fairshare/routes/AuthRoutes.kt`
- Create: `server/src/main/kotlin/com/fairshare/plugins/Serialization.kt`
- Create: `server/src/main/kotlin/com/fairshare/plugins/Security.kt`
- Create: `server/src/main/kotlin/com/fairshare/plugins/Routing.kt`
- Create: `server/src/main/kotlin/com/fairshare/scheduler/SettlementScheduler.kt`
- Modify: `server/src/main/kotlin/com/fairshare/Application.kt`
- Create: `server/src/main/resources/application.conf`
- Create: `server/src/main/resources/logback.xml`

**Step 1: Create `Serialization.kt` plugin**

```kotlin
package com.fairshare.plugins

import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import kotlinx.serialization.json.Json

fun Application.configureSerialization() {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            isLenient = true
            ignoreUnknownKeys = true
        })
    }
}
```

**Step 2: Create `Security.kt` plugin (JWT + OAuth placeholder)**

```kotlin
package com.fairshare.plugins

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import java.util.*

object JwtConfig {
    val secret: String = System.getenv("JWT_SECRET") ?: "fairshare-dev-secret-change-in-production"
    val issuer = "fairshare"
    val audience = "fairshare-users"
    val realm = "FairShare"

    fun makeToken(userId: String): String = JWT.create()
        .withAudience(audience)
        .withIssuer(issuer)
        .withClaim("userId", userId)
        .withExpiresAt(Date(System.currentTimeMillis() + 86_400_000)) // 24h
        .sign(Algorithm.HMAC256(secret))
}

fun Application.configureSecurity() {
    install(Authentication) {
        jwt("auth-jwt") {
            realm = JwtConfig.realm
            verifier(
                JWT.require(Algorithm.HMAC256(JwtConfig.secret))
                    .withAudience(JwtConfig.audience)
                    .withIssuer(JwtConfig.issuer)
                    .build()
            )
            validate { credential ->
                if (credential.payload.getClaim("userId").asString() != null) {
                    JWTPrincipal(credential.payload)
                } else null
            }
            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Token is not valid or has expired"))
            }
        }
    }
}

fun JWTPrincipal.userId(): String =
    payload.getClaim("userId").asString()
```

Note: 需要額外加入 `java-jwt` 依賴。在 `gradle/libs.versions.toml` 中加入：
```toml
java-jwt = "4.4.0"

[libraries]
java-jwt = { module = "com.auth0:java-jwt", version.ref = "java-jwt" }
```

在 `server/build.gradle.kts` 中加入：
```kotlin
implementation(libs.java.jwt)
```

**Step 3: Create route files**

`AuthRoutes.kt`:
```kotlin
package com.fairshare.routes

import com.fairshare.plugins.JwtConfig
import com.fairshare.repository.UserRepository
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
data class OAuthLoginRequest(
    val provider: String,
    val providerId: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
)

@Serializable
data class TokenResponse(val token: String, val userId: String)

fun Route.authRoutes(userRepository: UserRepository) {
    route("/auth") {
        post("/login") {
            val request = call.receive<OAuthLoginRequest>()
            val existingUser = userRepository.findByProvider(request.provider, request.providerId)

            val user = existingUser ?: userRepository.create(
                name = request.name,
                email = request.email,
                avatarUrl = request.avatarUrl,
                provider = request.provider,
                providerId = request.providerId,
            )

            val token = JwtConfig.makeToken(user.id)
            call.respond(HttpStatusCode.OK, TokenResponse(token, user.id))
        }
    }
}
```

`IssueRoutes.kt`:
```kotlin
package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.IssueRepository
import com.fairshare.shared.model.CreateIssueRequest
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.issueRoutes(issueRepository: IssueRepository) {
    route("/issues") {
        get {
            val offset = call.parameters["offset"]?.toLongOrNull() ?: 0
            val limit = call.parameters["limit"]?.toIntOrNull() ?: 20
            call.respond(issueRepository.findAll(offset, limit))
        }

        get("/{id}") {
            val id = UUID.fromString(call.parameters["id"])
            val issue = issueRepository.findById(id)
                ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Issue not found"))
            call.respond(issue)
        }

        authenticate("auth-jwt") {
            post {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                val request = call.receive<CreateIssueRequest>()

                val issue = issueRepository.create(
                    title = request.title,
                    description = request.description,
                    tags = request.tags,
                    creatorId = userId,
                )
                call.respond(HttpStatusCode.Created, issue)
            }
        }
    }
}
```

`ProposalRoutes.kt`:
```kotlin
package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.ProposalRepository
import com.fairshare.service.SettlementService
import com.fairshare.shared.model.CreateProposalRequest
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.datetime.Instant
import java.util.*

fun Route.proposalRoutes(
    proposalRepository: ProposalRepository,
    settlementService: SettlementService,
) {
    route("/issues/{issueId}/proposals") {
        get {
            val issueId = UUID.fromString(call.parameters["issueId"])
            call.respond(proposalRepository.findByIssue(issueId))
        }

        authenticate("auth-jwt") {
            post {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                val issueId = UUID.fromString(call.parameters["issueId"])
                val request = call.receive<CreateProposalRequest>()

                val proposal = proposalRepository.create(
                    issueId = issueId,
                    title = request.title,
                    description = request.description,
                    deadline = Instant.parse(request.deadline),
                    creatorId = userId,
                )
                call.respond(HttpStatusCode.Created, proposal)
            }
        }
    }

    route("/proposals/{id}") {
        get {
            val id = UUID.fromString(call.parameters["id"])
            val proposal = proposalRepository.findById(id)
                ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Proposal not found"))
            call.respond(proposal)
        }

        authenticate("auth-jwt") {
            post("/settle") {
                val id = UUID.fromString(call.parameters["id"])
                val result = settlementService.settleProposal(id)
                call.respond(result)
            }
        }
    }
}
```

`PledgeRoutes.kt`:
```kotlin
package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.PledgeRepository
import com.fairshare.repository.ProposalRepository
import com.fairshare.shared.model.*
import com.fairshare.shared.settlement.PledgeInput
import com.fairshare.shared.settlement.SettlementEngine
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.pledgeRoutes(
    pledgeRepository: PledgeRepository,
    proposalRepository: ProposalRepository,
) {
    authenticate("auth-jwt") {
        route("/proposals/{proposalId}/pledges") {
            post {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                val proposalId = UUID.fromString(call.parameters["proposalId"])
                val request = call.receive<CreatePledgeRequest>()

                // 檢查方案存在且仍在募資
                val proposal = proposalRepository.findById(proposalId)
                    ?: return@post call.respond(HttpStatusCode.NotFound, mapOf("error" to "Proposal not found"))
                if (proposal.status != ProposalStatus.FUNDING) {
                    return@post call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Proposal is no longer accepting pledges"))
                }

                // 檢查是否已出資
                val existing = pledgeRepository.findByUserAndProposal(userId, proposalId)
                if (existing != null) {
                    return@post call.respond(HttpStatusCode.Conflict, mapOf("error" to "Already pledged. Use PUT to update."))
                }

                val pledge = pledgeRepository.create(proposalId, userId, request.budgetCap, request.personalCap)
                call.respond(HttpStatusCode.Created, pledge)
            }

            put("/{pledgeId}") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.userId()
                val pledgeId = UUID.fromString(call.parameters["pledgeId"])
                val request = call.receive<UpdatePledgeRequest>()

                val updated = pledgeRepository.update(pledgeId, request.budgetCap, request.personalCap)
                if (updated) {
                    call.respond(HttpStatusCode.OK, mapOf("message" to "Updated"))
                } else {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Pledge not found"))
                }
            }
        }

        // 方案即時狀態（預估結算）
        get("/proposals/{proposalId}/status") {
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val proposal = proposalRepository.findById(proposalId)
                ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Proposal not found"))

            val pledges = pledgeRepository.findByProposal(proposalId)
            val inputs = pledges.map { PledgeInput(it.id, it.budgetCap, it.personalCap) }

            val estimated = if (inputs.isNotEmpty()) {
                val result = SettlementEngine.settle(inputs)
                val iqrMean = SettlementEngine.calculateIqrMean(inputs.map { it.budgetCap })
                ProposalStatusDto(
                    proposalId = proposalId.toString(),
                    status = proposal.status,
                    supporterCount = pledges.size,
                    estimatedTotal = result.totalRaised,
                    iqrThreshold = iqrMean,
                )
            } else {
                ProposalStatusDto(
                    proposalId = proposalId.toString(),
                    status = proposal.status,
                    supporterCount = 0,
                    estimatedTotal = 0,
                    iqrThreshold = 0,
                )
            }
            call.respond(estimated)
        }
    }
}
```

`UserRoutes.kt`:
```kotlin
package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.*
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.userRoutes(
    userRepository: UserRepository,
    issueRepository: IssueRepository,
    proposalRepository: ProposalRepository,
    pledgeRepository: PledgeRepository,
) {
    authenticate("auth-jwt") {
        route("/users/me") {
            get {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                val user = userRepository.findById(userId)
                    ?: return@get call.respond(HttpStatusCode.NotFound)
                call.respond(user)
            }

            get("/issues") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                call.respond(issueRepository.findByCreator(userId))
            }

            get("/proposals") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                call.respond(proposalRepository.findByCreator(userId))
            }

            get("/pledges") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                call.respond(pledgeRepository.findByUser(userId))
            }
        }
    }
}
```

**Step 4: Create `SettlementScheduler.kt`**

```kotlin
package com.fairshare.scheduler

import com.fairshare.service.SettlementService
import com.fairshare.repository.ProposalRepository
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
                        } catch (e: Exception) {
                            logger.error("Failed to settle proposal ${proposal.id}", e)
                        }
                    }
                } catch (e: Exception) {
                    logger.error("Settlement scheduler error", e)
                }
                delay(intervalMs)
            }
        }
    }

    fun stop() {
        job?.cancel()
    }
}
```

**Step 5: Create `Routing.kt` plugin**

```kotlin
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
```

**Step 6: Update `Application.kt`**

```kotlin
package com.fairshare

import com.fairshare.db.DatabaseFactory
import com.fairshare.plugins.*
import com.fairshare.repository.*
import com.fairshare.scheduler.SettlementScheduler
import com.fairshare.service.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.http.*

fun main() {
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
    val paymentService = MockPaymentService()
    val settlementService = SettlementService(proposalRepository, pledgeRepository, paymentService)

    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
    }

    configureSerialization()
    configureSecurity()
    configureRouting(userRepository, issueRepository, proposalRepository, pledgeRepository, settlementService)

    val scheduler = SettlementScheduler(proposalRepository, settlementService)
    scheduler.start(this)
}
```

**Step 7: Create `application.conf`**

```hocon
# server/src/main/resources/application.conf
ktor {
    deployment {
        port = 8080
    }
    application {
        modules = [ com.fairshare.ApplicationKt.module ]
    }
}
```

**Step 8: Create `logback.xml`**

```xml
<!-- server/src/main/resources/logback.xml -->
<configuration>
    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    <root level="INFO">
        <appender-ref ref="STDOUT"/>
    </root>
    <logger name="org.jetbrains.exposed" level="INFO"/>
</configuration>
```

**Step 9: Verify compiles**

Run: `./gradlew :server:compileKotlin`
Expected: BUILD SUCCESSFUL

**Step 10: Commit**

```bash
git add .
git commit -m "feat(server): add Ktor routes, auth, scheduler, and application entry point"
```

---

## Task 8: CMP Frontend — Navigation and Core Screens

**Goal:** Build the 6 core screens using Compose Multiplatform with navigation.

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/navigation/NavGraph.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/IssueListScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/IssueDetailScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/ProposalDetailScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/PledgeScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/ProfileScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/screens/SettlementResultScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/ui/theme/Theme.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/data/ApiClient.kt`
- Create: `composeApp/src/commonMain/kotlin/com/fairshare/data/AuthManager.kt`
- Modify: `composeApp/src/desktopMain/kotlin/com/fairshare/Main.kt`

This is the largest task. Each screen should be created as a standalone composable function that takes a navigation callback and any required parameters. Use `ktor-client` to call the backend API.

**Implementation notes:**
- Use a simple in-memory navigation state (no external navigation library for MVP)
- ApiClient wraps ktor-client with base URL and JWT token injection
- AuthManager stores the JWT token in memory (no persistence for MVP)
- Each screen uses `LaunchedEffect` to fetch data on load
- Use Material 3 design system

**Step 1:** Create `ApiClient.kt` — wraps ktor-client with auth header injection
**Step 2:** Create `AuthManager.kt` — holds JWT token in memory
**Step 3:** Create `Theme.kt` — basic Material 3 color scheme
**Step 4:** Create `NavGraph.kt` — sealed class `Screen` with simple navigation state
**Step 5:** Create each screen composable (one at a time)
**Step 6:** Update `Main.kt` to host the navigation
**Step 7:** Verify desktop app compiles and launches

Run: `./gradlew :composeApp:run`
Expected: Desktop window opens with issue list (empty, since no backend running)

**Step 8: Commit**

```bash
git add composeApp/
git commit -m "feat(composeApp): add 6 core screens with navigation and API client"
```

---

## Task 9: Integration Testing and End-to-End Verification

**Goal:** Add server-side integration tests that verify the full API flow: create user → create issue → create proposal → pledge → settle.

**Files:**
- Create: `server/src/test/kotlin/com/fairshare/IntegrationTest.kt`

**Step 1: Write the integration test**

```kotlin
package com.fairshare

import com.fairshare.shared.model.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IntegrationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `full flow - create issue, proposal, pledges, settle`() = testApplication {
        application { module() }

        // 1. Login (creates user)
        val loginResponse = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"provider":"google","providerId":"g1","name":"Alice","email":"alice@test.com"}""")
        }
        assertEquals(HttpStatusCode.OK, loginResponse.status)
        // Parse token from response
        val tokenBody = loginResponse.bodyAsText()
        assertTrue(tokenBody.contains("token"))

        // ... (additional steps: create issue, proposal, pledge, settle)
        // Each step uses the JWT token in Authorization header
    }
}
```

Note: 此測試需要一個可用的 PostgreSQL 實例或改用 H2 in-memory 資料庫做測試。建議在測試中使用 H2：
- 在 `server/build.gradle.kts` 中加入 `testImplementation("com.h2database:h2:2.2.224")`
- 測試前用 H2 URL 初始化 DatabaseFactory

**Step 2: Run test**

Run: `./gradlew :server:test`
Expected: PASS

**Step 3: Commit**

```bash
git add server/
git commit -m "test(server): add integration test for full API flow"
```

---

## Task 10: Documentation and Final Cleanup

**Goal:** Add README, verify full build, final commit.

**Files:**
- Create: `README.md`

**Step 1: Create README**

Include: project description, tech stack, how to run (server + desktop), environment variables needed, API overview.

**Step 2: Full build verification**

Run: `./gradlew build`
Expected: BUILD SUCCESSFUL

**Step 3: Final commit**

```bash
git add .
git commit -m "docs: add README and finalize MVP setup"
```

---

## Summary

| Task | Description | Estimated Effort |
|------|-------------|-----------------|
| 1 | Project scaffolding | 15 min |
| 2 | Shared DTOs | 10 min |
| 3 | Settlement algorithm (TDD) | 30 min |
| 4 | Database schema | 10 min |
| 5 | Repository layer | 20 min |
| 6 | Settlement service | 15 min |
| 7 | Ktor routes + application | 30 min |
| 8 | CMP frontend (6 screens) | 60 min |
| 9 | Integration testing | 20 min |
| 10 | Documentation + cleanup | 10 min |
| **Total** | | **~3.5 hours** |

## Execution Dependencies

```
Task 1 (scaffolding)
  ├── Task 2 (shared DTOs)
  │     └── Task 3 (settlement algorithm) ← can run tests independently
  ├── Task 4 (DB schema)
  │     └── Task 5 (repositories)
  │           └── Task 6 (settlement service)
  │                 └── Task 7 (Ktor routes)
  │                       └── Task 9 (integration tests)
  ├── Task 8 (CMP frontend) ← depends on Task 2, independent of server tasks
  └── Task 10 (docs) ← last
```

Tasks 3 and 8 can be parallelized after Task 2 is complete. Tasks 4-7 are sequential.
