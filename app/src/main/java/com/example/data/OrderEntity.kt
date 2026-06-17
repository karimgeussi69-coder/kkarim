package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerName: String,
    val customerPhone: String,
    val wilaya: String,               // e.g., "الجزائر (01)", "وهران (31)"
    val productId: Int,               // linked to ProductEntity.id
    val productName: String,          // snapshot
    val quantity: Int,
    val totalPrice: Double,
    val status: String,               // "Pending" (قيد الانتظار), "Shipped" (تم الشحن), "Delivered" (تم التوصيل), "Returned" (مرتجع), "Cancelled" (ملغي)
    val shippingCompany: String,      // Yalidine Express, ZR Express, Nord & Sud, Mayestro
    val trackingNumber: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
