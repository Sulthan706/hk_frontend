package com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.activity.mr

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.hkapps.hygienekleen.databinding.ActivityChooseMractivityBinding
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.ItemMRData
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.ItemPengawasData
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.MaterialRequestSend
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.SatuanData
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.adapter.ChooseMRAdapter
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.viewmodel.HomeViewModel
import com.hkapps.hygienekleen.utils.setupEdgeToEdge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ChooseMRActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChooseMractivityBinding

    private val homeViewModel by viewModels<HomeViewModel>()
    private lateinit var adapter: ChooseMRAdapter

    private val selectedMaterialRequests = mutableListOf<MaterialRequestSend>()
    private val selectedMaterialShow = mutableListOf<ItemPengawasData>()
    private var itemList = mutableListOf<ItemMRData>()
    private var unitList = mutableListOf<SatuanData>()

    private var searchJob: Job? = null

    // Data dari CreateMRActivity
    private var typeRequest = ""
    private var selectedDate = ""
    private var monthSelected = 0
    private var yearSelected = 0
    private var projectId = ""
    private var userId = 0

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            showExitConfirmationDialog()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChooseMractivityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupEdgeToEdge(binding.root, binding.statusBarBackground)

        getIntentData()
        setupUI()
        getData()
        setObserver()
        binding.appBarCreateMP.tvAppbarTitle.text = "Choose Item"
    }

    private fun getIntentData() {
        typeRequest = intent.getStringExtra("TYPE_REQUEST") ?: ""
        selectedDate = intent.getStringExtra("SELECTED_DATE") ?: ""
        monthSelected = intent.getIntExtra("MONTH_SELECTED", 0)
        yearSelected = intent.getIntExtra("YEAR_SELECTED", 0)
        projectId = intent.getStringExtra("PROJECT_ID") ?: ""
        userId = intent.getIntExtra("USER_ID", 0)
    }

    private fun setupUI() {
        binding.apply {
            // Langsung ke ApproveMRActivity untuk review sebelum create
            btnSubmitCreateScheduleManagement.setOnClickListener {
                if (selectedMaterialRequests.isNotEmpty()) {
                    goToApproveMR()
                } else {
                    Toast.makeText(
                        this@ChooseMRActivity,
                        "Please select at least one item",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            appBarCreateMP.ivAppbarBack.setOnClickListener {
                onBackPressedCallback.handleOnBackPressed()
            }
            onBackPressedDispatcher.addCallback(onBackPressedCallback)

            etSearch.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun afterTextChanged(s: Editable?) {}

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchJob?.cancel()
                    searchJob = lifecycleScope.launch {
                        delay(200)
                        s?.toString()?.let { query ->
                            homeViewModel.getItemMR(query)
                        }
                    }
                }
            })

            rvRequestMp.layoutManager = LinearLayoutManager(this@ChooseMRActivity)
        }
    }

    private fun getData() {
        homeViewModel.getItemMR("")
        homeViewModel.getUnitMR("")
    }

    private fun setObserver() {
        // Observer untuk item MR
        homeViewModel.getItemMR.observe(this) { response ->
            if (response.code == 200) {
                itemList.clear()
                itemList.addAll(response.data.toMutableList())
                setupAdapter()
            } else {
                Toast.makeText(this, "Cannot get list items", Toast.LENGTH_SHORT).show()
            }
        }

        // Observer untuk satuan data
        homeViewModel.getUnitMR.observe(this) { response ->
            if (response.code == 200) {
                unitList.clear()
                unitList.addAll(response.data.toMutableList())
                setupAdapter()
            } else {
                Toast.makeText(this, "Cannot get unit data", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupAdapter() {
        if (itemList.isNotEmpty() && unitList.isNotEmpty()) {
            adapter = ChooseMRAdapter(
                data = itemList,
                dataUnit = unitList,
                existingSelections = mutableListOf(),
                onDataChanged = { materialRequests ->
                    selectedMaterialRequests.clear()
                    selectedMaterialRequests.addAll(materialRequests)
                    updateApplyButton()
                    updateSelectedCount()
                },
                onDataShow = {
                    selectedMaterialShow.clear()
                    selectedMaterialShow.addAll(it)
                }
            )
            binding.rvRequestMp.adapter = adapter
        }
    }

    private fun updateApplyButton() {
        val hasVisible = selectedMaterialRequests.isNotEmpty()
        if (hasVisible) {
            binding.btnSubmitCreateScheduleManagement.visibility = View.VISIBLE
            binding.btnSubmitDisableCreateScheduleManagement.visibility = View.GONE
        } else {
            binding.btnSubmitCreateScheduleManagement.visibility = View.GONE
            binding.btnSubmitDisableCreateScheduleManagement.visibility = View.VISIBLE
        }
    }

    private fun updateSelectedCount() {
        binding.tvTotalMp.text = selectedMaterialRequests.size.toString()
    }

    private fun goToApproveMR() {
        val intent = Intent(this, ApproveMRActivity::class.java).apply {
            putExtra("TYPE_REQUEST", typeRequest)
            putExtra("SELECTED_DATE", selectedDate)
            putExtra("MONTH_SELECTED", monthSelected)
            putExtra("YEAR_SELECTED", yearSelected)
            putExtra("PROJECT_ID", projectId)
            putExtra("USER_ID", userId)
            putExtra("CREATED", true)
            putParcelableArrayListExtra("SELECTED_ITEMS", ArrayList(selectedMaterialRequests))
            putParcelableArrayListExtra("SELECTED_ITEMS_SHOW", ArrayList(selectedMaterialShow))
        }
        startActivity(intent)
        finish()
    }

    private fun showExitConfirmationDialog() {
        val exitDialog = AlertDialog.Builder(this)
            .setTitle("Discard Changes?")
            .setMessage("You have unsaved changes. Are you sure you want to exit?")
            .setPositiveButton("Discard") { _, _ ->
                finish()
            }
            .setNegativeButton("Stay") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        exitDialog.show()
    }
}