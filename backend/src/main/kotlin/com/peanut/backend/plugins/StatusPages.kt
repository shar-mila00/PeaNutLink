package com.peanut.backend.plugins

import com.peanut.backend.models.ErrorResponse
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import kotlinx.serialization.SerializationException
import org.slf4j.LoggerFactory

/**
 * Custom Exception class for controlled API errors with standard HTTP Status Codes.
 */
class ApiException(
    val statusCode: HttpStatusCode,
    override val message: String
) : RuntimeException(message)

private val logger = LoggerFactory.getLogger("StatusPages")

/**
 * Installs StatusPages error handling plugin for consistent JSON error responses:
 * { "error": "message" }
 */
fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<ApiException> { call, cause ->
            call.respond(cause.statusCode, ErrorResponse(error = cause.message))
        }

        exception<SerializationException> { call, cause ->
            logger.warn("Serialization exception: ${cause.message}")
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(error = "Invalid JSON payload: ${cause.message}"))
        }

        exception<IllegalArgumentException> { call, cause ->
            logger.warn("Illegal argument exception: ${cause.message}")
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(error = cause.message ?: "Bad request"))
        }

        exception<Throwable> { call, cause ->
            logger.error("Unhandled server exception", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse(error = cause.message ?: "An unexpected error occurred"))
        }
    }
}
