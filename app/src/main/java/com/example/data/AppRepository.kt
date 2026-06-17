package com.example.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val dao: AppDao) {
    val allProducts: Flow<List<ProductEntity>> = dao.getAllProducts()
    val allOrders: Flow<List<OrderEntity>> = dao.getAllOrders()
    val allShippingAccounts: Flow<List<ShippingAccountEntity>> = dao.getAllShippingAccounts()

    suspend fun getProductById(id: Int): ProductEntity? = dao.getProductById(id)
    suspend fun insertProduct(product: ProductEntity) = dao.insertProduct(product)
    suspend fun updateProduct(product: ProductEntity) = dao.updateProduct(product)
    suspend fun deleteProductById(id: Int) = dao.deleteProductById(id)

    suspend fun getOrderById(id: Int): OrderEntity? = dao.getOrderById(id)
    fun getOrdersByStatus(status: String): Flow<List<OrderEntity>> = dao.getOrdersByStatus(status)
    fun getOrdersByProduct(productId: Int): Flow<List<OrderEntity>> = dao.getOrdersByProduct(productId)
    suspend fun insertOrder(order: OrderEntity): Long = dao.insertOrder(order)
    suspend fun updateOrder(order: OrderEntity) = dao.updateOrder(order)
    suspend fun deleteOrderById(id: Int) = dao.deleteOrderById(id)

    suspend fun getShippingAccountByName(companyName: String): ShippingAccountEntity? =
        dao.getShippingAccountByName(companyName)
    suspend fun insertShippingAccount(account: ShippingAccountEntity) =
        dao.insertShippingAccount(account)
}
