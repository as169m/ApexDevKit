package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.devkit.core.security.SecureVaultManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesApexDevKit() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Apex DevKit", context.getString(R.string.app_name))
    }

    @Test
    fun secureVaultEncryptsReadsAndDeletesSecret() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vault = SecureVaultManager(context)
        val meta = vault.putSecret("Staging Key", "API Token", "STAGING_KEY", "super-secret-value-42")
        assertEquals("STAGING_KEY", meta.referenceKey)
        assertEquals("super-secret-value-42", vault.readSecretValue(meta.id))
        assertEquals("super-secret-value-42", vault.resolveReference("STAGING_KEY"))

        vault.deleteSecret(meta.id)
        assertNull(vault.readSecretValue(meta.id))
    }
}
