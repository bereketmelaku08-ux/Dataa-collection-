package com.example

import com.example.util.Formatters
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun formatBytes_producesReadableUnits() {
    assertEquals("512 B", Formatters.formatBytes(512L))
    assertEquals("1.5 KB", Formatters.formatBytes(1536L))
    assertEquals("2.00 MB", Formatters.formatBytes(2L * 1024L * 1024L))
  }
}
