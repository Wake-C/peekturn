package app.peekturn.reader.data

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.peekturn.reader.model.LlmProfile
import app.peekturn.reader.model.ModelConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [28])
class ModelProfilePersistenceTest {
    @Test fun customGatewayAndCaseSensitiveAliasSurviveReloadAndUnrelatedSettings() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("peekturn", Context.MODE_PRIVATE).edit().clear().commit()
        context.deleteDatabase("peekturn.db")
        val profile = LlmProfile("custom-gateway", ModelConfig(name = "GatewayQA",
            endpoint = "https://gateway.example/v1", model = "vendor/DeepSeek:R1",
            apiKey = "", temperature = 0.3))
        val store = PeekturnStore(context)
        store.updateSettings { it.copy(profiles = listOf(profile), activeProfileId = profile.id) }
        val reopened = PeekturnStore(context)
        assertEquals(profile.config, reopened.settings.value.model)
        reopened.updateSettings { it.copy(accent = "UK", appTheme = "warm") }
        val restored = PeekturnStore(context).settings.value
        assertEquals(listOf(profile), restored.profiles)
        assertEquals(profile.id, restored.activeProfileId)
        assertEquals(profile.config, restored.model)
        assertEquals("UK", restored.accent)
        assertEquals("warm", restored.appTheme)
    }
}
