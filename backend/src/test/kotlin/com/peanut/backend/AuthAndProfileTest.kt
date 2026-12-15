package com.peanut.backend

import com.peanut.backend.config.JwtConfig
import com.peanut.backend.db.*
import com.peanut.backend.models.*
import org.jetbrains.exposed.sql.insert
import com.peanut.backend.service.ContractService
import com.peanut.backend.service.FieldService
import com.peanut.backend.service.LoadService
import com.peanut.backend.service.PaymentService
import com.peanut.backend.service.TransportService
import com.peanut.backend.service.UserService
import io.ktor.server.config.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.BeforeClass
import org.junit.Test
import java.time.LocalDate
import java.util.*

class AuthAndProfileTest {

    companion object {
        private lateinit var userService: UserService
        private lateinit var contractService: ContractService
        private lateinit var fieldService: FieldService
        private lateinit var transportService: TransportService
        private lateinit var loadService: LoadService
        private lateinit var paymentService: PaymentService
        private lateinit var jwtConfig: JwtConfig

        @JvmStatic
        @BeforeClass
        fun setup() {
            val mapConfig = MapApplicationConfig().apply {
                put("db.jdbcUrl", "jdbc:h2:mem:test_db;DB_CLOSE_DELAY=-1;MODE=PostgreSQL")
                put("db.user", "sa")
                put("db.password", "")
                put("db.driver", "org.h2.Driver")
                put("jwt.secret", "test-secret-key-1234567890-test")
                put("jwt.issuer", "http://localhost:8080/")
                put("jwt.audience", "http://localhost:8080/peanut")
                put("jwt.realm", "test realm")
            }
            DatabaseFactory.init(mapConfig)
            userService = UserService()
            contractService = ContractService()
            fieldService = FieldService()
            transportService = TransportService()
            loadService = LoadService()
            paymentService = PaymentService()
            jwtConfig = JwtConfig(mapConfig)
        }
    }

    @Test
    fun testRegisterAndLoginUserOfEachRole() = runBlocking {
        val roles = listOf(Role.FARMER, Role.ADMIN, Role.STAFF, Role.DRIVER)

        for (role in roles) {
            val uniqueEmail = "test_${role.name.lowercase()}_${UUID.randomUUID()}@example.com"
            val regReq = RegisterRequest(
                name = "Test ${role.name}",
                email = uniqueEmail,
                phone = "+1234567890",
                password = "password123",
                role = role
            )

            // 1. Register
            val user = userService.registerUser(regReq)
            assertEquals(role, user.role)
            assertEquals(uniqueEmail, user.email)

            // 2. Generate JWT token
            val token = jwtConfig.generateToken(user)
            assertNotNull(token)
            assertTrue(token.isNotEmpty())

            // 3. Login
            val loginReq = LoginRequest(
                email = uniqueEmail,
                password = "password123"
            )
            val loggedInUser = userService.loginUser(loginReq)
            assertEquals(user.id, loggedInUser.id)
            assertEquals(role, loggedInUser.role)
        }
    }

    @Test
    fun testProfileUpdates() = runBlocking {
        val uniqueEmail = "update_test_${UUID.randomUUID()}@example.com"
        val user = userService.registerUser(
            RegisterRequest(
                name = "Initial Name",
                email = uniqueEmail,
                phone = "+1111111111",
                password = "password123",
                role = Role.FARMER
            )
        )

        // Update profile
        val updatedUser = userService.updateProfile(
            userId = user.id,
            request = UpdateProfileRequest(
                name = "Updated Name",
                phone = "+9999999999"
            )
        )
        assertEquals("Updated Name", updatedUser.name)
        assertEquals("+9999999999", updatedUser.phone)

        // Update FCM Token
        val withToken = userService.updateFcmToken(user.id, "sample_fcm_token_123")
        assertEquals("sample_fcm_token_123", withToken.fcmToken)
    }

    @Test
    fun testPasswordValidationAndDuplicateEmail() = runBlocking {
        val uniqueEmail = "dup_${UUID.randomUUID()}@example.com"
        userService.registerUser(
            RegisterRequest(
                name = "First User",
                email = uniqueEmail,
                phone = "+1000000000",
                password = "password123",
                role = Role.FARMER
            )
        )

        // Duplicate email attempt
        try {
            userService.registerUser(
                RegisterRequest(
                    name = "Duplicate User",
                    email = uniqueEmail,
                    phone = "+2000000000",
                    password = "password123",
                    role = Role.FARMER
                )
            )
            fail("Expected Conflict exception for duplicate email")
        } catch (e: Exception) {
            assertTrue(e.message?.contains("already registered") == true || e.message?.contains("Conflict") == true)
        }
    }

