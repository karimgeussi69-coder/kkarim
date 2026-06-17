package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val shippingAccounts by viewModel.shippingAccounts.collectAsStateWithLifecycle()
    val apiLogs by viewModel.apiLogs.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0: Dashboard, 1: Products, 2: Orders, 3: Shipping Integration

    var showAddProductDialog by remember { mutableStateOf(false) }
    var showAddOrderDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "سفير - DzShip & Stock",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.navigationBarsPadding()
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("الرئيسية", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.Inventory2, contentDescription = "Inventory") },
                    label = { Text("السلع", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Orders") },
                    label = { Text("الطلبات", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(Icons.Default.SettingsInputComponent, contentDescription = "Shipping API") },
                    label = { Text("ربط الشحن", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        },
        floatingActionButton = {
            if (activeTab == 2) {
                FloatingActionButton(
                    onClick = { showAddOrderDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_order_fab")
                ) {
                    Icon(imageVector = Icons.Default.AddShoppingCart, contentDescription = "Add Order")
                }
            } else if (activeTab == 1) {
                FloatingActionButton(
                    onClick = { showAddProductDialog = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Product")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (activeTab) {
                0 -> MainDashboardView(products, orders, apiLogs)
                1 -> ProductsInventoryView(products, orders, viewModel, showAddProductDialog) { showAddProductDialog = it }
                2 -> OrdersManagementView(orders, products, viewModel, showAddOrderDialog) { showAddOrderDialog = it }
                3 -> ShippingAccountsView(shippingAccounts, viewModel)
            }
        }
    }
}

// ==========================================
// 1. MAIN DASHBOARD VIEW
// ==========================================
@Composable
fun MainDashboardView(
    products: List<ProductEntity>,
    orders: List<OrderEntity>,
    apiLogs: List<String>
) {
    val totalOrders = orders.size
    val deliveredOrders = orders.filter { it.status == "Delivered" }
    val returnedOrders = orders.filter { it.status == "Returned" }
    val pendingOrders = orders.filter { it.status == "Pending" || it.status == "Shipped" }

    // Math summaries
    val totalSalesPrice = deliveredOrders.sumOf { it.totalPrice }
    val totalSalesCount = deliveredOrders.sumOf { it.quantity }
    val totalReturnedCount = returnedOrders.sumOf { it.quantity }

    // Calc profit: Sum over delivered orders: qty * (selling - purchase)
    var totalProfit = 0.0
    deliveredOrders.forEach { order ->
        val prod = products.find { it.id == order.productId }
        if (prod != null) {
            totalProfit += order.quantity * (prod.sellingPrice - prod.purchasePrice)
        } else {
            // fallback (30% estimated profit)
            totalProfit += order.totalPrice * 0.3
        }
    }

    val returnRate = if (totalOrders > 0) {
        (returnedOrders.size.toFloat() / totalOrders.toFloat()) * 100
    } else 0f

    val deliveryRate = if (totalOrders > 0) {
        (deliveredOrders.size.toFloat() / totalOrders.toFloat()) * 100
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Photo Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Gray)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_shipping_banner_flat),
                    contentDescription = "DZ Ship Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "مركز التحليل والتحصين 📈",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "نظام ذكي متكامل للمخزون والتوصيل",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Key Finance Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("المداخيل الكلية", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${String.format("%,.0f", totalSalesPrice)} دج", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("مبيعات مسلّمة", fontSize = 10.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE2F3E5)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = Color(0xFF2E7D32))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("الأرباح الصافية", fontSize = 11.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${String.format("%,.0f", totalProfit)} دج", fontSize = 16.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        Text("صافي الأرباح المؤكدة", fontSize = 10.sp, color = Color(0xFF2E7D32).copy(alpha = 0.7f))
                    }
                }
            }
        }

        // Orders and Products Quick Counters
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("إحصائيات السلع والطلبيات", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatChip("السلع المباعة", "$totalSalesCount", Color(0xFF1E88E5))
                        StatChip("السلع المسترجعة", "$totalReturnedCount", Color(0xFFE53935))
                        StatChip("قيد التوصيل", "${orders.filter { it.status == "Shipped" }.sumOf { it.quantity }}", Color(0xFFFDD835))
                        StatChip("إجمالي الطلبات", "$totalOrders", Color(0xFF757575))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))

                    // Percentages
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("معدل التوصيل الناجح", fontSize = 11.sp, color = Color.Gray)
                            Text("${String.format("%.1f", deliveryRate)}%", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("معدل المرتجعات (الرتور)", fontSize = 11.sp, color = Color.Gray)
                            Text("${String.format("%.1f", returnRate)}%", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                        }
                    }
                }
            }
        }

        // API logs terminal (Simulates webhook integrations and real-time outputs)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1D21)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Terminal, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نافذة اتصال شركات الشحن (API Connection)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF4CAF50))
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    if (apiLogs.isEmpty()) {
                        Text(
                            text = "لا توجد حركات شحن بعد. قم بربط شركة الشحن واضغط على (شحن تلقائي) لتتبع العمليات هنا.",
                            color = Color.LightGray.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 140.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            apiLogs.forEach { log ->
                                Text(
                                    text = log,
                                    color = if (log.contains("❌") || log.contains("Error")) Color(0xFFFF5252) else if (log.contains("✅") || log.contains("success")) Color(0xFF81C784) else Color(0xFFE0E0E0),
                                    fontSize = 11.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatChip(label: String, valStr: String, indicatorColor: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(indicatorColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(valStr, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = indicatorColor)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 10.sp, color = Color.Gray, textAlign = TextAlign.Center)
    }
}

// ==========================================
// 2. PRODUCTS INVENTORY VIEW
// ==========================================
@Composable
fun ProductsInventoryView(
    products: List<ProductEntity>,
    orders: List<OrderEntity>,
    viewModel: MainViewModel,
    showAddDialog: Boolean,
    onShowDialogChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("إدارة السلع والمخزون البديل", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("تتبع شحال بقالك سلعة في المستودع وشحال تباعت وشحال ردوها", fontSize = 12.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(16.dp))

        if (products.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_inventory),
                        contentDescription = "Empty Inventory",
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "لا توجد منتجات مسجلة في المخزن حالياً.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "أضف منتجاتك ومشترياتك الآن لتتبع الكميات المتبقية والمباعة والمسترجعة بدقة.",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { onShowDialogChange(true) }) {
                        Text("إضافة أول منتج")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(products, key = { it.id }) { product ->
                    val prodOrders = orders.filter { it.productId == product.id }
                    
                    val deliveredCount = prodOrders.filter { it.status == "Delivered" }.sumOf { it.quantity }
                    val returnedCount = prodOrders.filter { it.status == "Returned" }.sumOf { it.quantity }
                    val pendingCount = prodOrders.filter { it.status == "Pending" || it.status == "Shipped" }.sumOf { it.quantity }
                    
                    // Available / Remaining in stock logic
                    val remStock = product.initialStock - deliveredCount - pendingCount

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        product.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1
                                    )
                                    Text("رمز السلعة: ${product.sku}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                IconButton(onClick = { viewModel.deleteProduct(product.id, product.name) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(10.dp))

                            // Finance Detail
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("سعر الشراء: ${String.format("%,.0f", product.purchasePrice)} دج", fontSize = 11.sp, color = Color.Gray)
                                Text("سعر البيع: ${String.format("%,.0f", product.sellingPrice)} دج", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Quantities row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StockIndicatorCard(
                                    title = "المخزون الكلي",
                                    count = product.initialStock,
                                    bgColor = Color(0xFFECEFF1),
                                    textColor = Color(0xFF37474F),
                                    modifier = Modifier.weight(1f)
                                )
                                StockIndicatorCard(
                                    title = "المباعة (تباعت)",
                                    count = deliveredCount,
                                    bgColor = Color(0xFFE3F2FD),
                                    textColor = Color(0xFF1565C0),
                                    modifier = Modifier.weight(1f)
                                )
                                StockIndicatorCard(
                                    title = "المرتجعة (ردوها)",
                                    count = returnedCount,
                                    bgColor = Color(0xFFFFEBEE),
                                    textColor = Color(0xFFC62828),
                                    modifier = Modifier.weight(1f)
                                )
                                StockIndicatorCard(
                                    title = "المتبقية (بقاتلي)",
                                    count = remStock,
                                    bgColor = if (remStock <= 5) Color(0xFFFFF3E0) else Color(0xFFE8F5E9),
                                    textColor = if (remStock <= 5) Color(0xFFE65100) else Color(0xFF2E7D32),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Product Dialog
    if (showAddDialog) {
        AddProductDialog(
            onDismiss = { onShowDialogChange(false) },
            onAdd = { sku, name, selling, purchase, stock ->
                viewModel.addProduct(sku, name, selling, purchase, stock)
                onShowDialogChange(false)
            }
        )
    }
}

@Composable
fun StockIndicatorCard(
    title: String,
    count: Int,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 9.sp, color = textColor.copy(alpha = 0.8f), maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text("$count", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textColor)
        }
    }
}

// Add Product Dialog Composable
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, Double, Double, Int) -> Unit
) {
    var sku by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var sellingPrice by remember { mutableStateOf("") }
    var purchasePrice by remember { mutableStateOf("") }
    var initialStock by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة سلعة جديدة للمستودع", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم السلعة (مثال: حذاء رياضي)") },
                    modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                )
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("رمز السلعة SKU (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sellingPrice,
                    onValueChange = { sellingPrice = it },
                    label = { Text("سعر البيع (دج)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("product_selling_price_input")
                )
                OutlinedTextField(
                    value = purchasePrice,
                    onValueChange = { purchasePrice = it },
                    label = { Text("سعر الشراء الكلفة (دج)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = initialStock,
                    onValueChange = { initialStock = it },
                    label = { Text("الكمية المضافة للمخزون") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("product_stock_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sellVal = sellingPrice.toDoubleOrNull() ?: 0.0
                    val purchVal = purchasePrice.toDoubleOrNull() ?: 0.0
                    val stockVal = initialStock.toIntOrNull() ?: 0
                    if (name.isNotEmpty() && sellVal > 0) {
                        onAdd(sku, name, sellVal, purchVal, stockVal)
                    }
                },
                modifier = Modifier.testTag("product_confirm_button")
            ) {
                Text("تأكيد وحفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

// ==========================================
// 3. ORDERS MANAGEMENT VIEW
// ==========================================
@Composable
fun OrdersManagementView(
    orders: List<OrderEntity>,
    products: List<ProductEntity>,
    viewModel: MainViewModel,
    showAddDialog: Boolean,
    onShowDialogChange: (Boolean) -> Unit
) {
    var filterStatus by remember { mutableStateOf("All") }
    var selectedOrderForSimulation by remember { mutableStateOf<OrderEntity?>(null) }
    var orderToPrint by remember { mutableStateOf<OrderEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("تتبع الطلبيات والتسليم الكلي", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("أرسل الطلب لشركة الشحن رقمياً وتحكم بحالة التوصيل والمردودات", fontSize = 12.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(12.dp))

        // Status filter tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterTabButton("الكل", filterStatus == "All") { filterStatus = "All" }
            FilterTabButton("قيد الانتظار", filterStatus == "Pending") { filterStatus = "Pending" }
            FilterTabButton("تم الشحن", filterStatus == "Shipped") { filterStatus = "Shipped" }
            FilterTabButton("تم التوصيل", filterStatus == "Delivered") { filterStatus = "Delivered" }
            FilterTabButton("مرتجع روتور", filterStatus == "Returned") { filterStatus = "Returned" }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val filteredOrders = if (filterStatus == "All") orders else orders.filter { it.status == filterStatus }

        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_orders),
                        contentDescription = "Empty Orders",
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "لا توجد طلبيات لتصنيف '$filterStatus' حالياً.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "قم بإنشاء طلبية جديدة بالضغط على علامة السلة (+) بالأسفل، ثم قم بربطها بشركة الشحن لتتبع حركتها تلقائياً.",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Top Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("الزبون: ${order.customerName}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("رقم الهاتف: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    Text("الولاية: ${order.wilaya}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                OrderStatusBadge(status = order.status)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(8.dp))

                            // Product details
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(order.productName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("الكمية المطلوبة: ${order.quantity} وحدات", fontSize = 11.sp, color = Color.Gray)
                                    if (order.note.isNotEmpty()) {
                                        Text("ملاحظة: ${order.note}", fontSize = 11.sp, color = Color.Gray, maxLines = 1)
                                    }
                                }
                                Text("${String.format("%,.0f", order.totalPrice)} دج", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }

                            if (order.trackingNumber.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("رقم التتبع: ${order.trackingNumber}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text("عبر: ${order.shippingCompany}", fontSize = 10.sp, color = Color.DarkGray)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Actions row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { viewModel.deleteOrder(order.id) }) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                                
                                Spacer(modifier = Modifier.width(8.dp))

                                if (order.status == "Pending") {
                                    Button(
                                        onClick = { viewModel.shipOrderWithCompany(order.id, "YAL") },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("ship_api_btn")
                                    ) {
                                        Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("شحن تلقائي عبر API 🚀", fontSize = 11.sp)
                                    }
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { orderToPrint = order },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.testTag("print_label_btn")
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("ملصق الطرد 📄", fontSize = 10.sp)
                                        }

                                        if (order.status == "Shipped") {
                                            FilledTonalButton(
                                                onClick = { selectedOrderForSimulation = order },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.SyncAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("محاكاة تقدم التوصيل 📡", fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Order Dialog
    if (showAddDialog) {
        AddOrderDialog(
            products = products,
            onDismiss = { onShowDialogChange(false) },
            onAdd = { customer, phone, wilaya, prod, qty, price, company, note ->
                viewModel.addOrder(customer, phone, wilaya, prod.id, prod.name, qty, price, company, note)
                onShowDialogChange(false)
            }
        )
    }

    // Webhook Progress Simulation Options Dialog
    if (selectedOrderForSimulation != null) {
        val order = selectedOrderForSimulation!!
        Dialog(onDismissRequest = { selectedOrderForSimulation = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("محاكاة استجابة موزع الشحن", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("اختر حالة الشحن التفاعلية لمحاكاة تحديث API الخارجي وربطه بحسابك:", fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
                    
                    Button(
                        onClick = {
                            viewModel.simulateCarrierProgress(order.id, "Delivered")
                            selectedOrderForSimulation = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        modifier = Modifier.fillMaxWidth().testTag("simulate_delivered_btn")
                    ) {
                        Text("تم التوصيل بنجاح للزبون (Delivered) 🎉", color = Color.White)
                    }

                    Button(
                        onClick = {
                            viewModel.simulateCarrierProgress(order.id, "Returned")
                            selectedOrderForSimulation = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                        modifier = Modifier.fillMaxWidth().testTag("simulate_returned_btn")
                    ) {
                        Text("مرجوع / الزبون رفض الاستلام (Returned) 🔄", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = { selectedOrderForSimulation = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إلغاء")
                    }
                }
            }
        }
    }

    if (orderToPrint != null) {
        ShippingLabelDialog(
            order = orderToPrint!!,
            onDismiss = { orderToPrint = null },
            viewModel = viewModel
        )
    }
}

@Composable
fun FilterTabButton(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.3f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(text, color = if (isSelected) Color.White else Color.Black, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun OrderStatusBadge(status: String) {
    val (text, color, textCol) = when (status) {
        "Pending" -> Triple("قيد الانتظار ⏳", Color(0xFFFFF3E0), Color(0xFFE65100))
        "Shipped" -> Triple("تم الشحن 🚛", Color(0xFFE3F2FD), Color(0xFF0D47A0))
        "Delivered" -> Triple("تم التوصيل ✅", Color(0xFFE8F5E9), Color(0xFF1B5E20))
        "Returned" -> Triple("مرتجع 🔄", Color(0xFFFFEBEE), Color(0xFFB71C1C))
        else -> Triple("ملغي ❌", Color(0xFFECEFF1), Color(0xFF37474F))
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textCol)
    }
}

// Add Order Dialog Composable
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrderDialog(
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, ProductEntity, Int, Double, String, String) -> Unit
) {
    if (products.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("تنبيه") },
            text = { Text("يرجى إضافة سلعة واحدة على الأقل قبل تسجيل الطلبيات.") },
            confirmButton = { Button(onClick = onDismiss) { Text("حسناً") } }
        )
        return
    }

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var selectedProductIndex by remember { mutableStateOf(0) }
    var quantityStr by remember { mutableStateOf("1") }
    var selectedWilaya by remember { mutableStateOf("الجزائر (16)") }
    var selectedCarrier by remember { mutableStateOf("Yalidine Express") }
    var note by remember { mutableStateOf("") }

    val selectedProduct = products[selectedProductIndex]
    val quantity = quantityStr.toIntOrNull() ?: 1
    val totalPrice = selectedProduct.sellingPrice * quantity

    val wilayas = listOf(
        "الجزائر (16)", "وهران (31)", "قسنطينة (25)", "سطيف (19)", "تيزي وزو (15)", 
        "بومرداس (35)", "البليدة (09)", "عنابة (23)", "بشار (08)", "غرداية (47)"
    )
    val shippingCompanies = listOf("Yalidine Express", "ZR Express", "Nord & Sud", "Mayestro Delivery")

    var isProdDropdownExpanded by remember { mutableStateOf(false) }
    var isWilayaDropdownExpanded by remember { mutableStateOf(false) }
    var isCarrierDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء طلب جديد", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("اسم الزبون") },
                    modifier = Modifier.fillMaxWidth().testTag("order_customer_name")
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("order_customer_phone")
                )

                // Product Dropdown Selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    ExposedDropdownMenuBox(
                        expanded = isProdDropdownExpanded,
                        onExpandedChange = { isProdDropdownExpanded = !isProdDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedProduct.name,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("السلعة المراد طلبها") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isProdDropdownExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = isProdDropdownExpanded,
                            onDismissRequest = { isProdDropdownExpanded = false }
                        ) {
                            products.forEachIndexed { idx, prod ->
                                DropdownMenuItem(
                                    text = { Text("${prod.name} (${prod.sellingPrice} دج)") },
                                    onClick = {
                                        selectedProductIndex = idx
                                        isProdDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quantityStr,
                        onValueChange = { quantityStr = it },
                        label = { Text("الكمية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("order_quantity")
                    )
                    OutlinedTextField(
                        value = "${String.format("%,.0f", totalPrice)} دج",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("سعر الإجمالي") },
                        modifier = Modifier.weight(1.5f)
                    )
                }

                // Wilaya selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    ExposedDropdownMenuBox(
                        expanded = isWilayaDropdownExpanded,
                        onExpandedChange = { isWilayaDropdownExpanded = !isWilayaDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedWilaya,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("ولاية التسليم") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isWilayaDropdownExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = isWilayaDropdownExpanded,
                            onDismissRequest = { isWilayaDropdownExpanded = false }
                        ) {
                            wilayas.forEach { wil ->
                                DropdownMenuItem(
                                    text = { Text(wil) },
                                    onClick = {
                                        selectedWilaya = wil
                                        isWilayaDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Shipping Carrier selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    ExposedDropdownMenuBox(
                        expanded = isCarrierDropdownExpanded,
                        onExpandedChange = { isCarrierDropdownExpanded = !isCarrierDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCarrier,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("شركة الشحن المزمع إسنادها") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCarrierDropdownExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = isCarrierDropdownExpanded,
                            onDismissRequest = { isCarrierDropdownExpanded = false }
                        ) {
                            shippingCompanies.forEach { name ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        selectedCarrier = name
                                        isCarrierDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة التسليم (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (customerName.isNotEmpty()) {
                        onAdd(customerName, customerPhone, selectedWilaya, selectedProduct, quantity, totalPrice, selectedCarrier, note)
                    }
                },
                modifier = Modifier.testTag("order_confirm_button")
            ) {
                Text("إضافة وحفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

// ==========================================
// 4. SHIPPING INTEGRATION SETTINGS VIEW
// ==========================================
@Composable
fun ShippingAccountsView(
    accounts: List<ShippingAccountEntity>,
    viewModel: MainViewModel
) {
    var selectedAccountForConfig by remember { mutableStateOf<ShippingAccountEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("ربط متقدم مع شركات الشحن", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("قم بربط متجرك مباشرة لتصدير طلباتك وإصدار أوراق الشحن بنقرة واحدة (محاكاة API)", fontSize = 12.sp, color = Color.Gray)

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(accounts) { account ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(2.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CloudSync,
                                    contentDescription = null,
                                    tint = if (account.isConnected) Color(0xFF2E7D32) else Color.Gray,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(account.companyName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        text = if (account.isConnected) "متصل بالشركة بالكامل ✅" else "غير مفعّل (الربط ملغي) ❌",
                                        fontSize = 11.sp,
                                        color = if (account.isConnected) Color(0xFF2E7D32) else Color.Red
                                    )
                                }
                            }
                            
                            Button(
                                onClick = { selectedAccountForConfig = account },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (account.isConnected) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = if (account.isConnected) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(if (account.isConnected) "تعديل / فصل" else "تفعيل الربط", fontSize = 11.sp)
                            }
                        }

                        if (account.isConnected) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("مفتاح API Token: ***${account.apiKey.takeLast(4).ifEmpty { "1234" }}", fontSize = 11.sp, color = Color.Gray)
                                Text("معرف المستخدم: ${account.userId.ifEmpty { "N/A" }}", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    // Configure connection dialog
    if (selectedAccountForConfig != null) {
        val account = selectedAccountForConfig!!
        var apiKey by remember { mutableStateOf(account.apiKey) }
        var userId by remember { mutableStateOf(account.userId) }
        var toggleConnection by remember { mutableStateOf(account.isConnected) }

        AlertDialog(
            onDismissRequest = { selectedAccountForConfig = null },
            title = { Text("تهيئة ربط API لـ ${account.companyName}", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("أدخل بيانات الاعتماد الممنوحة لك من شركة ${account.companyName} لتفعيل تصدير الطلبيات وتتبعها تلقائياً:", fontSize = 12.sp, color = Color.DarkGray)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حالة الربط البرمجي:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Switch(
                            checked = toggleConnection,
                            onCheckedChange = { toggleConnection = it },
                            modifier = Modifier.testTag("carrier_connect_switch")
                        )
                    }

                    if (toggleConnection) {
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("API Token Key") },
                            modifier = Modifier.fillMaxWidth().testTag("api_key_input")
                        )
                        OutlinedTextField(
                            value = userId,
                            onValueChange = { userId = it },
                            label = { Text("مُعرِّف العميل (Client ID)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateShippingAccount(account.companyName, toggleConnection, apiKey, userId)
                        selectedAccountForConfig = null
                    },
                    modifier = Modifier.testTag("carrier_save_button")
                ) {
                    Text("حفظ الإعدادات")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAccountForConfig = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun ShippingLabelDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    viewModel: MainViewModel
) {
    var isPrinting by remember { mutableStateOf(false) }
    var printDone by remember { mutableStateOf(false) }
    var isSavingImage by remember { mutableStateOf(false) }
    var saveDone by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ملصق الطرد الجاهز (Bordereau)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Subtitle Instruction
                Text(
                    text = "هذا هو الملصق الذي يُلصق فوق الطرد (الكولي) الخاص بالزبون للتوصيل مجهز تلقائياً بمعلومات الشحن والدفع COD.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )

                // Thermal Sticker Preview Area (Designed with solid flat White & Black for thermic feel)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
                        .background(Color(0xFFF7F9FC))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Actual Printable Sticker (4x6 thermal look)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Color.Black, RoundedCornerShape(4.dp)),
                        shape = RoundedCornerShape(4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Logo / Deliverer info
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = order.shippingCompany.uppercase(),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = "EXPRESS SHIPPING",
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.sp,
                                        color = Color.DarkGray
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .background(Color.Black)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "STANDARD",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            DottedLine(color = Color.Black)
                            Spacer(modifier = Modifier.height(8.dp))

                            // Simulated Barcode
                            SimulatedBarcode(modifier = Modifier.fillMaxWidth())

                            Text(
                                text = order.trackingNumber.ifEmpty { "TRK-PENDING" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))
                            DottedLine(color = Color.Black)
                            Spacer(modifier = Modifier.height(10.dp))

                            // Receiver info
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "المرسل إليه (المستلم):",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                    Text(
                                        text = order.customerName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = "الهاتف: ${order.customerPhone}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = "الولاية: ${order.wilaya}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                                
                                // Mini QR code
                                SimulatedQrCode()
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            DottedLine(color = Color.Black)
                            Spacer(modifier = Modifier.height(8.dp))

                            // Sender info & Product info
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(0.5f)) {
                                    Text(
                                        text = "المرسل:",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = Color.Gray
                                    )
                                    Text(
                                        text = "متجر سفير (DzShip)",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = Color.Black
                                    )
                                }
                                Column(modifier = Modifier.weight(0.5f)) {
                                    Text(
                                        text = "محتوى الطرد:",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = Color.Gray
                                    )
                                    Text(
                                        text = "${order.productName} (الكمية: ${order.quantity})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = Color.Black,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            DottedLine(color = Color.Black)
                            Spacer(modifier = Modifier.height(8.dp))

                            // COLLECT COD PRICE
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Black)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "مبلغ الدفع عند الاستلام (COD):",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${String.format("%,.0f", order.totalPrice)} دج",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "⚠️ يرجى من الموزّع عدم تسليم الطرد إلا بعد تحصيل كامل المبلغ.",
                                color = Color.Black,
                                fontSize = 8.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Interactive Action buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Save to Gallery
                    Button(
                        onClick = {
                            isSavingImage = true
                            // Simulate saving delay
                            viewModel.logApiAction("💾 [ملحقات النظام]: تم حفظ صورة ملصق الطرد للزبون ${order.customerName} بنجاح في معرض الصور للطباعة.")
                            isSavingImage = false
                            saveDone = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSavingImage
                    ) {
                        if (isSavingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (saveDone) "تم الحفظ بنجاح في الاستوديو! ✅" else "حفظ كصورة ملصق للزبون 💾")
                        }
                    }

                    // Simulated thermal printing
                    Button(
                        onClick = {
                            isPrinting = true
                            // Simulate Bluetooth thermal printer delay
                            viewModel.logApiAction("🖨️ [طابعة بلوتوث]: تم بنجاح إرسال الملصق للطلب #${order.id} عبر البلوتوث للطابعة الحرارية المحمولة لإصدار ملصق الكولي!")
                            isPrinting = false
                            printDone = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isPrinting
                    ) {
                        if (isPrinting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (printDone) "تمت محاكاة الطباعة الحرارية بنجاح! 🖨️" else "طباعة ملصق حراري (Bluetooth) 🖨️")
                        }
                    }

                    // Cancel / Close
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إغلاق")
                    }
                }
            }
        }
    }
}

@Composable
fun SimulatedBarcode(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(55.dp)
            .background(Color.White)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val pattern = listOf(3, 1, 4, 1, 2, 2, 1, 3, 4, 1, 2, 3, 1, 1, 4, 2, 1, 3, 2, 2, 1, 4, 3, 1, 2)
        pattern.forEachIndexed { index, width ->
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(width.dp)
                    .background(if (index % 2 == 0) Color.Black else Color.White)
            )
        }
    }
}

@Composable
fun SimulatedQrCode(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .size(45.dp)
            .background(Color.White)
            .padding(2.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        repeat(5) { r ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                repeat(5) { c ->
                    val isBlack = (r + c) % 2 == 0 || (r == 0 && c == 0) || (r == 4 && c == 4) || (r == 0 && c == 4) || (r == 4 && c == 0)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                            .padding(0.5.dp)
                            .background(if (isBlack) Color.Black else Color.White)
                    )
                }
            }
        }
    }
}

@Composable
fun DottedLine(modifier: Modifier = Modifier, color: Color = Color.Gray) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(40) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.5.dp)
                    .background(color)
            )
        }
    }
}
