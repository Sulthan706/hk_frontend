package com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.activity.mr

import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.ActivityDeliveryOrderBinding
import com.hkapps.hygienekleen.databinding.DialogApproveRejectBinding
import com.hkapps.hygienekleen.features.features_management.homescreen.home.ui.activity.HomeManagementActivity
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.ItemPengawasData
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.RequestItemArrive
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.adapter.DeliveryOrderAdapter
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.viewmodel.HomeViewModel
import com.hkapps.hygienekleen.pref.CarefastOperationPref
import com.hkapps.hygienekleen.pref.CarefastOperationPrefConst
import com.hkapps.hygienekleen.utils.CommonUtils
import com.hkapps.hygienekleen.utils.setupEdgeToEdge
import java.util.Calendar

class DeliveryOrderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDeliveryOrderBinding

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private lateinit var deliveryOrderAdapter: DeliveryOrderAdapter

    private val approveTabData = mutableListOf<ItemPengawasData>()
    private val deliveryOrder = mutableListOf<ItemPengawasData>()

    private val userProjectCode =
        CarefastOperationPref.loadString(CarefastOperationPrefConst.USER_PROJECT_CODE, "")

    private val projectCode = CarefastOperationPref.loadString(CarefastOperationPrefConst.PROJECT_ID_PROJECT_MANAGEMENT, "")
    private val userId = CarefastOperationPref.loadInt(CarefastOperationPrefConst.USER_ID, 0)

    companion object {
        private const val TAB_APPROVE = 0
        private const val TAB_HISTORY = 1
    }

    private val homeViewModel by viewModels<HomeViewModel>()

    private var currentTab = TAB_APPROVE
    private var isDataLoaded = booleanArrayOf(false, false)
    private var loadingDialog: Dialog? = null

    private var isManagement : Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeliveryOrderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupEdgeToEdge(binding.root, binding.statusBarBackground)
        isManagement = intent.getStringExtra("management") == "approve"

        initView()
        setupTabs()
        observeViewModel()
        loadTabData(TAB_APPROVE)

        if(intent.getStringExtra("management") == "do"){
            binding.clBottomCreateScheduleManagement.visibility = View.GONE
            binding.appBarMr.tvAppbarTitle.text = "Delivery Order"
        }else if(intent.getStringExtra("management") == "approve"){
            binding.appBarMr.tvAppbarTitle.text = "Approve MR OPS"
        }else{
            binding.appBarMr.tvAppbarTitle.text = "Delivery Order"
        }

    }

    private fun initView() {
        binding.apply {
            appBarMr.ivAppbarBack.setOnClickListener {
                onBackPressedCallback.handleOnBackPressed()
            }
            onBackPressedDispatcher.addCallback(onBackPressedCallback)

            // ✅ INISIALISASI ADAPTER SEKALI SAJA DI SINI
            deliveryOrderAdapter = DeliveryOrderAdapter(mutableListOf())

            // ✅ SET LISTENER UNTUK UPDATE TOTAL SECARA REALTIME
            deliveryOrderAdapter.setOnSelectionChangedListener { totalSelected ->
                binding.tvTotalMp.text = totalSelected.toString()
            }
            rvRequestMp.apply {
                layoutManager = LinearLayoutManager(this@DeliveryOrderActivity)
                adapter = deliveryOrderAdapter
            }

            // Setup button submit
            btnSubmitCreateScheduleManagement.setOnClickListener {
                if (currentTab == TAB_APPROVE) {
                    val selectedIds = deliveryOrderAdapter.getSelectedIds()

                    if (selectedIds.isEmpty()) {
                        Toast.makeText(
                            this@DeliveryOrderActivity,
                            "Pilih minimal satu item terlebih dahulu",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }

                    showConfirmationDialog(selectedIds)
                }
            }
        }
    }

    private fun setupTabs() {
        binding.apply {
            // Setup tab click listeners
            tabUsed.setOnClickListener {
                if (currentTab != TAB_APPROVE) switchTab(TAB_APPROVE)
            }

            tabHistory.setOnClickListener {
                if (currentTab != TAB_HISTORY) switchTab(TAB_HISTORY)
            }

            // Set initial tab state
            updateTabUI(TAB_APPROVE)
        }
    }

    private fun updateTabUI(activeTab: Int) {
        binding.apply {
            // Reset semua tab
            tabUsed.setBackgroundResource(android.R.color.transparent)
            tabUsed.setTextColor(ContextCompat.getColor(this@DeliveryOrderActivity, R.color.black2))

            tabHistory.setBackgroundResource(android.R.color.transparent)
            tabHistory.setTextColor(
                ContextCompat.getColor(
                    this@DeliveryOrderActivity,
                    R.color.black2
                )
            )

            when (activeTab) {
                TAB_APPROVE -> {
                    tabUsed.setBackgroundResource(R.drawable.tab_selected_background)
                    tabUsed.setTextColor(
                        ContextCompat.getColor(
                            this@DeliveryOrderActivity,
                            R.color.white
                        )
                    )
                    btnSubmitCreateScheduleManagement.text = "Approve"
                    clBottomCreateScheduleManagement.visibility = View.VISIBLE
                }

                TAB_HISTORY -> {
                    tabHistory.setBackgroundResource(R.drawable.tab_selected_background)
                    tabHistory.setTextColor(
                        ContextCompat.getColor(
                            this@DeliveryOrderActivity,
                            R.color.white
                        )
                    )
                }
            }
        }
    }

    private fun switchTab(tabIndex: Int) {
        if (currentTab == tabIndex) return

        currentTab = tabIndex
        updateTabUI(tabIndex)

        // Load data jika belum pernah di-load
        if (!isDataLoaded[tabIndex]) {
            loadTabData(tabIndex)
        } else {
            // Tampilkan data yang sudah ada sesuai tab
            displayCurrentTabData()
        }
    }

    private fun loadTabData(tabIndex: Int) {
        when (tabIndex) {
            TAB_APPROVE -> {
                // Data sudah ada dari intent atau load dari API
                if (approveTabData.isEmpty()) {
                    val calendar = Calendar.getInstance()
                    val currentMonth =
                        calendar.get(Calendar.MONTH) + 1 // +1 karena Calendar.MONTH dimulai dari 0
                    val currentYear = calendar.get(Calendar.YEAR)

                    if(isManagement){
                        homeViewModel.getListItemApproveOps(
                            userProjectCode.ifBlank { projectCode },
                            currentMonth,
                            currentYear
                        )
                    }else{
                        homeViewModel.getListItemApproveOA(
                            userProjectCode.ifBlank { projectCode },
                            currentMonth,
                            currentYear
                        )
                    }
                } else {
                    isDataLoaded[TAB_APPROVE] = true
                    hideLoading()
                    displayCurrentTabData()
                }
            }

            TAB_HISTORY -> {
                // Load history dari API
                homeViewModel.getListItemOutStanding(
                    userProjectCode.ifBlank { projectCode },
                )
            }
        }
    }

    private fun displayCurrentTabData() {
        val currentData = when (currentTab) {
            TAB_APPROVE -> approveTabData
            TAB_HISTORY -> deliveryOrder
            else -> mutableListOf()
        }

        // ✅ UPDATE DATA ADAPTER
        deliveryOrderAdapter.updateData(currentData)
    }

    private fun observeViewModel() {
        homeViewModel.listItemApproveOA.observe(this) { response ->
            hideLoading()

            if (response.code == 200) {
                approveTabData.clear()
                approveTabData.addAll(response.data)
                isDataLoaded[TAB_APPROVE] = true

                // ✅ HANYA UPDATE DATA, JANGAN BUAT ADAPTER BARU
                if (currentTab == TAB_APPROVE) {
                    deliveryOrderAdapter.updateData(approveTabData)
                }
            } else {
                Toast.makeText(this, "Failed to load data", Toast.LENGTH_SHORT).show()
            }
        }

        homeViewModel.listItemApproveOPS.observe(this) { response ->
            hideLoading()

            if (response.code == 200) {
                approveTabData.clear()
                approveTabData.addAll(response.data)
                isDataLoaded[TAB_APPROVE] = true

                // ✅ HANYA UPDATE DATA, JANGAN BUAT ADAPTER BARU
                if (currentTab == TAB_APPROVE) {
                    deliveryOrderAdapter.updateData(approveTabData)
                }
            } else {
                Toast.makeText(this, "Failed to load data", Toast.LENGTH_SHORT).show()
            }
        }

        homeViewModel.createMRResponse.observe(this) { response ->
            hideLoading()

            if (response.code == 200) {
                startActivity(Intent(this, HomeManagementActivity::class.java))
                finishAffinity()
            } else {
                Toast.makeText(this, "Failed to load data", Toast.LENGTH_SHORT).show()
            }
        }


        homeViewModel.listItemOutStanding.observe(this) { response ->
            hideLoading()

            if (response.code == 200) {
                deliveryOrder.clear()
                deliveryOrder.addAll(response.data)
                isDataLoaded[TAB_HISTORY] = true

                // ✅ HANYA UPDATE DATA, JANGAN BUAT ADAPTER BARU
                if (currentTab == TAB_HISTORY) {
                    deliveryOrderAdapter.updateData(deliveryOrder)
                    binding.tvTotalMp.text = deliveryOrderAdapter.getSelectedIds().size.toString()
                }
            } else {
                Toast.makeText(this, "Failed to load data", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showConfirmationDialog(selectedIds : List<Int>) {
        if (deliveryOrderAdapter.getSelectedIds().isEmpty()) {
            Toast.makeText(this, "No items to approve", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogBinding = DialogApproveRejectBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(false)
            .create()

        dialogBinding.linearApproved.visibility = View.VISIBLE
        dialogBinding.linearRejected.visibility = View.GONE
        dialogBinding.tvSuccessRegisMekari.text = "Create Material Request"
        dialogBinding.tvInfoBak.text =
            "Are you sure you want to create DO with ${deliveryOrderAdapter.getSelectedIds().size} items"

        dialogBinding.btnApproveReject.setOnClickListener {
            dialog.dismiss()
            showLoading("Creating delivery order...")
            val request = mutableListOf<RequestItemArrive>()
            selectedIds.map {
                request.add(RequestItemArrive(requestMaterialId = it, employeeId = userId))

            }
            if(isManagement){
                homeViewModel.approveItemArriveOps(request)
            }else{
                homeViewModel.approveItemArrive(request)
            }
        }

        dialogBinding.btnBackBakVendor.setOnClickListener {
            dialog.dismiss()
        }

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
    }

    private fun showLoading(loadingText: String) {
        loadingDialog = CommonUtils.showLoadingDialog(this, loadingText)
    }

    private fun hideLoading() {
        loadingDialog?.let { if (it.isShowing) it.cancel() }
    }
}