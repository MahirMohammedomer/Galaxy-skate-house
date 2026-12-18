package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SkateRentalDatabase
import com.example.data.repository.RentalRepository
import com.example.data.sync.SyncManager
import com.example.model.AppMode
import com.example.model.BusinessSettings
import com.example.model.CartItem
import com.example.model.DayRevenue
import com.example.model.Rental
import com.example.model.RentalStats
import com.example.model.SnackItem
import com.example.model.SnackSale
import com.example.model.SyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class RentalViewModel(application: Application) : AndroidViewModel(application) {
    private val database = SkateRentalDatabase.getDatabase(application)
    val repository = RentalRepository(
        context = application,
        rentalDao = database.rentalDao(),
        settingsDao = database.settingsDao(),
        snackDao = database.snackDao()
    )
    val syncManager = SyncManager(application, repository, viewModelScope)

    // Device Authorization & Gatekeeper State
    private val authPrefs = application.getSharedPreferences("galaxy_skate_device_auth", Context.MODE_PRIVATE)
    private val _isDeviceUnlocked = MutableStateFlow(false)
    val isDeviceUnlocked: StateFlow<Boolean> = _isDeviceUnlocked.asStateFlow()

    private val _unlockError = MutableStateFlow<String?>(null)
    val unlockError: StateFlow<String?> = _unlockError.asStateFlow()

    // UI State: Mode (Staff vs Admin)
    private val _appMode = MutableStateFlow(AppMode.STAFF)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _pinDialogVisible = MutableStateFlow(false)
    val pinDialogVisible: StateFlow<Boolean> = _pinDialogVisible.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _pinPromptReason = MutableStateFlow<String?>(null)
    val pinPromptReason: StateFlow<String?> = _pinPromptReason.asStateFlow()

    // 1-Second ticker for live countdowns and real-time overdue detection
    private val _currentTime = MutableStateFlow(System.currentTimeMillis())
    val currentTime: StateFlow<Long> = _currentTime.asStateFlow()

    // Search query for active & history list
    val searchQuery = MutableStateFlow("")

    // Snacks Catalog & Sales Streams
    val snackItems: StateFlow<List<SnackItem>> = repository.allSnackItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val snackSales: StateFlow<List<SnackSale>> = repository.allSnackSales.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Active Cart for Quick Concession Sales
    private val _cart = MutableStateFlow<Map<String, CartItem>>(emptyMap())
    val cart: StateFlow<Map<String, CartItem>> = _cart.asStateFlow()

    // Raw streams
    val allRentalsFlow = repository.allRentals
    val settings: StateFlow<BusinessSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BusinessSettings()
    )

    val syncState: StateFlow<SyncState> = syncManager.syncState

    init {
        // Ticker loop: updates currentTime every second and periodically checks for expired photo retention
        viewModelScope.launch(Dispatchers.Default) {
            var counter = 0
            while (isActive) {
                delay(1000L)
                val now = System.currentTimeMillis()
                _currentTime.value = now
                counter++
                if (counter % 10 == 0) {
                    // Periodic photo retention cleanup (e.g. every 10 seconds)
                    repository.purgeExpiredPhotos()
                }
            }
        }

        // Check device authorization against current session secret
        viewModelScope.launch {
            settings.collect { currentSettings ->
                if (!currentSettings.isAccessLockEnabled) {
                    _isDeviceUnlocked.value = true
                } else {
                    val localSecret = authPrefs.getString("session_secret", null)
                    if (localSecret != null && localSecret == currentSettings.sessionSecret) {
                        _isDeviceUnlocked.value = true
                    } else {
                        _isDeviceUnlocked.value = false
                    }
                }
            }
        }
    }

    // Active rentals sorted: Overdue first (most overdue top), then by least remaining time first
    val activeRentals: StateFlow<List<Rental>> = combine(
        repository.activeRentals,
        _currentTime,
        searchQuery
    ) { rentals, now, query ->
        val filtered = if (query.isBlank()) {
            rentals
        } else {
            val q = query.lowercase().trim()
            rentals.filter {
                (it.skateNumber?.lowercase()?.contains(q) == true) ||
                (it.customerName?.lowercase()?.contains(q) == true)
            }
        }

        filtered.sortedWith(
            compareByDescending<Rental> { it.isOverdue(now) }
                .thenBy { if (it.isOverdue(now)) -it.overdueMillis(now) else it.remainingMillis(now) }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // History (Returned rentals) sorted by returnedAt desc
    val historyRentals: StateFlow<List<Rental>> = combine(
        repository.returnedRentals,
        searchQuery
    ) { rentals, query ->
        if (query.isBlank()) {
            rentals
        } else {
            val q = query.lowercase().trim()
            rentals.filter {
                (it.skateNumber?.lowercase()?.contains(q) == true) ||
                (it.customerName?.lowercase()?.contains(q) == true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Comprehensive Stats calculation: combines skate rentals + snack sales with zero double-counting
    val stats: StateFlow<RentalStats> = combine(
        repository.allRentals,
        repository.allSnackSales,
        settings,
        _currentTime
    ) { rentals, sales, settingsVal, now ->
        // Distinct records by ID to guarantee no duplicate counting
        val distinctRentals = rentals.distinctBy { it.id }
        val distinctSales = sales.distinctBy { it.id }

        val active = distinctRentals.filter { it.status == "ACTIVE" }
        val returned = distinctRentals.filter { it.status == "RETURNED" }

        val overdueCount = active.count { it.isOverdue(now) }
        val rentingCount = active.size - overdueCount
        val totalActive = active.size
        val availableCount = (settingsVal.totalSkates - totalActive).coerceAtLeast(0)

        // Today's start timestamp
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfToday = cal.timeInMillis

        // 7 days ago
        val startOfWeek = startOfToday - (6 * 86_400_000L)
        // 30 days ago
        val startOfMonth = startOfToday - (29 * 86_400_000L)

        // Today's revenue calculation
        val todayRentals = distinctRentals.filter { it.startedAt >= startOfToday }
        val todaySkateRev = todayRentals.sumOf { it.priceBirr }

        val todaySales = distinctSales.filter { it.timestamp >= startOfToday }
        val todaySnackRev = todaySales.sumOf { it.totalBirr }
        val todaySnackCount = todaySales.sumOf { it.itemsCount }

        val todayTotalRevenue = todaySkateRev + todaySnackRev

        // Weekly revenue
        val weekRentals = distinctRentals.filter { it.startedAt >= startOfWeek }
        val weekSkateRev = weekRentals.sumOf { it.priceBirr }
        val weekSales = distinctSales.filter { it.timestamp >= startOfWeek }
        val weekSnackRev = weekSales.sumOf { it.totalBirr }
        val weekTotalRevenue = weekSkateRev + weekSnackRev

        // Monthly revenue
        val monthRentals = distinctRentals.filter { it.startedAt >= startOfMonth }
        val monthSkateRev = monthRentals.sumOf { it.priceBirr }
        val monthSales = distinctSales.filter { it.timestamp >= startOfMonth }
        val monthSnackRev = monthSales.sumOf { it.totalBirr }
        val monthTotalRevenue = monthSkateRev + monthSnackRev

        val avgDuration = if (returned.isNotEmpty()) {
            returned.map { it.durationMinutes }.average().toInt()
        } else {
            settingsVal.defaultDurationMinutes
        }

        // Daily breakdown for last 7 days combining both streams
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val dailyList = mutableListOf<DayRevenue>()
        for (i in 6 downTo 0) {
            val dayCal = Calendar.getInstance()
            dayCal.timeInMillis = startOfToday - (i * 86_400_000L)
            val dayStart = dayCal.timeInMillis
            val dayEnd = dayStart + 86_400_000L

            val dayRentals = distinctRentals.filter { it.startedAt in dayStart until dayEnd }
            val daySkateRev = dayRentals.sumOf { it.priceBirr }

            val daySales = distinctSales.filter { it.timestamp in dayStart until dayEnd }
            val daySnackRev = daySales.sumOf { it.totalBirr }

            val totalRev = daySkateRev + daySnackRev
            val label = if (i == 0) "Today" else dayFormat.format(Date(dayStart))

            dailyList.add(
                DayRevenue(
                    dayLabel = label,
                    dateEpochDay = dayStart,
                    revenue = totalRev,
                    count = dayRentals.size + daySales.size,
                    skateRevenue = daySkateRev,
                    snackRevenue = daySnackRev
                )
            )
        }

        RentalStats(
            totalSkates = settingsVal.totalSkates,
            availableCount = availableCount,
            rentingCount = rentingCount,
            overdueCount = overdueCount,
            todayRevenue = todayTotalRevenue,
            todayRentalsCount = todayRentals.size,
            todaySkateRevenue = todaySkateRev,
            todaySnackRevenue = todaySnackRev,
            todaySnackCount = todaySnackCount,
            weekRevenue = weekTotalRevenue,
            weekRentalsCount = weekRentals.size,
            monthRevenue = monthTotalRevenue,
            monthRentalsCount = monthRentals.size,
            avgDurationMinutes = avgDuration,
            dailyBreakdown = dailyList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RentalStats()
    )

    // Cart Management for Snack Sales
    fun addToCart(item: SnackItem) {
        val current = _cart.value.toMutableMap()
        val existing = current[item.id]
        if (existing != null) {
            current[item.id] = existing.copy(quantity = existing.quantity + 1)
        } else {
            current[item.id] = CartItem(item, 1)
        }
        _cart.value = current
    }

    fun removeFromCart(item: SnackItem) {
        val current = _cart.value.toMutableMap()
        val existing = current[item.id] ?: return
        if (existing.quantity > 1) {
            current[item.id] = existing.copy(quantity = existing.quantity - 1)
        } else {
            current.remove(item.id)
        }
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    fun completeSnackSale(onSuccess: (SnackSale) -> Unit = {}) {
        val currentCartItems = _cart.value.values.toList()
        if (currentCartItems.isEmpty()) return

        viewModelScope.launch {
            val sale = repository.recordSnackSale(currentCartItems)
            _cart.value = emptyMap()
            syncManager.triggerSync()
            onSuccess(sale)
        }
    }

    // Snack Catalog Management (Admin)
    fun saveSnackItem(
        name: String,
        priceBirr: Double,
        category: String,
        id: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val item = SnackItem(
                id = id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                priceBirr = priceBirr,
                category = category.trim().ifBlank { "Snacks" },
                isAvailable = true
            )
            repository.saveSnackItem(item)
            onSuccess()
        }
    }

    fun deleteSnackItem(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteSnackItem(id)
            // also remove from cart if present
            val current = _cart.value.toMutableMap()
            if (current.remove(id) != null) {
                _cart.value = current
            }
            onSuccess()
        }
    }

    // Mode switching & PIN verification
    // Device Unlock & Access Control
    fun unlockDevice(code: String): Boolean {
        val current = settings.value
        val trimmed = code.trim()
        val isValidPasscode = trimmed.equals(current.appAccessPasscode.trim(), ignoreCase = true)
        val isValidPin = trimmed == current.adminPin.trim().ifBlank { "1234" }

        if (isValidPasscode || isValidPin) {
            authPrefs.edit().putString("session_secret", current.sessionSecret).apply()
            _isDeviceUnlocked.value = true
            _unlockError.value = null
            if (isValidPin) {
                _appMode.value = AppMode.ADMIN
            }
            return true
        } else {
            _unlockError.value = "Incorrect passcode or PIN. Contact ${current.ownerEmail}"
            return false
        }
    }

    fun disconnectAllSharedSessions(onComplete: (String) -> Unit = {}) {
        viewModelScope.launch {
            val newSecret = repository.disconnectAllSharedSessions()
            // Keep this device authorized by updating its local stored session secret
            authPrefs.edit().putString("session_secret", newSecret).apply()
            _isDeviceUnlocked.value = true
            onComplete(newSecret)
        }
    }

    // Mode switching & PIN verification
    fun requestSwitchToAdmin(reason: String? = null) {
        if (_appMode.value == AppMode.ADMIN) return
        _pinError.value = null
        _pinPromptReason.value = reason
        _pinDialogVisible.value = true
    }

    fun dismissPinDialog() {
        _pinDialogVisible.value = false
        _pinError.value = null
        _pinPromptReason.value = null
    }

    fun verifyPinAndSetAdmin(pin: String): Boolean {
        val currentSettings = settings.value
        val expectedPin = currentSettings.adminPin.ifBlank { "1234" }
        if (pin.trim() == expectedPin) {
            _appMode.value = AppMode.ADMIN
            _pinDialogVisible.value = false
            _pinError.value = null
            _pinPromptReason.value = null
            return true
        } else {
            _pinError.value = "Incorrect PIN."
            return false
        }
    }

    fun switchToStaff() {
        _appMode.value = AppMode.STAFF
    }

    // Rental Operations (Staff Mode)
    fun startRental(
        skateNumber: String?,
        customerName: String?,
        durationMinutes: Int = settings.value.defaultDurationMinutes,
        priceBirr: Double = settings.value.defaultPriceBirr,
        photoPath: String? = null,
        photoBase64: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.startRental(
                skateNumber = skateNumber,
                customerName = customerName,
                durationMinutes = durationMinutes,
                priceBirr = priceBirr,
                photoPath = photoPath,
                photoBase64 = photoBase64
            )
            syncManager.triggerSync()
            onSuccess()
        }
    }

    fun returnRental(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.returnRental(id)
            if (res.isSuccess) {
                syncManager.triggerSync()
                onSuccess()
            }
        }
    }

    fun togglePauseRental(rental: Rental, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = if (rental.isPaused) {
                repository.resumeRental(rental.id)
            } else {
                repository.pauseRental(rental.id)
            }
            if (res.isSuccess) {
                syncManager.triggerSync()
                onSuccess()
            }
        }
    }

    fun isSkateNumberInUse(number: String?): Boolean {
        if (number.isNullOrBlank()) return false
        val active = activeRentals.value
        return active.any { it.skateNumber?.equals(number.trim(), ignoreCase = true) == true }
    }

    fun updateSettings(newSettings: BusinessSettings) {
        viewModelScope.launch {
            repository.saveSettings(newSettings)
            syncManager.triggerSync()
        }
    }

    fun triggerSync() {
        syncManager.triggerSync()
    }

    fun testSupabaseConnection(
        candidateUrl: String,
        candidateKey: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val candidateSettings = settings.value.copy(
                customSupabaseUrl = candidateUrl,
                customSupabaseKey = candidateKey
            )
            val res = repository.testSupabaseConnection(candidateSettings)
            if (res.isSuccess) {
                onResult(true, "Successfully connected to Supabase table 'rentals'!")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Connection failed")
            }
        }
    }

    fun exportBusinessBackup(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportBusinessBackup()
            onResult(json)
        }
    }

    fun importBusinessBackup(jsonString: String, onResult: (Boolean, Int, String) -> Unit) {
        viewModelScope.launch {
            val res = repository.importBusinessBackup(jsonString)
            if (res.isSuccess) {
                val count = res.getOrDefault(0)
                syncManager.triggerSync()
                onResult(true, count, "Successfully restored $count records into history!")
            } else {
                onResult(false, 0, res.exceptionOrNull()?.message ?: "Import failed. Invalid JSON backup.")
            }
        }
    }
}