    @Test
    fun testContractWorkflowAndFactoryMembership() = runBlocking {
        val admin = userService.registerUser(
            RegisterRequest("Admin Boss", "admin_${UUID.randomUUID()}@example.com", "+11111", "password123", Role.ADMIN)
        )
        val farmer = userService.registerUser(
            RegisterRequest("Farmer Joe", "farmer_${UUID.randomUUID()}@example.com", "+22222", "password123", Role.FARMER)
        )
        val staff = userService.registerUser(
            RegisterRequest("Staff Sam", "staff_${UUID.randomUUID()}@example.com", "+33333", "password123", Role.STAFF)
        )

        val today = LocalDate.now()
        val contract = contractService.createContract(
            admin.id,
            CreateContractRequest("Peanut Season 1", "Default contract", today.toString(), today.plusDays(90).toString())
        )
        assertEquals("Peanut Season 1", contract.name)

        contractService.inviteFarmers(contract.id, admin.id, InviteFarmersRequest(listOf(farmer.id)))

        val farmerContracts = contractService.getFarmerContracts(farmer.id)
        val fc = farmerContracts[0]
        contractService.farmerRespondContract(fc.contractFarmerId, farmer.id, MembershipStatus.ACCEPTED)

        contractService.requestJoinFactory(staff.id, admin.id)
        val staffRequests = contractService.getStaffRequests(admin.id)
        contractService.respondStaffRequest(staffRequests[0].id, admin.id, MembershipStatus.ACCEPTED)

        val staffFactory = contractService.getStaffFactory(staff.id)
        assertNotNull(staffFactory)
        assertEquals(MembershipStatus.ACCEPTED, staffFactory?.status)
    }

    @Test
    fun testFieldsAndSeasonRecordsWorkflow() = runBlocking {
        val admin = userService.registerUser(
            RegisterRequest("Admin FieldTest", "admin_field_${UUID.randomUUID()}@example.com", "+12345", "password123", Role.ADMIN)
        )
        val farmer = userService.registerUser(
            RegisterRequest("Farmer FieldTest", "farmer_field_${UUID.randomUUID()}@example.com", "+54321", "password123", Role.FARMER)
        )

        val today = LocalDate.now()
        val contract = contractService.createContract(
            admin.id,
            CreateContractRequest("Field Season", "Field test contract", today.toString(), today.plusDays(60).toString())
        )
        contractService.inviteFarmers(contract.id, admin.id, InviteFarmersRequest(listOf(farmer.id)))
        val fc = contractService.getFarmerContracts(farmer.id)[0]
        contractService.farmerRespondContract(fc.contractFarmerId, farmer.id, MembershipStatus.ACCEPTED)

        val field = fieldService.createField(
            farmer.id,
            CreateFieldRequest("North Paddock", 15.5, 34.0522, -118.2437, "Runner")
        )

        fieldService.addPlantingRecord(field.id, farmer.id, PlantingRecordRequest("2025-05-01", 120.0))
        fieldService.addChemicalRecord(field.id, farmer.id, ChemicalRecordRequest("Herbicide A", 2.5, "2025-05-10"))
        fieldService.addWaterRecord(field.id, farmer.id, WaterRecordRequest("IRRIGATION", 25.0, "2025-05-15"))

        val records = fieldService.getContractFarmerRecords(contract.id, admin.id)
        assertEquals(1, records.size)
    }

    @Test
    fun testClaimFieldWorkflow() = runBlocking {
        val farmer = userService.registerUser(
            RegisterRequest("Farmer Claimer", "farmer_claim_${UUID.randomUUID()}@example.com", "+99988", "password123", Role.FARMER)
        )

        // Unassigned field created in DB
        val unassignedFieldId = UUID.randomUUID().toString()
        DatabaseFactory.dbQuery {
            FieldsTable.insert {
                it[id] = unassignedFieldId
                it[farmerId] = null
                it[name] = "Unassigned Paddock"
                it[areaHectares] = 20.0
                it[latitude] = 35.0
                it[longitude] = -119.0
                it[cultivar] = "Runner"
                it[active] = true
            }
        }

        val available = fieldService.getAvailableFields()
        assertTrue(available.any { it.id == unassignedFieldId })

        val claimed = fieldService.claimField(unassignedFieldId, farmer.id)
        assertEquals(farmer.id, claimed.farmerId)

        val updatedAvailable = fieldService.getAvailableFields()
        assertFalse(updatedAvailable.any { it.id == unassignedFieldId })
    }

    @Test
    fun testTransportWorkflow() = runBlocking {
        val admin = userService.registerUser(
            RegisterRequest("Admin Transport", "admin_trans_${UUID.randomUUID()}@example.com", "+111", "password123", Role.ADMIN)
        )
        val farmer = userService.registerUser(
            RegisterRequest("Farmer Transport", "farmer_trans_${UUID.randomUUID()}@example.com", "+222", "password123", Role.FARMER)
        )
        val driver = userService.registerUser(
            RegisterRequest("Driver Dan", "driver_trans_${UUID.randomUUID()}@example.com", "+333", "password123", Role.DRIVER)
        )

        val today = LocalDate.now()
        val contract = contractService.createContract(
            admin.id,
            CreateContractRequest("Transport Season", "Transport test", today.toString(), today.plusDays(60).toString())
        )
        contractService.inviteFarmers(contract.id, admin.id, InviteFarmersRequest(listOf(farmer.id)))
        val fc = contractService.getFarmerContracts(farmer.id)[0]
        contractService.farmerRespondContract(fc.contractFarmerId, farmer.id, MembershipStatus.ACCEPTED)

        val field = fieldService.createField(
            farmer.id,
            CreateFieldRequest("East Block", 10.0, 34.0, -118.0, "Virginia")
        )

        val req = transportService.createRequest(farmer.id, Role.FARMER, CreateTransportRequest(field.id, "10 tons raw peanuts"))
        transportService.approveRequest(req.id, admin.id, driver.id)
        transportService.acceptRequest(req.id, driver.id)
        val completed = transportService.completeRequest(req.id, driver.id)
        assertEquals(TransportStatus.COMPLETED, completed.status)
    }

