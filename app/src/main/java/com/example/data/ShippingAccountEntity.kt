package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shipping_accounts")
data class ShippingAccountEntity(
    @PrimaryKey val companyName: String, // e.g., "Yalidine Express", "ZR Express", "Nord & Sud", "Mayestro Delivery"
    val isConnected: Boolean = false,
    val apiKey: String = "",
    val userId: String = "",
    val webhookActive: Boolean = false
)
