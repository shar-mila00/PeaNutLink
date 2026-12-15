package com.peanut.backend.db

import com.peanut.backend.models.*
import org.jetbrains.exposed.sql.Table

/**
 * Exposed ORM Table definitions for all 15 core entities in the Peanut Supply Chain System.
 */

// 1. User Table
object UsersTable : Table("users") {
    val id = varchar("id", 36)
    val role = enumerationByName("role", 20, Role::class)
    val name = varchar("name", 100)
    val email = varchar("email", 150).uniqueIndex()
    val phone = varchar("phone", 50)
    val passwordHash = varchar("password_hash", 255)
    val profileImageUrl = varchar("profile_image_url", 255).nullable()
    val ratingAverage = double("rating_average").default(0.0)
    val ratingCount = integer("rating_count").default(0)
    val fcmToken = varchar("fcm_token", 255).nullable()

    override val primaryKey = PrimaryKey(id)
}

// 2. Contract Table
object ContractsTable : Table("contracts") {
    val id = varchar("id", 36)
    val adminId = varchar("admin_id", 36).references(UsersTable.id)
    val name = varchar("name", 150)
    val description = text("description")
    val startDate = varchar("start_date", 30)
    val endDate = varchar("end_date", 30)
    val status = enumerationByName("status", 20, ContractStatus::class)

    override val primaryKey = PrimaryKey(id)
}

// 3. ContractFarmer Table
object ContractFarmersTable : Table("contract_farmers") {
    val id = varchar("id", 36)
    val contractId = varchar("contract_id", 36).references(ContractsTable.id)
    val farmerId = varchar("farmer_id", 36).references(UsersTable.id)
    val status = enumerationByName("status", 20, MembershipStatus::class)
    val renewalRequested = bool("renewal_requested").default(false)

    override val primaryKey = PrimaryKey(id)
}

// 4. FactoryStaff Table
object FactoryStaffTable : Table("factory_staff") {
    val id = varchar("id", 36)
    val adminId = varchar("admin_id", 36).references(UsersTable.id)
    val staffId = varchar("staff_id", 36).references(UsersTable.id)
    val status = enumerationByName("status", 20, MembershipStatus::class)

    override val primaryKey = PrimaryKey(id)
}

// 5. Field Table
object FieldsTable : Table("fields") {
    val id = varchar("id", 36)
    val farmerId = varchar("farmer_id", 36).references(UsersTable.id).nullable()
    val name = varchar("name", 100)
    val areaHectares = double("area_hectares")
    val latitude = double("latitude")
    val longitude = double("longitude")
    val imageUrl = varchar("image_url", 255).nullable()
    val cultivar = varchar("cultivar", 100)
    val active = bool("active").default(true)

    override val primaryKey = PrimaryKey(id)
}

// 6. PlantingRecord Table
object PlantingRecordsTable : Table("planting_records") {
    val id = varchar("id", 36)
    val fieldId = varchar("field_id", 36).references(FieldsTable.id)
    val drillDate = varchar("drill_date", 30)
    val drillDensity = double("drill_density")

    override val primaryKey = PrimaryKey(id)
}

// 7. ChemicalRecord Table
object ChemicalRecordsTable : Table("chemical_records") {
    val id = varchar("id", 36)
    val fieldId = varchar("field_id", 36).references(FieldsTable.id)
    val product = varchar("product", 100)
    val rate = double("rate")
    val appliedOn = varchar("applied_on", 30)

    override val primaryKey = PrimaryKey(id)
}

// 8. WaterRecord Table
object WaterRecordsTable : Table("water_records") {
    val id = varchar("id", 36)
    val fieldId = varchar("field_id", 36).references(FieldsTable.id)
    val waterSource = varchar("source", 20) // RAIN | IRRIGATION
    val amountMm = double("amount_mm")
    val appliedOn = varchar("applied_on", 30)

    override val primaryKey = PrimaryKey(id)
}

// 9. TransportRequest Table
object TransportRequestsTable : Table("transport_requests") {
    val id = varchar("id", 36)
    val requestedById = varchar("requested_by_id", 36).references(UsersTable.id)
    val requestedByRole = enumerationByName("requested_by_role", 20, Role::class) // FARMER | STAFF
    val fieldId = varchar("field_id", 36).references(FieldsTable.id)
    val adminId = varchar("admin_id", 36).references(UsersTable.id)
    val driverId = varchar("driver_id", 36).references(UsersTable.id).nullable()
    val loadInfo = text("load_info")
    val status = enumerationByName("status", 20, TransportStatus::class)
    val createdAt = varchar("created_at", 30)

    override val primaryKey = PrimaryKey(id)
}

// 10. LoadEntry Table
object LoadEntriesTable : Table("load_entries") {
    val id = varchar("id", 36)
    val staffId = varchar("staff_id", 36).references(UsersTable.id)
    val transportRequestId = varchar("transport_request_id", 36).references(TransportRequestsTable.id).nullable()
    val weightKg = double("weight_kg")
    val moisturePct = double("moisture_pct")
    val grade = varchar("grade", 50)
    val createdAt = varchar("created_at", 30)

    override val primaryKey = PrimaryKey(id)
}

// 11. LoadField Join Table
object LoadFieldsTable : Table("load_fields") {
    val loadId = varchar("load_id", 36).references(LoadEntriesTable.id)
    val fieldId = varchar("field_id", 36).references(FieldsTable.id)

    override val primaryKey = PrimaryKey(loadId, fieldId)
}

// 12. Payment Table
object PaymentsTable : Table("payments") {
    val id = varchar("id", 36)
    val recipientId = varchar("recipient_id", 36).references(UsersTable.id)
    val adminId = varchar("admin_id", 36).references(UsersTable.id)
    val amount = double("amount")
    val note = text("note")
    val status = enumerationByName("status", 20, PaymentStatus::class)
    val createdAt = varchar("created_at", 30)

    override val primaryKey = PrimaryKey(id)
}

// 13. MoneyRequest Table
object MoneyRequestsTable : Table("money_requests") {
    val id = varchar("id", 36)
    val farmerId = varchar("farmer_id", 36).references(UsersTable.id)
    val adminId = varchar("admin_id", 36).references(UsersTable.id)
    val purpose = varchar("purpose", 20) // CHEMICAL | WATER
    val amount = double("amount")
    val status = enumerationByName("status", 20, MoneyRequestStatus::class)
    val createdAt = varchar("created_at", 30)

    override val primaryKey = PrimaryKey(id)
}

// 14. Rating Table
object RatingsTable : Table("ratings") {
    val id = varchar("id", 36)
    val adminId = varchar("admin_id", 36).references(UsersTable.id)
    val targetUserId = varchar("target_user_id", 36).references(UsersTable.id)
    val stars = integer("stars") // 1 to 5

    override val primaryKey = PrimaryKey(id)
}

// 15. Notification Table
object NotificationsTable : Table("notifications") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).references(UsersTable.id)
    val title = varchar("title", 150)
    val body = text("body")
    val createdAt = varchar("created_at", 30)
    val read = bool("read").default(false)

    override val primaryKey = PrimaryKey(id)
}
