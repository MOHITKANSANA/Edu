package com.example.viewmodel

import android.content.Context
import com.example.data.cloud.PaymentConfig
import com.example.data.cloud.PaymentOrder
import com.example.data.cloud.UniversalPaymentRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UniversalPaymentController(
    context: Context,
    private val currentUid: String,
    private val isAdmin: Boolean,
    private val onToast: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repo = UniversalPaymentRepository(context)

    private val _config = MutableStateFlow(PaymentConfig())
    val config: StateFlow<PaymentConfig> = _config.asStateFlow()

    private val _orders = MutableStateFlow<List<PaymentOrder>>(emptyList())
    val orders: StateFlow<List<PaymentOrder>> = _orders.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    init {
        scope.launch {
            repo.observePaymentConfig().collect { _config.value = it }
        }
        scope.launch {
            repo.observePaymentOrders(isAdmin).collect { _orders.value = it }
        }
    }

    fun priceFor(itemKey: String): Int = _config.value.priceFor(itemKey)

    fun latestOrderFor(itemKey: String, uid: String = currentUid): PaymentOrder? =
        _orders.value.firstOrNull { it.itemKey == itemKey && (uid.isBlank() || it.studentUid == uid) }

    fun isItemUnlocked(itemKey: String, uid: String = currentUid): Boolean {
        if (isAdmin) return true
        val price = priceFor(itemKey)
        if (price <= 0) return true
        return _orders.value.any {
            it.itemKey == itemKey && it.studentUid == uid && it.status == "APPROVED"
        }
    }

    fun savePaymentConfig(cfg: PaymentConfig) {
        scope.launch {
            _busy.value = true
            repo.savePaymentConfig(cfg)
                .onSuccess { onToast("Payment UPI & pricing saved!") }
                .onFailure { onToast("Save failed: ${it.localizedMessage}") }
            _busy.value = false
        }
    }

    fun updateItemPrice(itemKey: String, priceInr: Int) {
        val current = _config.value.pricesMap().toMutableMap()
        if (priceInr <= 0) current.remove(itemKey) else current[itemKey] = priceInr
        val updated = _config.value.copy(pricesJson = PaymentConfig.encodePricesMap(current))
        savePaymentConfig(updated)
    }

    fun submitOrder(
        studentName: String,
        studentMobile: String,
        itemType: String,
        itemKey: String,
        itemTitle: String,
        amountInr: Int,
        utrRef: String,
        screenshotDataUrl: String,
        onDone: () -> Unit = {}
    ) {
        scope.launch {
            _busy.value = true
            repo.submitOrder(
                studentName = studentName,
                studentMobile = studentMobile,
                itemType = itemType,
                itemKey = itemKey,
                itemTitle = itemTitle,
                amountInr = amountInr,
                utrRef = utrRef,
                screenshotDataUrl = screenshotDataUrl
            )
                .onSuccess {
                    onToast("Payment screenshot submitted! Waiting for Admin approval.")
                    onDone()
                }
                .onFailure { onToast(it.localizedMessage ?: "Failed to submit payment.") }
            _busy.value = false
        }
    }

    fun reviewOrder(order: PaymentOrder, status: String, adminNote: String) {
        scope.launch {
            _busy.value = true
            repo.reviewOrder(order, status, adminNote)
                .onSuccess {
                    val label = if (status == "APPROVED") "Approved & Student Notified!" else "Marked $status"
                    onToast(label)
                }
                .onFailure { onToast("Action failed: ${it.localizedMessage}") }
            _busy.value = false
        }
    }

    fun dispose() {
        scope.cancel()
    }
}
