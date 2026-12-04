package com.example

import com.example.cleaner.SnyXCleanerEngine
import com.example.cleaner.SystemTelemetry
import org.junit.Assert.assertEquals
import org.junit.Test

class SnyXCleanerEngineTest {

  @Test
  fun formatBytes_formatsUnitsAccurately() {
    assertEquals("0 B", SnyXCleanerEngine.formatBytes(0L))
    assertEquals("512 B", SnyXCleanerEngine.formatBytes(512L))
    assertEquals("2 KB", SnyXCleanerEngine.formatBytes(2048L))
    assertEquals("1.5 MB", SnyXCleanerEngine.formatBytes(1572864L))
  }

  @Test
  fun systemTelemetry_computesFractionsSafely() {
    val empty = SystemTelemetry()
    assertEquals(0f, empty.storageUsedFraction, 0.001f)
    assertEquals(0f, empty.ramUsedFraction, 0.001f)

    val active =
      SystemTelemetry(
        totalStorageBytes = 1000L,
        freeStorageBytes = 250L,
        usedStorageBytes = 750L,
        totalRamBytes = 8000L,
        availRamBytes = 2000L,
        usedRamBytes = 6000L,
      )
    assertEquals(0.75f, active.storageUsedFraction, 0.001f)
    assertEquals(0.75f, active.ramUsedFraction, 0.001f)
  }
}
