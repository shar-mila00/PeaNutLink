package com.peanut.backend.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.config.*
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory

object DatabaseFactory {
    private val logger = LoggerFactory.getLogger(DatabaseFactory::class.java)

    fun init(config: ApplicationConfig) {
        val jdbcUrl = config.propertyOrNull("db.jdbcUrl")?.getString() ?: "jdbc:postgresql://localhost:5432/peanut_db"
        val dbUser = config.propertyOrNull("db.user")?.getString() ?: "peanut_user"
        val dbPassword = config.propertyOrNull("db.password")?.getString() ?: "peanut_password"
        val dbDriver = config.propertyOrNull("db.driver")?.getString() ?: "org.postgresql.Driver"

        logger.info("Initializing database connection: driver=$dbDriver, url=$jdbcUrl")

        try {
            val hikariConfig = HikariConfig().apply {
                driverClassName = dbDriver
                this.jdbcUrl = jdbcUrl
                username = dbUser
                password = dbPassword
                maximumPoolSize = 10
                isAutoCommit = false
                transactionIsolation = "TRANSACTION_REPEATABLE_READ"
                validate()
            }
            val dataSource = HikariDataSource(hikariConfig)
            Database.connect(dataSource)
            logger.info("Successfully connected to primary database: $jdbcUrl")
        } catch (ex: Exception) {
            logger.warn("Primary database connection failed: ${ex.message}. Falling back to H2 in-memory DB for local development/testing.")
            val h2Config = HikariConfig().apply {
                driverClassName = "org.h2.Driver"
                this.jdbcUrl = "jdbc:h2:mem:peanut_fallback;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
                username = "sa"
                password = ""
                maximumPoolSize = 5
                isAutoCommit = false
                validate()
            }
            val dataSource = HikariDataSource(h2Config)
            Database.connect(dataSource)
        }

        try {
            transaction {
                SchemaUtils.create(
                    UsersTable,
                    ContractsTable,
                    ContractFarmersTable,
                    FactoryStaffTable,
                    FieldsTable,
                    PlantingRecordsTable,
                    ChemicalRecordsTable,
                    WaterRecordsTable,
                    TransportRequestsTable,
                    LoadEntriesTable,
                    LoadFieldsTable,
                    PaymentsTable,
                    MoneyRequestsTable,
                    RatingsTable,
                    NotificationsTable
                )
                logger.info("Database schema migration completed successfully for all 15 core tables.")
            }
        } catch (e: Exception) {
            logger.error("Schema creation failed!", e)
            throw e
        }
    }

    suspend fun <T> dbQuery(block: suspend Transaction.() -> T): T {
        return newSuspendedTransaction(Dispatchers.IO) { block() }
    }
}
