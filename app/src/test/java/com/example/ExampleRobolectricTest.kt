package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.AidType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Amor no Coração", appName)
  }

  @Test
  fun `aid types enforce exact required fields`() {
    val mobilityTypes = listOf(
      AidType.CADEIRA_RODAS,
      AidType.CADEIRA_HIGIENICA,
      AidType.MULETAS,
      AidType.ANDADORES,
      AidType.CAMA_HOSPITALAR,
    )
    mobilityTypes.forEach { type ->
      assertTrue(type.requiresAddress)
      assertTrue(type.requiresPhone)
      assertTrue(type.requiresWeight)
      assertTrue(type.requiresRgFrontPhoto)
      assertFalse(type.requiresAmputationTime)
      assertFalse(type.requiresDiaperSize)
      assertFalse(type.requiresPrescriptionPhoto)
    }

    assertTrue(AidType.PROTESE_PERNA.requiresPhone)
    assertTrue(AidType.PROTESE_PERNA.requiresAmputationTime)
    assertFalse(AidType.PROTESE_PERNA.requiresAddress)

    assertTrue(AidType.FRALDAS_GERIATRICAS.requiresAddress)
    assertTrue(AidType.FRALDAS_GERIATRICAS.requiresPhone)
    assertTrue(AidType.FRALDAS_GERIATRICAS.requiresDiaperSize)

    assertTrue(AidType.MEDICACOES.requiresAddress)
    assertTrue(AidType.MEDICACOES.requiresPrescriptionPhoto)
    assertFalse(AidType.MEDICACOES.requiresRgFrontPhoto)
  }

  @Test
  fun `admin config enforces exact authorized email`() {
    assertEquals("shoppingdosprecos@gmail.com", com.example.auth.NgoAuthConfig.ADMIN_EMAIL)
    assertFalse(com.example.auth.NgoAuthConfig.isVerifiedAdmin(null))
  }
}
