package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.parser.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    assertEquals("Cassette Lyrics", appName)
  }

  @Test
  fun `test lrc parser with timestamps`() {
    val lrc = """
      [ti:Test]
      [00:05.50]First Line
      [00:12.30]Second Line
    """.trimIndent()
    val lines = LrcParser.parse(lrc)
    assertEquals(2, lines.size)
    assertEquals(5500L, lines[0].startMs)
    assertEquals("First Line", lines[0].text)
    assertEquals(12300L, lines[1].startMs)
    assertEquals("Second Line", lines[1].text)
  }
}

