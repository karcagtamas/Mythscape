package eu.karcags.mythscape.modules.lsp

import org.eclipse.lsp4j.Diagnostic
import org.eclipse.lsp4j.DiagnosticSeverity
import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.Range
import kotlin.script.experimental.api.ScriptCompilationConfiguration
import kotlin.script.experimental.api.ScriptDiagnostic
import kotlin.script.experimental.host.toScriptSource
import kotlin.script.experimental.jvm.dependenciesFromCurrentContext
import kotlin.script.experimental.jvm.jvm
import kotlin.script.experimental.jvmhost.BasicJvmScriptingHost

object KotlinDslAnalyzer {

    private val scriptingHost = BasicJvmScriptingHost()
    private val compilationConfig = ScriptCompilationConfiguration {
        jvm {
            dependenciesFromCurrentContext(wholeClasspath = true)
        }
    }

    suspend fun analyzeDiagnostics(scriptText: String): List<Diagnostic> {
        val result = scriptingHost.compiler.invoke(scriptText.toScriptSource(), compilationConfig)

        return result.reports
            .filter { it.severity == ScriptDiagnostic.Severity.ERROR || it.severity == ScriptDiagnostic.Severity.WARNING }
            .mapNotNull { report ->
                val loc = report.location ?: return@mapNotNull null
                val start = Position((loc.start.line - 1).coerceAtLeast(0), (loc.start.col - 1).coerceAtLeast(0))
                val end = loc.end?.let {
                    Position((it.line - 1).coerceAtLeast(0), (it.col - 1).coerceAtLeast(0))
                } ?: Position(start.line, start.character + 1)

                val severity = if (report.severity == ScriptDiagnostic.Severity.ERROR) {
                    DiagnosticSeverity.Error
                } else {
                    DiagnosticSeverity.Warning
                }

                Diagnostic(Range(start, end), report.message, severity, "Mythscape-KTS")
            }
    }
}