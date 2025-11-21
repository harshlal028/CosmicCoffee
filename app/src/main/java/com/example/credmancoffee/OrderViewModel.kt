package com.example.credmancoffee

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.text.NumberFormat
import java.util.Locale

data class MenuItem(
  val id: String,
  val name: String,
  val price: Double,
  var quantity: Int = 0
)

class OrderViewModel : ViewModel() {
  private val _menuItems = MutableLiveData<List<MenuItem>>(
    listOf(
      MenuItem("latte", "Iced Latte", 4.50),
      MenuItem("smoothie", "Green Smoothie", 6.00),
      MenuItem("espresso", "Espresso Shot", 2.00)
    )
  )
  val menuItems: LiveData<List<MenuItem>> = _menuItems

  private val _totalAmount = MutableLiveData(0.0)
  val totalAmount: LiveData<Double> = _totalAmount

  val totalAmountFormatted: LiveData<String> = MutableLiveData<String>().apply {
    _totalAmount.observeForever { amount ->
      val format = NumberFormat.getCurrencyInstance(Locale.US)
      this.value = "Total: ${format.format(amount)}"
    }
  }

  fun updateQuantity(itemId: String, change: Int) {
    _menuItems.value?.let { items ->
      val newItems = items.map { item ->
        if (item.id == itemId) {
          val newQuantity = maxOf(0, item.quantity + change)
          item.copy(quantity = newQuantity)
        } else {
          item
        }
      }
      _menuItems.value = newItems
      calculateTotal()
    }
  }

  private fun calculateTotal() {
    _totalAmount.value = _menuItems.value?.sumOf { it.price * it.quantity } ?: 0.0
  }

  fun getCurrentOrderForGPay(): Pair<String, Double> {
    val itemsArray = _menuItems.value?.filter { it.quantity > 0 }?.joinToString(separator = ",\n") {
      """
            {
                "name": "${it.name}",
                "quantity": ${it.quantity},
                "price": ${"%.2f".format(it.price)}
            }
            """.trimIndent()
    } ?: ""

    val transactionDataJson = """
        {
            "items": [
                $itemsArray
            ],
            "currency": "USD"
        }
        """.trimIndent()

    val total = _totalAmount.value ?: 0.0
    return transactionDataJson to total
  }
}