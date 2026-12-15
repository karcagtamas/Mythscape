package eu.karcags.mythscape.utils

import io.ktor.server.application.Application
import io.ktor.server.application.log
import io.ktor.server.routing.Route
import io.ktor.server.routing.application
import io.ktor.server.routing.route
import org.koin.core.module.Module

interface AppModule {

    fun Application.register()

    fun Route.openRoutes()

    fun Route.protectedRoutes()

    fun Route.websocketRoutes() = run { }

    fun module(): Module
}

class ModuleRegistry(private val modules: List<AppModule>) {

    fun registerAll(application: Application) {
        modules.forEach { module ->
            application.log.info("Registering ${module::class.simpleName}")
            module.run { application.register() }
        }
    }

    fun Route.openRoutesForAll() {
        modules.forEach { module ->
            application.log.info("Applying ${module::class.simpleName} open routes")
            module.run { openRoutes() }
        }
    }

    fun Route.protectedRoutesForAll() {
        modules.forEach { module ->
            application.log.info("Applying ${module::class.simpleName} protected routes")
            module.run { protectedRoutes() }
        }
    }

    fun Route.websocketRoutes() {
        modules.forEach { module ->
            application.log.info("Applying ${module::class.simpleName} websocket routes")
            module.run { websocketRoutes() }
        }
    }

    fun modules(): List<Module> {
        return modules.map { it.module() }
    }
}