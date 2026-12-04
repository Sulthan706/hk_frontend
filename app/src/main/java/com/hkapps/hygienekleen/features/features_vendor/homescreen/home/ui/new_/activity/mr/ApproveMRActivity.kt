package com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.activity.mr

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.ActivityApproveMractivityBinding
import com.hkapps.hygienekleen.databinding.DialogApproveRejectBinding
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.CreateMaterialRequest
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.ItemMRData
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.ItemPengawasData
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.MaterialRequestSend
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.SatuanData
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.adapter.HistoryUsedMRAdapter
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.adapter.SelectedMRAdapter
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.viewmodel.HomeViewModel
import com.hkapps.hygienekleen.pref.CarefastOperationPref
import com.hkapps.hygienekleen.pref.CarefastOperationPrefConst
import com.hkapps.hygienekleen.utils.CommonUtils
import com.hkapps.hygienekleen.utils.setupEdgeToEdge

class ApproveMRActivity : AppCompatActivity() {
    private lateinit var binding: ActivityApproveMractivityBinding

    private val homeViewModel by viewModels<HomeViewModel>()
    private lateinit var selectedMRAdapter: SelectedMRAdapter

    // Data dari ChooseMRActivity
    private var typeRequest = ""
    private var selectedDate = ""
    private var monthSelected = 0
    private var yearSelected = 0
    private var projectId = ""
    private var userId = 0
    private val selectedMaterialRequests = mutableListOf<MaterialRequestSend>()

    // PISAHKAN DATA UNTUK SETIAP TAB
    private val approveTabData = mutableListOf<ItemPengawasData>()
    private val historyTabData = mutableListOf<ItemPengawasData>()

    private var isCreated = false

    private val userProjectCode = CarefastOperationPref.loadString(CarefastOperationPrefConst.USER_PROJECT_CODE,"")
    private val monthMr = CarefastOperationPref.loadInt(CarefastOperationPrefConst.MONTH_MR,0)
    private val yearMr = CarefastOperationPref.loadInt(CarefastOperationPrefConst.YEAR_MR,0)
    private val typeMr = CarefastOperationPref.loadString(CarefastOperationPrefConst.TYPE_MR,"")

    // Tab management
    companion object {
        private const val TAB_APPROVE = 0
        private const val TAB_HISTORY = 1
    }

    private var currentTab = TAB_APPROVE
    private var isDataLoaded = booleanArrayOf(false, false)
    private var loadingDialog: Dialog? = null

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            showExitConfirmationDialog()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityApproveMractivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupEdgeToEdge(binding.root, binding.statusBarBackground)

        getIntentData()
        initView()
        setupTabs()
        setObserver()

