package uz.tarmoqda.core.network

import kotlin.test.Test
import kotlin.test.assertEquals

class ApiEnvironmentTest {
    @Test fun explicitValuesMapToExpectedEnvironment() {
        assertEquals(ApiEnvironment.Development, ApiEnvironment.fromBuildValue("development"))
        assertEquals(ApiEnvironment.Staging, ApiEnvironment.fromBuildValue("STAGE"))
        assertEquals(ApiEnvironment.Production, ApiEnvironment.fromBuildValue("production"))
    }

    @Test fun missingOrUnknownConfigurationFailsClosedToProduction() {
        assertEquals(ApiEnvironment.Production, ApiEnvironment.fromBuildValue(null))
        assertEquals(ApiEnvironment.Production, ApiEnvironment.fromBuildValue("preview"))
    }
}
