package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ዳታ ሰብሳቢ", appName)
  }

  @Test
  fun `format bytes produces readable units`() {
    assertEquals("512 B", Formatters.formatBytes(512L))
    assertEquals("1.5 KB", Formatters.formatBytes(1536L))
    assertEquals("2.00 MB", Formatters.formatBytes(2L * 1024L * 1024L))
  }
}
