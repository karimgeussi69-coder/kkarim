package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AppRepository

    init {
        val dao = AppDatabase.getDatabase(application).dao()
        repository = AppRepository(dao)
        seedInitialData()
    }

    // Streams of data
    val products: StateFlow<List<ProductEntity>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderEntity>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shippingAccounts: StateFlow<List<ShippingAccountEntity>> = repository.allShippingAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Feedback state for shipping connection
    private val _apiLogs = MutableStateFlow<List<String>>(emptyList())
    val apiLogs: StateFlow<List<String>> = _apiLogs.asStateFlow()

    fun logApiAction(message: String) {
        val timestamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        _apiLogs.update { listOf("[$timestamp] $message") + it.take(49) }
    }

    private fun seedInitialData() {
        viewModelScope.launch {
            // Seed shipping accounts if empty
            val accounts = repository.allShippingAccounts.first()
            if (accounts.isEmpty()) {
                repository.insertShippingAccount(ShippingAccountEntity("Yalidine Express", true, "API_KEY_YAL_9542", "USER_723", true))
                repository.insertShippingAccount(ShippingAccountEntity("ZR Express", false, "", "", false))
                repository.insertShippingAccount(ShippingAccountEntity("Nord & Sud", false, "", "", false))
                repository.insertShippingAccount(ShippingAccountEntity("Mayestro Delivery", false, "", "", false))
            }

            // Seed products if empty
            val currentProducts = repository.allProducts.first()
            if (currentProducts.isEmpty()) {
                val p1 = ProductEntity(1, "S24-SMART", "هاتف ذكي Samsung Galaxy S24 Ultra", 155000.0, 130000.0, 20)
                val p2 = ProductEntity(2, "SW-ULTRA", "ساعة ذكية Smartwatch Ultra 2", 9500.0, 6000.0, 50)
                val p3 = ProductEntity(3, "EB-PRO", "سماعات لاسلكية Wireless Earbuds Pro", 4500.0, 2200.0, 100)
                
                repository.insertProduct(p1)
                repository.insertProduct(p2)
                repository.insertProduct(p3)

                // Seed some orders to show data on launch
                val o1 = OrderEntity(
                    customerName = "عبد القادر بن عيسى",
                    customerPhone = "0661234567",
                    wilaya = "الجزائر (16)",
                    productId = 1,
                    productName = "هاتف ذكي Samsung Galaxy S24 Ultra",
                    quantity = 1,
                    totalPrice = 155000.0,
                    status = "Delivered", // تم التوصيل
                    shippingCompany = "Yalidine Express",
                    trackingNumber = "YAL-16-9584210",
                    note = "يرجى الاتصال قبل التسليم",
                    createdAt = System.currentTimeMillis() - 86400000 * 3
                )

                val o2 = OrderEntity(
                    customerName = "مريم بلقاسم",
                    customerPhone = "0550482910",
                    wilaya = "وهران (31)",
                    productId = 2,
                    productName = "ساعة ذكية Smartwatch Ultra 2",
                    quantity = 2,
                    totalPrice = 190000.0,
                    status = "Shipped", // تم الشحن
                    shippingCompany = "ZR Express",
                    trackingNumber = "ZR-31-4820194",
                    note = "الدفع عند الاستلام",
                    createdAt = System.currentTimeMillis() - 86400000 * 2
                )

                val o3 = OrderEntity(
                    customerName = "حمزة تيجاني",
                    customerPhone = "0772194850",
                    wilaya = "قسنطينة (25)",
                    productId = 3,
                    productName = "سماعات لاسلكية Wireless Earbuds Pro",
                    quantity = 1,
                    totalPrice = 4500.0,
                    status = "Returned", // مرتجع
                    shippingCompany = "Yalidine Express",
                    trackingNumber = "YAL-25-3920485",
                    note = "الزبون ألغى الطلب عند وصول الموزع",
                    createdAt = System.currentTimeMillis() - 86400000
                )

                val o4 = OrderEntity(
                    customerName = "فاطمة الزهراء",
                    customerPhone = "0699105930",
                    wilaya = "سطيف (19)",
                    productId = 3,
                    productName = "سماعات لاسلكية Wireless Earbuds Pro",
                    quantity = 1,
                    totalPrice = 4500.0,
                    status = "Pending", // قيد الانتظار
                    shippingCompany = "Yalidine Express",
                    trackingNumber = "",
                    note = "يريد التوصيل للمكتب",
                    createdAt = System.currentTimeMillis()
                )

                repository.insertOrder(o1)
                repository.insertOrder(o2)
                repository.insertOrder(o3)
                repository.insertOrder(o4)

                logApiAction("تم تهيئة التطبيق ببيانات تجريبية بنجاح.")
            }
        }
    }

    // --- Product Actions ---
    fun addProduct(sku: String, name: String, sellingPrice: Double, purchasePrice: Double, initialStock: Int) {
        viewModelScope.launch {
            val product = ProductEntity(
                sku = sku.trim().ifEmpty { "SKU-${System.currentTimeMillis().toString().takeLast(6)}" },
                name = name.trim().ifEmpty { "منتج جديد" },
                sellingPrice = sellingPrice,
                purchasePrice = purchasePrice,
                initialStock = initialStock
            )
            repository.insertProduct(product)
            logApiAction("تمت إضافة سلعة جديدة: ${product.name} (المخزون: $initialStock)")
        }
    }

    fun updateProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.updateProduct(product)
            logApiAction("تم تحديث معلومات السلعة: ${product.name}")
        }
    }

    fun deleteProduct(productId: Int, productName: String) {
        viewModelScope.launch {
            repository.deleteProductById(productId)
            logApiAction("تم حذف السلعة: $productName")
        }
    }

    // --- Order Actions ---
    fun addOrder(
        customerName: String,
        customerPhone: String,
        wilaya: String,
        productId: Int,
        productName: String,
        quantity: Int,
        totalPrice: Double,
        shippingCompany: String,
        note: String
    ) {
        viewModelScope.launch {
            val order = OrderEntity(
                customerName = customerName.trim().ifEmpty { "زبون مجهول" },
                customerPhone = customerPhone.trim().ifEmpty { "بدون هاتف" },
                wilaya = wilaya,
                productId = productId,
                productName = productName,
                quantity = quantity,
                totalPrice = totalPrice,
                status = "Pending",
                shippingCompany = shippingCompany,
                note = note.trim()
            )
            repository.insertOrder(order)
            logApiAction("تم إنشاء طلب جديد للزبون: ${order.customerName} بقيمة ${order.totalPrice} دج")
        }
    }

    fun deleteOrder(orderId: Int) {
        viewModelScope.launch {
            repository.deleteOrderById(orderId)
            logApiAction("تم حذف الطلب رقم: #$orderId")
        }
    }

    // --- Shipping Connection & Webhook Simulation ---
    fun updateShippingAccount(companyName: String, isConnected: Boolean, apiKey: String, userId: String) {
        viewModelScope.launch {
            val account = ShippingAccountEntity(
                companyName = companyName,
                isConnected = isConnected,
                apiKey = apiKey,
                userId = userId,
                webhookActive = isConnected
            )
            repository.insertShippingAccount(account)
            if (isConnected) {
                logApiAction("تم تفعيل الربط البرمجي (API) بنجاح مع شركة الشحن: $companyName")
            } else {
                logApiAction("تم إلغاء الربط البرمجي مع شركة الشحن: $companyName")
            }
        }
    }

    // Connects order to carrier API
    fun shipOrderWithCompany(orderId: Int, companyPrefix: String) {
        viewModelScope.launch {
            val order = repository.getOrderById(orderId) ?: return@launch
            val account = repository.getShippingAccountByName(order.shippingCompany)
            
            if (account == null || !account.isConnected) {
                logApiAction("❌ فشل الشحن الرقمي المباشر: يرجى ربط حسابك بـ ${order.shippingCompany} أولاً من الإعدادات!")
                return@launch
            }

            logApiAction("🌐 جاري الاتصال بخوادم شركة ${order.shippingCompany} ...")
            
            // Artificial network lag simulation for immersive experience
            kotlinx.coroutines.delay(1200)

            val wilayaCode = order.wilaya.filter { it.isDigit() }.ifEmpty { "16" }
            val randomNum = (1000000..9999999).random()
            
            val companyCode = when (order.shippingCompany) {
                "Yalidine Express" -> "YAL"
                "ZR Express" -> "ZR"
                "Nord & Sud" -> "NDS"
                else -> "MYS"
            }
            val trackingNumber = "$companyCode-$wilayaCode-$randomNum"

            val updatedOrder = order.copy(
                status = "Shipped",
                trackingNumber = trackingNumber
            )
            repository.updateOrder(updatedOrder)

            logApiAction("✅ تم تهيئة الطرد بنجاح وإصدار ورقة الشحن (Bordereau)!")
            logApiAction("📦 شركة الاستلام: ${order.shippingCompany} | رقم التتبع: $trackingNumber")
            logApiAction("📡 استجابة API (201 Created): {\"status\":\"success\",\"tracking\":\"$trackingNumber\",\"wilaya_code\":\"$wilayaCode\",\"price_to_collect\":${order.totalPrice}}")
        }
    }

    // Simulated Webhook Action (Merchant changes delivery status as if the delivery company updated it)
    fun simulateCarrierProgress(orderId: Int, newStatus: String) {
        viewModelScope.launch {
            val order = repository.getOrderById(orderId) ?: return@launch
            val previousStatus = order.status
            val updatedOrder = order.copy(status = newStatus)
            repository.updateOrder(updatedOrder)

            val arabicStatus = when (newStatus) {
                "Pending" -> "قيد الانتظار"
                "Shipped" -> "تم شحن الطرد"
                "Delivered" -> "تم التوصيل للزبون 🎉"
                "Returned" -> "السلعة مرتجعة (فشل التوصيل) 🔄"
                "Cancelled" -> "ملغي"
                else -> newStatus
            }

            logApiAction("🔔 [محاكاة Webhook من ${order.shippingCompany}]: تم تحديث الطلب #$orderId إلى [$arabicStatus]")
            
            // Adjust log explanation based on status change
            if (newStatus == "Delivered") {
                logApiAction("💰 زيادة المبيعات المؤكدة لـ '${order.productName}' بمقدار ${order.quantity} وحدات.")
            } else if (newStatus == "Returned") {
                logApiAction("🔄 إعادة السلعة '${order.productName}' لقسم المرتجعات لإعادة دمجها في المخزون المتوفر.")
            }
        }
    }
}