        if(CarefastOperationPref.loadBoolean(CarefastOperationPrefConst.IS_ADD_MR, false) && !isCreated) {
            binding.linearTab.visibility = View.VISIBLE
            binding.clBottomCreateScheduleManagement.visibility = View.GONE
            loadTabData(TAB_APPROVE)
        }
    }

    private fun getIntentData() {
        typeRequest = intent.getStringExtra("TYPE_REQUEST") ?: ""
        selectedDate = intent.getStringExtra("SELECTED_DATE") ?: ""
        isCreated = intent.getBooleanExtra("CREATED",false)
        monthSelected = intent.getIntExtra("MONTH_SELECTED", 0)
        yearSelected = intent.getIntExtra("YEAR_SELECTED", 0)
        projectId = intent.getStringExtra("PROJECT_ID") ?: ""
        userId = intent.getIntExtra("USER_ID", 0)

        intent.getParcelableArrayListExtra<MaterialRequestSend>("SELECTED_ITEMS")?.let {
            selectedMaterialRequests.addAll(it)
        }
        intent.getParcelableArrayListExtra<ItemPengawasData>("SELECTED_ITEMS_SHOW")?.let {
            binding.rvRequestMp.visibility = View.VISIBLE
            binding.linearEmpty.visibility = View.GONE
            binding.clBottomCreateScheduleManagement.visibility = View.VISIBLE
            approveTabData.addAll(it)
            selectedMRAdapter = SelectedMRAdapter(
                data = it, // Start dengan approve data
            )
            binding.rvRequestMp.apply {
                layoutManager = LinearLayoutManager(this@ApproveMRActivity)
                adapter = selectedMRAdapter
            }// Isi ke approveTabData
        }
    }

    private fun initView() {
        binding.apply {
            appBarCreateMP.tvAppbarTitle.text = "Material Request"
            appBarCreateMP.ivAppbarBack.setOnClickListener {
                onBackPressedCallback.handleOnBackPressed()
            }
            onBackPressedDispatcher.addCallback(onBackPressedCallback)

            tvType.setText(typeRequest.ifBlank { typeMr })
            tvDate.text = selectedDate.ifBlank { "$monthMr-$yearMr" }
            tvTotalMp.text = "${selectedMaterialRequests.size}"

            // Setup button submit
            btnSubmitCreateScheduleManagement.setOnClickListener {
                showConfirmationDialog()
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
            tabUsed.setTextColor(ContextCompat.getColor(this@ApproveMRActivity, R.color.black2))

            tabHistory.setBackgroundResource(android.R.color.transparent)
            tabHistory.setTextColor(ContextCompat.getColor(this@ApproveMRActivity, R.color.black2))

            when (activeTab) {
                TAB_APPROVE -> {
                    tabUsed.setBackgroundResource(R.drawable.tab_selected_background)
                    tabUsed.setTextColor(ContextCompat.getColor(this@ApproveMRActivity, R.color.white))
                    btnSubmitCreateScheduleManagement.text = "Approve"
                }
                TAB_HISTORY -> {
                    tabHistory.setBackgroundResource(R.drawable.tab_selected_background)
                    tabHistory.setTextColor(ContextCompat.getColor(this@ApproveMRActivity, R.color.white))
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
            showLoading(getString(R.string.loading_string_progress))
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
                    homeViewModel.getListItemApproveOA(
                        userProjectCode,
                        if(monthSelected == 0) monthMr else monthSelected,
                        if(yearSelected == 0) yearMr else yearSelected
                    )
                } else {
                    isDataLoaded[TAB_APPROVE] = true
                    hideLoading()
                    displayCurrentTabData()
                    // TAMBAHKAN INI:
                    binding.rvRequestMp.visibility = View.VISIBLE
                    binding.linearEmpty.visibility = View.GONE
                }
            }
            TAB_HISTORY -> {
                // Load history dari API
                homeViewModel.getListItemPengawas(
                    userProjectCode,
                    if(monthSelected == 0) monthMr else monthSelected,
                    if(yearSelected == 0) yearMr else yearSelected
                )
            }
        }
    }

    private fun displayCurrentTabData() {
        val currentData = when (currentTab) {
            TAB_APPROVE -> approveTabData
            TAB_HISTORY -> historyTabData
            else -> mutableListOf()
        }

        if (::selectedMRAdapter.isInitialized) {
            selectedMRAdapter.updateData(currentData)
        } else {
            selectedMRAdapter = SelectedMRAdapter(data = currentData.toMutableList())
            binding.rvRequestMp.apply {
                layoutManager = LinearLayoutManager(this@ApproveMRActivity)
                adapter = selectedMRAdapter
            }
        }
        binding.tvTotalMp.text = "${currentData.size}"

        updateRecyclerViewVisibility(currentData)
    }

    private fun setObserver() {
        // Observer untuk list item pengawas (History Tab)
        homeViewModel.listItemPengawas.observe(this) { response ->
            hideLoading()

            if (response.code == 200) {
                // Update data HISTORY saja
                historyTabData.clear()
                historyTabData.addAll(response.data)

                // Mark history tab sudah loaded
                isDataLoaded[TAB_HISTORY] = true

                // Update tampilan jika sedang di tab history
                if (currentTab == TAB_HISTORY) {
                    displayCurrentTabData()
                }
            } else {
                Toast.makeText(this, "Failed to load history", Toast.LENGTH_SHORT).show()
            }
        }

        // Observer untuk list item approve OA (Approve Tab)
        homeViewModel.listItemApproveOA.observe(this) { response ->
            hideLoading()

            if (response.code == 200) {
                // Update data APPROVE saja
                approveTabData.clear()
                approveTabData.addAll(response.data)
                // Mark approve tab sudah loaded
                isDataLoaded[TAB_APPROVE] = true

                // Update tampilan jika sedang di tab approve
                if (currentTab == TAB_APPROVE) {
                    displayCurrentTabData()
                }


            } else {
                Toast.makeText(this, "Failed to load data", Toast.LENGTH_SHORT).show()
            }
        }

        // Observer untuk create MR response
        homeViewModel.createMRResponse.observe(this) { response ->
            hideLoading()
            if (response.code == 200) {
                showSuccessDialog()
                CarefastOperationPref.saveBoolean(CarefastOperationPrefConst.IS_ADD_MR, true)
            } else {
                Toast.makeText(this, response.message ?: "Failed to create MR", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateRecyclerViewVisibility(data: List<ItemPengawasData>) {
        binding.apply {
            if (data.isNotEmpty()) {
                rvRequestMp.visibility = View.VISIBLE
                linearEmpty.visibility = View.GONE
            } else {
                rvRequestMp.visibility = View.GONE
                linearEmpty.visibility = View.VISIBLE
            }
        }
    }

    private fun showConfirmationDialog() {
        if (selectedMaterialRequests.isEmpty()) {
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
        dialogBinding.tvInfoBak.text = "Are you sure you want to create MR with ${selectedMaterialRequests.size} items for $selectedDate?"

        dialogBinding.btnApproveReject.setOnClickListener {
            dialog.dismiss()
            showLoading("Creating material request...")
            createData()
        }

        dialogBinding.btnBackBakVendor.setOnClickListener {
            dialog.dismiss()
        }

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
    }

    private fun createData() {
        val request = CreateMaterialRequest(
            projectId,
            monthSelected,
            yearSelected,
            userId,
            selectedMaterialRequests.toList()
        )

        CarefastOperationPref.saveInt(CarefastOperationPrefConst.MONTH_MR, monthSelected)
        CarefastOperationPref.saveInt(CarefastOperationPrefConst.YEAR_MR, yearSelected)
        CarefastOperationPref.saveString(CarefastOperationPrefConst.TYPE_MR, typeRequest)

        if (typeRequest == "Regular") {
            homeViewModel.createMR(request)
        } else if (typeRequest == "Susulan") {
            homeViewModel.createMRFollowUp(request)
        }
    }

    private fun showSuccessDialog() {
        val dialogBinding = DialogApproveRejectBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(false)
            .create()

        dialogBinding.linearApproved.visibility = View.VISIBLE
        dialogBinding.linearRejected.visibility = View.GONE
        dialogBinding.tvSuccessRegisMekari.text = "Success!"
        dialogBinding.tvInfoBak.text = "Material Request has been created successfully for $selectedDate"

        dialogBinding.btnApproveReject.visibility = View.GONE
        dialogBinding.btnBackBakVendor.text = "OK"
        dialogBinding.btnBackBakVendor.setOnClickListener {
            dialog.dismiss()
            approveTabData.clear()
            refreshToHistoryTab()
        }

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
    }

    private fun refreshToHistoryTab() {
        // Reset data loaded untuk history agar reload fresh data
        isDataLoaded[TAB_HISTORY] = false

        if(CarefastOperationPref.loadBoolean(CarefastOperationPrefConst.IS_ADD_MR, false)) {
            binding.linearTab.visibility = View.VISIBLE
            binding.clBottomCreateScheduleManagement.visibility = View.GONE
        }

        // Switch ke tab history
        switchTab(TAB_HISTORY)
    }

    private fun showExitConfirmationDialog() {
        val exitDialog = AlertDialog.Builder(this)
            .setTitle("Discard Changes?")
            .setMessage("Are you sure you want to exit without creating the MR?")
            .setPositiveButton("Exit") { _, _ ->
                finish()
            }
            .setNegativeButton("Stay") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        exitDialog.show()
    }

    private fun showLoading(loadingText: String) {
        loadingDialog = CommonUtils.showLoadingDialog(this, loadingText)
    }

    private fun hideLoading() {
        loadingDialog?.let { if (it.isShowing) it.cancel() }
    }
}