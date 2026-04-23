package com.ottix.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QaTenantSlugConfigTest {

    @Test
    fun debugVariant_defaultsToVelooxForPackagedTenant() {
        assertEquals("veloox-plus", BuildConfig.DEFAULT_TENANT_SLUG)
        assertEquals("veloox-plus", BuildConfig.QA_AUTO_TENANT_SLUG)
    }
}
