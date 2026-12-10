package eu.karcags.mythscape.modules.lsp

import eu.karcags.mythscape.modules.lsp.routes.lspRoutes
import eu.karcags.mythscape.utils.AppModule
import io.ktor.server.application.*
import io.ktor.server.routing.*
import org.koin.core.module.Module
import org.koin.dsl.module

class LspModule : AppModule {

    override fun Application.register() {}

    override fun Route.openRoutes() {}

    override fun Route.protectedRoutes() {
        lspRoutes()
    }

    override fun module(): Module = module {}

}