    @Test
    fun testLoadIntakeAndStaffManagement() = runBlocking {
        val admin = userService.registerUser(
            RegisterRequest("Admin Load", "admin_load_${UUID.randomUUID()}@example.com", "+123", "password123", Role.ADMIN)
        )
        val staff = userService.registerUser(
            RegisterRequest("Staff Load", "staff_load_${UUID.randomUUID()}@example.com", "+456", "password123", Role.STAFF)
        )
        val farmer = userService.registerUser(
            RegisterRequest("Farmer Load", "farmer_load_${UUID.randomUUID()}@example.com", "+789", "password123", Role.FARMER)
        )

        contractService.requestJoinFactory(staff.id, admin.id)
        val staffReqs = contractService.getStaffRequests(admin.id)
        contractService.respondStaffRequest(staffReqs[0].id, admin.id, MembershipStatus.ACCEPTED)

        val f1 = fieldService.createField(farmer.id, CreateFieldRequest("Field 1", 5.0, 34.0, -118.0, "Runner"))
        val f2 = fieldService.createField(farmer.id, CreateFieldRequest("Field 2", 7.0, 34.1, -118.1, "Spanish"))

        val loadEntry = loadService.createLoad(
            staff.id,
            CreateLoadRequest(weightKg = 5000.0, moisturePct = 10.5, grade = "A", fieldIds = listOf(f1.id, f2.id))
        )
        assertEquals(5000.0, loadEntry.weightKg, 0.001)
    }

    @Test
    fun testPaymentsMoneyRequestsAndRatings() = runBlocking {
        val admin1 = userService.registerUser(
            RegisterRequest("Admin Pay 1", "admin_pay1_${UUID.randomUUID()}@example.com", "+111", "password123", Role.ADMIN)
        )
        val admin2 = userService.registerUser(
            RegisterRequest("Admin Pay 2", "admin_pay2_${UUID.randomUUID()}@example.com", "+112", "password123", Role.ADMIN)
        )
        val farmer = userService.registerUser(
            RegisterRequest("Farmer Pay", "farmer_pay_${UUID.randomUUID()}@example.com", "+222", "password123", Role.FARMER)
        )

        val today = LocalDate.now()
        val contract = contractService.createContract(
            admin1.id,
            CreateContractRequest("Pay Season", "Pay test", today.toString(), today.plusDays(60).toString())
        )
        contractService.inviteFarmers(contract.id, admin1.id, InviteFarmersRequest(listOf(farmer.id)))
        val fc = contractService.getFarmerContracts(farmer.id)[0]
        contractService.farmerRespondContract(fc.contractFarmerId, farmer.id, MembershipStatus.ACCEPTED)

        // 1. Admin creates payment for farmer -> PENDING -> PAID
        val payment = paymentService.createPayment(admin1.id, CreatePaymentRequest(farmer.id, 1000.0, "Harvest advance"))
        assertEquals(PaymentStatus.PENDING, payment.status)

        val paid = paymentService.updatePaymentStatus(payment.id, admin1.id, PaymentStatus.PAID)
        assertEquals(PaymentStatus.PAID, paid.status)

        // 2. Farmer creates money request -> APPROVED by admin
        val moneyReq = paymentService.createMoneyRequest(farmer.id, CreateMoneyRequest("CHEMICAL", 300.0))
        assertEquals(MoneyRequestStatus.PENDING, moneyReq.status)

        val approvedMoney = paymentService.updateMoneyRequestStatus(moneyReq.id, admin1.id, MoneyRequestStatus.APPROVED)
        assertEquals(MoneyRequestStatus.APPROVED, approvedMoney.status)

        // 3. Two admins rate farmer -> rating average updated (5 and 4 -> 4.5 avg, count 2)
        paymentService.upsertRating(admin1.id, RatingRequest(farmer.id, 5))
        paymentService.upsertRating(admin2.id, RatingRequest(farmer.id, 4))

        val updatedFarmer = userService.getUserById(farmer.id)
        assertNotNull(updatedFarmer)
        assertEquals(4.5, updatedFarmer?.ratingAverage ?: 0.0, 0.001)
        assertEquals(2, updatedFarmer?.ratingCount ?: 0)
    }
}
