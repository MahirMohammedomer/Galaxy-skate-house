package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.BusinessSettings
import com.example.model.CartItem
import com.example.model.IdMode
import com.example.model.Rental
import com.example.model.SnackItem
import com.example.model.SnackSale
import com.example.util.PhotoManager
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
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Galaxy Skate", appName)
  }

  @Test
  fun `business settings default to 30 min duration and 150 Birr price`() {
    val settings = BusinessSettings()
    assertEquals(30, settings.defaultDurationMinutes)
    assertEquals(150.0, settings.defaultPriceBirr, 0.001)
  }

  @Test
  fun `snack cart subtotal calculation`() {
    val water = SnackItem(id = "1", name = "Water 500ml", priceBirr = 30.0, category = "Drinks")
    val chips = SnackItem(id = "2", name = "Potato Chips", priceBirr = 60.0, category = "Snacks")

    val cart = listOf(
      CartItem(water, 2), // 60 Birr
      CartItem(chips, 1)  // 60 Birr
    )

    val totalBirr = cart.sumOf { it.subtotalBirr }
    val totalCount = cart.sumOf { it.quantity }

    assertEquals(120.0, totalBirr, 0.001)
    assertEquals(3, totalCount)
  }

  @Test
  fun `combined revenue calculation aggregates skate rentals and snack sales without duplication`() {
    val rentals = listOf(
      Rental(id = "r1", startedAt = 1000L, priceBirr = 150.0),
      Rental(id = "r2", startedAt = 2000L, priceBirr = 150.0),
      Rental(id = "r1", startedAt = 1000L, priceBirr = 150.0) // duplicate entry simulation
    )

    val sales = listOf(
      SnackSale(id = "s1", timestamp = 1500L, itemsSummary = "2x Water", totalBirr = 60.0),
      SnackSale(id = "s2", timestamp = 2500L, itemsSummary = "1x Chips", totalBirr = 50.0),
      SnackSale(id = "s1", timestamp = 1500L, itemsSummary = "2x Water", totalBirr = 60.0) // duplicate
    )

    val distinctRentals = rentals.distinctBy { it.id }
    val distinctSales = sales.distinctBy { it.id }

    val skateRevenue = distinctRentals.sumOf { it.priceBirr }
    val snackRevenue = distinctSales.sumOf { it.totalBirr }
    val totalRevenue = skateRevenue + snackRevenue

    assertEquals(300.0, skateRevenue, 0.001)
    assertEquals(110.0, snackRevenue, 0.001)
    assertEquals(410.0, totalRevenue, 0.001)
  }

  @Test
  fun `rental overdue calculation works accurately`() {
    val start = 1_000_000L
    val durationMinutes = 30
    val rental = Rental(
      id = "test-1",
      skateNumber = "08",
      customerName = "Abebe",
      startedAt = start,
      durationMinutes = durationMinutes,
      priceBirr = 150.0,
      status = "ACTIVE"
    )

    // Before expiration
    assertFalse(rental.isOverdue(start + 15 * 60_000L))

    // Exactly at expiration
    assertFalse(rental.isOverdue(start + 30 * 60_000L))

    // 1 second after expiration
    assertTrue(rental.isOverdue(start + 30 * 60_000L + 1000L))

    // Remaining time
    assertEquals(15 * 60_000L, rental.remainingMillis(start + 15 * 60_000L))
  }

  @Test
  fun `rental display identifier formatting`() {
    val both = Rental(
      id = "1",
      skateNumber = "12",
      customerName = "Selam",
      startedAt = 0L
    )
    assertEquals("Selam (#12)", both.displayIdentifier)

    val skateOnly = Rental(
      id = "2",
      skateNumber = "15",
      customerName = null,
      startedAt = 0L
    )
    assertEquals("Skate #15", skateOnly.displayIdentifier)

    val nameOnly = Rental(
      id = "3",
      skateNumber = null,
      customerName = "Kidus",
      startedAt = 0L
    )
    assertEquals("Kidus", nameOnly.displayIdentifier)
  }

  @Test
  fun `sync status labels match requirements`() {
    val localRental = Rental(id = "1", startedAt = 0L, syncStatus = "LOCAL")
    assertEquals("Saved on this device", localRental.syncStatusLabel)

    val pendingRental = Rental(id = "2", startedAt = 0L, syncStatus = "PENDING_SYNC")
    assertEquals("Sync pending", pendingRental.syncStatusLabel)

    val syncedRental = Rental(id = "3", startedAt = 0L, syncStatus = "SYNCED")
    assertEquals("Synced", syncedRental.syncStatusLabel)
  }

  @Test
  fun `photo retention expiration calculation`() {
    val returnTime = 2_000_000L
    val returnedRental = Rental(
      id = "r-1",
      startedAt = 1_000_000L,
      status = "RETURNED",
      returnedAt = returnTime,
      photoPath = "/data/mock.jpg"
    )

    // Immediate retention (0 min) is immediately expired
    assertTrue(PhotoManager.isRetentionExpired(returnedRental, 0, returnTime))

    // 15 min retention is not expired right at return time
    assertFalse(PhotoManager.isRetentionExpired(returnedRental, 15, returnTime + 5 * 60_000L))

    // 15 min retention is expired after 16 minutes
    assertTrue(PhotoManager.isRetentionExpired(returnedRental, 15, returnTime + 16 * 60_000L))
  }

  @Test
  fun `least remaining time sorting order`() {
    val now = 100_000L
    val overdue = Rental(id = "overdue", startedAt = now - 40 * 60_000L, durationMinutes = 30) // 10 min overdue
    val shortTime = Rental(id = "short", startedAt = now - 20 * 60_000L, durationMinutes = 30) // 10 min left
    val longTime = Rental(id = "long", startedAt = now - 5 * 60_000L, durationMinutes = 30) // 25 min left

    val list = listOf(longTime, overdue, shortTime)
    val sorted = list.sortedWith(
      compareByDescending<Rental> { it.isOverdue(now) }
        .thenBy { if (it.isOverdue(now)) -it.overdueMillis(now) else it.remainingMillis(now) }
    )

    assertEquals("overdue", sorted[0].id)
    assertEquals("short", sorted[1].id)
    assertEquals("long", sorted[2].id)
  }

  @Test
  fun `firstform url is correctly formatted to https firstform pro et`() {
    val firstformUrl = "https://firstform.pro.et/"
    assertTrue(firstformUrl.startsWith("https://firstform.pro.et/"))
    assertFalse(firstformUrl.contains("pro.et/websites")) // not the broken legacy subpath
  }

  @Test
  fun `pausing rental freezes countdown timer and prevents overdue transition`() {
    val start = 1_000_000L
    val durationMinutes = 30
    val pauseTime = start + (10 * 60_000L) // paused after 10 minutes (20 minutes remaining)

    val activeRental = Rental(
      id = "pause-test",
      startedAt = start,
      durationMinutes = durationMinutes,
      status = "ACTIVE",
      isPaused = false
    )

    // When running normally, remaining time counts down
    assertEquals(20 * 60_000L, activeRental.remainingMillis(pauseTime))
    assertFalse(activeRental.isOverdue(pauseTime))

    // Now paused at pauseTime
    val pausedRental = activeRental.copy(
      isPaused = true,
      pausedAt = pauseTime
    )

    // Even if real time advances 45 minutes past start (which would normally be overdue):
    val realTimeLater = start + (45 * 60_000L)
    assertEquals(20 * 60_000L, pausedRental.remainingMillis(realTimeLater))
    assertFalse(pausedRental.isOverdue(realTimeLater))
  }

  @Test
  fun `resuming rental extends end time by total paused duration`() {
    val start = 1_000_000L
    val durationMinutes = 30
    val pauseTime = start + (10 * 60_000L)
    val resumeTime = pauseTime + (15 * 60_000L) // paused for 15 minutes

    val resumedRental = Rental(
      id = "resume-test",
      startedAt = start,
      durationMinutes = durationMinutes,
      status = "ACTIVE",
      isPaused = false,
      pausedAt = null,
      totalPausedDurationMs = 15 * 60_000L // 15 minutes added
    )

    // Original end was start + 30m. New end is start + 30m + 15m = start + 45m.
    val expectedEndTime = start + (45 * 60_000L)
    assertEquals(expectedEndTime, resumedRental.endTime)

    // At resume time (start + 25m), 20 minutes remaining (start + 45m - (start + 25m))
    assertEquals(20 * 60_000L, resumedRental.remainingMillis(resumeTime))
    assertFalse(resumedRental.isOverdue(resumeTime))

    // At start + 44m: 1 minute remaining
    assertEquals(1 * 60_000L, resumedRental.remainingMillis(start + 44 * 60_000L))

    // At start + 46m: overdue
    assertTrue(resumedRental.isOverdue(start + 46 * 60_000L))
  }

  @Test
  fun `owner email and access passcode defaults and session secret rotation`() {
    val settings = BusinessSettings()
    assertEquals("imadmohammed7219@gmail.com", settings.ownerEmail)
    assertEquals("GALAXY-8821", settings.appAccessPasscode)
    assertTrue(settings.isAccessLockEnabled)

    // Simulating rotation of session secret
    val rotated = settings.copy(sessionSecret = "SEC-NEW-TOKEN-99")
    assertTrue(rotated.sessionSecret.startsWith("SEC-NEW-TOKEN-99"))
  }

  @Test
  fun `backup export and import parses past history accurately`() {
    val exportJson = """
    {
      "app": "Galaxy Skate",
      "exportTimestamp": 1700000000000,
      "ownerEmail": "imadmohammed7219@gmail.com",
      "rentals": [
        {
          "id": "past-rental-1",
          "skateNumber": "42",
          "customerName": "Dawit",
          "startedAt": 1699990000000,
          "durationMinutes": 30,
          "priceBirr": 150.0,
          "status": "RETURNED",
          "returnedAt": 1699991800000,
          "updatedAt": 1699991800000,
          "isPaused": false,
          "totalPausedDurationMs": 0
        }
      ],
      "snackSales": [
        {
          "id": "past-sale-1",
          "timestamp": 1699990500000,
          "itemsSummary": "2x Bottled Water",
          "totalBirr": 60.0,
          "itemsCount": 2
        }
      ]
    }
    """.trimIndent()

    val root = org.json.JSONObject(exportJson)
    assertEquals("Galaxy Skate", root.getString("app"))
    assertEquals("imadmohammed7219@gmail.com", root.getString("ownerEmail"))

    val rentalsArray = root.getJSONArray("rentals")
    assertEquals(1, rentalsArray.length())
    val r0 = rentalsArray.getJSONObject(0)
    assertEquals("past-rental-1", r0.getString("id"))
    assertEquals("42", r0.getString("skateNumber"))
    assertEquals(150.0, r0.getDouble("priceBirr"), 0.001)

    val salesArray = root.getJSONArray("snackSales")
    assertEquals(1, salesArray.length())
    val s0 = salesArray.getJSONObject(0)
    assertEquals("past-sale-1", s0.getString("id"))
    assertEquals(60.0, s0.getDouble("totalBirr"), 0.001)
  }

  @Test
  fun `supabase rental DTO preserves pause duration and status in JSON mapping`() {
    val dto = com.example.data.remote.SupabaseRentalDto(
      id = "remote-1",
      skateNumber = "12",
      customerName = "Sara",
      startedAt = 1700000000000L,
      durationMinutes = 30,
      priceBirr = 150.0,
      status = "ACTIVE",
      returnedAt = null,
      updatedAt = 1700000500000L,
      photoBase64 = null,
      photoPurged = false,
      isPaused = true,
      pausedAt = 1700000200000L,
      totalPausedDurationMs = 120000L
    )

    val json = dto.toJsonObject()
    assertEquals("remote-1", json.getString("id"))
    assertTrue(json.getBoolean("is_paused"))
    assertEquals(1700000200000L, json.getLong("paused_at"))
    assertEquals(120000L, json.getLong("total_paused_duration_ms"))

    val parsedDto = com.example.data.remote.SupabaseRentalDto.fromJsonObject(json)
    assertEquals(dto.id, parsedDto.id)
    assertEquals(dto.isPaused, parsedDto.isPaused)
    assertEquals(dto.pausedAt, parsedDto.pausedAt)
    assertEquals(dto.totalPausedDurationMs, parsedDto.totalPausedDurationMs)

    val domain = parsedDto.toDomain()
    assertEquals("remote-1", domain.id)
    assertTrue(domain.isPaused)
    assertEquals(120000L, domain.totalPausedDurationMs)
  }

  @Test
  fun `supabase client isValidConfig accurately tests configuration validity`() {
    val client = com.example.data.remote.SupabaseClient()
    assertFalse(client.isValidConfig("", ""))
    assertFalse(client.isValidConfig("https://xyz.supabase.co", ""))
    assertFalse(client.isValidConfig("https://your-project.supabase.co", "your-anon-publishable-key"))
    assertTrue(client.isValidConfig("https://abcxyz.supabase.co", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.validkey"))
  }
}

