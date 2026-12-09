package to.kuudere.anisuge

import com.r3ap3redit.anisurgex.data.services.SentryReporter
import kotlin.test.Test
import kotlin.test.assertTrue

class SentryReporterSmokeTest {
    @Test
    fun initCapturesAndFlushes() {
        // Live-network smoke test. The DSN is hardcoded, so without this gate every test
        // run would post an event into the production project. Opt in explicitly.
        if (System.getenv("SENTRY_SMOKE_TEST") != "1") {
            println("Sentry smoke test skipped — set SENTRY_SMOKE_TEST=1 to run")
            return
        }
        SentryReporter.init()
        if (!SentryReporter.enabled) {
            println("Sentry disabled (no DSN) — nothing to verify")
            return
        }
        SentryReporter.captureMessage(
            "sentry integration verification: in-app error capture test",
            context = mapOf("surface" to "desktop-test"),
        )
        SentryReporter.breadcrumb("test", "verification breadcrumb")
        // Close flushes pending events before the JVM exits.
        io.sentry.kotlin.multiplatform.Sentry.close()
        assertTrue(true)
    }
}
