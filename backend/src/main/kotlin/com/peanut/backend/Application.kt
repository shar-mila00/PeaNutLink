package com.peanut.backend

import com.peanut.backend.config.JwtConfig
import com.peanut.backend.db.DatabaseFactory
import com.peanut.backend.plugins.configureSecurity
import com.peanut.backend.plugins.configureSerialization
import com.peanut.backend.plugins.configureStatusPages
import com.peanut.backend.routes.authRoutes
import com.peanut.backend.routes.contractRoutes
import com.peanut.backend.routes.fieldRoutes
import com.peanut.backend.routes.loadRoutes
import com.peanut.backend.routes.notificationRoutes
import com.peanut.backend.routes.paymentRoutes
import com.peanut.backend.routes.profileRoutes
import com.peanut.backend.routes.reportRoutes
import com.peanut.backend.routes.transportRoutes
import com.peanut.backend.service.ContractService
import com.peanut.backend.service.FieldService
import com.peanut.backend.service.LoadService
import com.peanut.backend.service.NotificationService
import com.peanut.backend.service.PaymentService
import com.peanut.backend.service.ReportService
import com.peanut.backend.service.TransportService
import com.peanut.backend.service.UserService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.callloging.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.File

fun main(args: Array<String>): Unit = EngineMain.main(args)

fun Application.module() {
    val config = environment.config

    // 1. Initialize Database
    DatabaseFactory.init(config)

    // 2. Instantiate Services and Config
    val userService = UserService()
    val contractService = ContractService()
    val fieldService = FieldService()
    val transportService = TransportService()
    val loadService = LoadService()
    val paymentService = PaymentService()
    val notificationService = NotificationService()
    val reportService = ReportService()
    val jwtConfig = JwtConfig(config)
    val uploadDirPath = config.propertyOrNull("storage.uploadDir")?.getString() ?: "uploads"

    // Ensure upload directory exists
    val uploadFolder = File(uploadDirPath)
    if (!uploadFolder.exists()) {
        uploadFolder.mkdirs()
    }

    // Run contract expiry/notification job on startup in background
    GlobalScope.launch(Dispatchers.IO) {
        try {
            contractService.runExpiryJob()
        } catch (_: Exception) {}
    }

    // 3. Configure Plugins
    install(CORS) {
        allowMethod(HttpMethod.Options)
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Patch)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        anyHost()
    }

    install(CallLogging)
    configureSerialization()
    configureSecurity(jwtConfig)
    configureStatusPages()

    // 4. Configure Routing
    routing {
        authRoutes(userService, jwtConfig)
        profileRoutes(userService, uploadDirPath)
        contractRoutes(contractService)
        fieldRoutes(fieldService, uploadDirPath)
        transportRoutes(transportService)
        loadRoutes(loadService)
        paymentRoutes(paymentService)
        notificationRoutes(notificationService)
        reportRoutes(reportService)

        // Serve local uploaded profile images under /uploads/...
        staticFiles("/uploads", uploadFolder)
    }
}
