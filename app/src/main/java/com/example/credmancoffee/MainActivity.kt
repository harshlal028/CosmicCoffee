package com.example.credmancoffee

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultCallback
import androidx.activity.viewModels
import androidx.credentials.CredentialManager
import androidx.credentials.ExperimentalDigitalCredentialApi
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.GetDigitalCredentialOption
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.tasks.Task
import com.google.android.gms.wallet.PaymentData
import com.google.android.gms.wallet.PaymentDataRequest
import com.google.android.gms.wallet.PaymentsClient
import com.google.android.gms.wallet.button.ButtonOptions
import com.google.android.gms.wallet.button.PayButton
import com.google.android.gms.wallet.contract.ApiTaskResult
import com.google.android.gms.wallet.contract.TaskResultContracts.GetPaymentDataResult
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch
import org.json.JSONException
import org.json.JSONObject


@OptIn(ExperimentalDigitalCredentialApi::class)
class MainActivity : ComponentActivity() {

  private val viewModel: OrderViewModel by viewModels()
  lateinit var googlePayButton: PayButton;
  lateinit var paymentsClient: PaymentsClient;

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_main)

    val tvTotal: TextView = findViewById(R.id.tvTotal)
    //val btnPayWithGPay: Button = findViewById(R.id.btnPayWithGPay)
    googlePayButton = findViewById(R.id.googlePayButton)
    paymentsClient = PaymentsUtil.createPaymentsClient(this)

    setupMenuItem(findViewById(R.id.itemIcedLatte), viewModel.menuItems.value!![0])
    setupMenuItem(findViewById(R.id.itemGreenSmoothie), viewModel.menuItems.value!![1])
    setupMenuItem(findViewById(R.id.itemEspressoShot), viewModel.menuItems.value!![2])

    viewModel.totalAmountFormatted.observe(this) { formattedTotal ->
      tvTotal.text = formattedTotal
    }

    viewModel.menuItems.observe(this) { items ->
      // Update quantities in UI if needed, though button clicks handle this
      updateMenuItemUI(findViewById(R.id.itemIcedLatte), items[0])
      updateMenuItemUI(findViewById(R.id.itemGreenSmoothie), items[1])
      updateMenuItemUI(findViewById(R.id.itemEspressoShot), items[2])
    }

    initializeUi()

    // btnPayWithGPay.setOnClickListener {
    //   lifecycleScope.launch {
    //     initiateGPay()
    //   }
    // }
  }

  private fun initializeUi() {
    // The Google Pay button is a layout file – take the root view
    try {
      googlePayButton.initialize(
        ButtonOptions.newBuilder()
          .setAllowedPaymentMethods(PaymentsUtil.getAllowedPaymentMethods().toString()).build()
      )
      googlePayButton.setOnClickListener(this::requestOnPaymentClick)
    } catch (e: JSONException) {
      // Keep Google Pay button hidden (consider logging this to your app analytics service)
      Log.e("Harry", "gpay button exception: "+e.message)
    }
  }

  private val paymentDataLauncher =
    registerForActivityResult<Task<PaymentData?>?, ApiTaskResult<PaymentData?>?>(
      GetPaymentDataResult(),
      ActivityResultCallback { result: ApiTaskResult<PaymentData?>? ->
        val statusCode = result!!.getStatus().getStatusCode()
        when (statusCode) {
          CommonStatusCodes.SUCCESS -> handlePaymentSuccess(result.getResult())
          CommonStatusCodes.DEVELOPER_ERROR -> handleError(
            statusCode,
            result.getStatus().getStatusMessage()
          )

          else -> handleError(
            statusCode, "Unexpected non API" +
              " exception when trying to deliver the task result to an activity!"
          )
        }
      })

  fun requestOnPaymentClick(view: View?) {
    // The price provided to the API should include taxes and shipping.
    Log.i("Harry", "Gpay clicked!")

    val (_, totalAmount) = viewModel.getCurrentOrderForGPay()
    var paymentRequestJson: JSONObject? = getJsonPayload(totalAmount.toString())
    dispatchPaymentTask(paymentRequestJson)
  }

  fun dispatchPaymentTask(paymentRequestJson: JSONObject?) {
    Log.i("Harry", "Dispatching Payment for JSON: "+paymentRequestJson)
    val paymentRequest =
      PaymentDataRequest.fromJson(paymentRequestJson.toString())

    //TODO: This can be done remotely
    // var paymentTask: Task<PaymentData> = paymentsClient.loadPaymentData(paymentRequest)
    // paymentTask.addOnCompleteListener ( paymentDataLauncher::launch)

    // ======= Sending a remote request =======
    val getDigitalCredentialOption = GetDigitalCredentialOption(paymentRequestJson.toString())
    val request = GetCredentialRequest(listOf(getDigitalCredentialOption))
    val credentialManager = CredentialManager.create(this)

    lifecycleScope.launch {
      try {
        val result: GetCredentialResponse = credentialManager.getCredential(
          context = this@MainActivity,
          request = request
        )
        // Handle successful result
        Log.i("Harry", "Credential success: $result")
        Log.i("Harry", "Credential success: ${result.credential.type}")
        Log.i("Harry", "Credential success: ${result.credential.data}")
        // In a real app, you would send the credential data to your backend
      } catch (e: GetCredentialException) {
        // Handle error
        Log.e("Harry", "Credential error", e)
      } catch (e: Exception) {
        Log.e("Harry", "Unexpected error", e)
      }
    }
  }

  fun getJsonPayload(priceLabel: String?): JSONObject? {
    val paymentDataRequestJson = PaymentsUtil.getPaymentDataRequest(priceLabel)
    return paymentDataRequestJson
  }

  private fun handlePaymentSuccess(paymentData: PaymentData?) {
    val paymentInfo = paymentData!!.toJson()
    Log.e("Harry", "Payment Success: " + paymentInfo)
  }

  private fun handleError(statusCode: Int, message: String?) {
    Log.e(
      "Harry",
      String.format(Locale.getDefault(), "Payment Failed Error code: %d, Message: %s", statusCode, message)
    )
  }

  private fun setupMenuItem(itemView: View, menuItem: MenuItem) {
    val tvItemName: TextView = itemView.findViewById(R.id.tvItemName)
    val tvItemPrice: TextView = itemView.findViewById(R.id.tvItemPrice)
    val btnRemove: ImageButton = itemView.findViewById(R.id.btnRemove)
    val btnAdd: ImageButton = itemView.findViewById(R.id.btnAdd)

    tvItemName.text = menuItem.name
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    tvItemPrice.text = format.format(menuItem.price)

    btnRemove.setOnClickListener { viewModel.updateQuantity(menuItem.id, -1) }
    btnAdd.setOnClickListener { viewModel.updateQuantity(menuItem.id, 1) }
    updateMenuItemUI(itemView, menuItem)
  }

  private fun updateMenuItemUI(itemView: View, menuItem: MenuItem) {
    val tvQuantity: TextView = itemView.findViewById(R.id.tvQuantity)
    tvQuantity.text = menuItem.quantity.toString()
  }

  private suspend fun initiateGPay() {
    val credentialManager = CredentialManager.create(this)
    val (transactionDataJson, totalAmount) = viewModel.getCurrentOrderForGPay()

    if (totalAmount <= 0) {
      Log.w("GPay", "No items selected.")
      // Optionally show a Toast to the user
      return
    }

    val requestJson = """
            {
              "merchantId": "CredmanCoffee",
              "transactionData": $transactionDataJson,
              "transactionAmount": ${"%.2f".format(totalAmount)}
            }
        """.trimIndent()

    Log.d("GPay", "Request JSON: $requestJson")

    val getDigitalCredentialOption = GetDigitalCredentialOption(requestJson)
    val request = GetCredentialRequest(listOf(getDigitalCredentialOption))

    try {
      val result: GetCredentialResponse = credentialManager.getCredential(
        context = this@MainActivity,
        request = request
      )
      // Handle successful result
      Log.i("GPay", "Credential success: ${result.credential.type}")
      // In a real app, you would send the credential data to your backend
    } catch (e: GetCredentialException) {
      // Handle error
      Log.e("GPay", "Credential error", e)
    } catch (e: Exception) {
      Log.e("GPay", "Unexpected error", e)
    }
  }
}