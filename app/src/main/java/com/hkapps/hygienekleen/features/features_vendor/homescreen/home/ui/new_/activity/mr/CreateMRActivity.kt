package com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.activity.mr

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.github.dewinjm.monthyearpicker.MonthYearPickerDialog.OnDateSetListener
import com.github.dewinjm.monthyearpicker.MonthYearPickerDialogFragment
import com.hkapps.hygienekleen.databinding.ActivityCreateMractivityBinding
import com.hkapps.hygienekleen.pref.CarefastOperationPref
import com.hkapps.hygienekleen.pref.CarefastOperationPrefConst
import com.hkapps.hygienekleen.utils.setupEdgeToEdge
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CreateMRActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateMractivityBinding

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private val userId = CarefastOperationPref.loadInt(CarefastOperationPrefConst.USER_ID, 0)
    private val projectId = CarefastOperationPref.loadString(CarefastOperationPrefConst.USER_PROJECT_CODE, "")

    private val yearMR = CarefastOperationPref.loadInt(CarefastOperationPrefConst.YEAR_MR, 0)

    private val isAddMR = CarefastOperationPref.loadBoolean(CarefastOperationPrefConst.IS_ADD_MR, false)

    private var selectedDate = ""
    private var monthSelected = 0
    private var yearSelected = 0
    private var type = ""
    private var selectedType = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateMractivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupEdgeToEdge(binding.root, binding.statusBarBackground)
        type = intent.getStringExtra("name") ?: "unknown"

        initView()
    }

    private fun initView() {
        binding.apply {
            appBarCreateMP.tvAppbarTitle.text = "Form Request MR"
            appBarCreateMP.ivAppbarBack.setOnClickListener {
                onBackPressedCallback.handleOnBackPressed()
            }
            onBackPressedDispatcher.addCallback(onBackPressedCallback)

            tvProject.text = "Project : $projectId"

            val items = listOf("Regular", "Susulan")
            val adapter = ArrayAdapter(this@CreateMRActivity, android.R.layout.simple_dropdown_item_1line, items)
            tvType.setAdapter(adapter)

            tvType.setOnClickListener {
                tvType.showDropDown()
            }

            if(isAddMR){
                linearRegular.visibility = View.VISIBLE
            }else{
                linearRegular.visibility = View.GONE
            }

            linearRegular.setOnClickListener {
                startActivity(Intent(this@CreateMRActivity, ApproveMRActivity::class.java))
            }

            // Listener untuk perubahan type
            tvType.onItemClickListener = AdapterView.OnItemClickListener { _, _, _, _ ->
                selectedType = tvType.text.toString()

                if (selectedType != "Regular") {
                    binding.tvDate.text = "Choose Date"
                    binding.tvDate.isEnabled = true
                    binding.tvDate.setOnClickListener {
                        showMonthPicker()
                    }
                } else {
                    val calendar = Calendar.getInstance()
                    val displayFormat = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
                    val apiFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

                    binding.tvDate.text = displayFormat.format(calendar.time)
                    binding.tvDate.isEnabled = false
                    selectedDate = apiFormat.format(calendar.time)
                    val currentMonth = calendar.get(Calendar.MONTH) + 1
                    val currentYear = calendar.get(Calendar.YEAR)
                    monthSelected = currentMonth
                    yearSelected = currentYear
                }
            }

            // Default (belum pilih type)
            binding.tvDate.text = "Choose Date"
            binding.tvDate.isEnabled = false

            // Button untuk lanjut ke ChooseMRActivity
            requestMp.root.setOnClickListener {
                if (validateForm()) {
                    goToChooseMR()
                }
            }

            createdAtMp.text = dateTime()
        }
    }


    private fun validateForm(): Boolean {
        return when {
            yearMR != 0 && selectedType == "Regular" -> {
                Toast.makeText(this, "MR has created in this month", Toast.LENGTH_SHORT).show()
                false
            }
            selectedType.isEmpty() -> {
                Toast.makeText(this, "Please select type", Toast.LENGTH_SHORT).show()
                false
            }
            selectedDate.isEmpty() -> {
                Toast.makeText(this, "Please select date", Toast.LENGTH_SHORT).show()
                false
            }
            monthSelected == 0 || yearSelected == 0 -> {
                Toast.makeText(this, "Invalid date selection", Toast.LENGTH_SHORT).show()
                false
            }
            else -> true
        }
    }


    private fun goToChooseMR() {
        val intent = Intent(this, ChooseMRActivity::class.java).apply {
            putExtra("TYPE_REQUEST", selectedType)
            putExtra("SELECTED_DATE", selectedDate)
            putExtra("MONTH_SELECTED", monthSelected)
            putExtra("YEAR_SELECTED", yearSelected)
            putExtra("PROJECT_ID", projectId)
            putExtra("USER_ID", userId)
        }
        startActivity(intent)
        finish()
    }

    private fun dateTime(): String {
        val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID"))
        val calendar = Calendar.getInstance()
        val formattedDate = dateFormat.format(calendar.time)
        return "Created at : $formattedDate"
    }

    private fun showMonthPicker() {
        val calendar: Calendar = Calendar.getInstance()
        yearSelected = calendar.get(Calendar.YEAR)
        monthSelected = calendar.get(Calendar.MONTH)

        val dialogFragment = MonthYearPickerDialogFragment
            .getInstance(monthSelected, yearSelected)

        dialogFragment.show(supportFragmentManager, null)

        dialogFragment.setOnDateSetListener(object : OnDateSetListener {
            override fun onDateSet(year: Int, monthOfYear: Int) {
                monthSelected = monthOfYear + 1
                yearSelected = year
                val bulanIndonesia = arrayOf(
                    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
                    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
                )

                val namaBulan = bulanIndonesia[monthOfYear]
                selectedDate = "$namaBulan $yearSelected"
                binding.tvDate.text = selectedDate
            }
        })
    }
}
