package com.hkapps.hygienekleen.features.features_vendor.service.complaint_internal.ui.fragment

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.datepicker.MaterialDatePicker
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.FragmentDailyWorkerBinding
import com.hkapps.hygienekleen.features.features_client.notifcation.EndlessScrollingRecyclerView
import com.hkapps.hygienekleen.features.features_management.homescreen.inspeksi.weeklyprogress.ui.activity.DetailWeeklyProgressActivity
import com.hkapps.hygienekleen.features.features_management.homescreen.inspeksi.weeklyprogress.ui.adapter.WeeklyProgressAdapter
import com.hkapps.hygienekleen.features.features_management.homescreen.inspeksi.weeklyprogress.viewmodel.WeeklyProgressViewModel
import com.hkapps.hygienekleen.pref.CarefastOperationPref
import com.hkapps.hygienekleen.pref.CarefastOperationPrefConst
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.hkapps.hygienekleen.features.features_management.homescreen.inspeksi.weeklyprogress.model.listweeklyresponse.Content
import java.util.Calendar

class DailyWorkerFragment : Fragment() {

    private var _binding: FragmentDailyWorkerBinding? = null
    private val binding get() = _binding!!

    private var filter = "All"
    private val userName by lazy { CarefastOperationPref.loadString(CarefastOperationPrefConst.USER_NAME, "") }
    private val userId by lazy { CarefastOperationPref.loadInt(CarefastOperationPrefConst.USER_ID, 0) }
    private var projectCode = ""
    private var projectLastVisit = ""
    private var projectName = ""
    private var projectNameLastVisit = ""
    private var page = 0
    private var isLastPage = false
    private var size = 10
    private var startDate = ""
    private var endDate = ""

    private lateinit var weeklyProgressAdapter: WeeklyProgressAdapter
    private lateinit var resultLauncher: ActivityResultLauncher<Intent>

    private val weeklyProgressViewModel by lazy {
        ViewModelProvider(this)[WeeklyProgressViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectCode = CarefastOperationPref.loadString(CarefastOperationPrefConst.USER_PROJECT_CODE, "")
        projectLastVisit = CarefastOperationPref.loadString(CarefastOperationPrefConst.USER_PROJECT_CODE, "")
        projectName = CarefastOperationPref.loadString(CarefastOperationPrefConst.USER_PROJECT, "")
        projectNameLastVisit = CarefastOperationPref.loadString(CarefastOperationPrefConst.USER_PROJECT, "")

        resultLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                page = 0
                loadData(startDate, endDate)
                getDataWeeklyProgress()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDailyWorkerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
    }

    private fun initView() {
        binding.shimmerLayout.startShimmerAnimation()
        binding.shimmerLayout.visibility = View.VISIBLE
        binding.tvVisitation.text = projectName.ifBlank { projectNameLastVisit }

        spanText()
        setDropDown()
        getDateRangeFromStartOfMonth()
        Handler(Looper.getMainLooper()).postDelayed({
            if (isAdded) {
                loadData(startDate, endDate)
                getDataWeeklyProgress()
            }
        }, 1500)
        setRecycler()
    }

    private fun spanText() {
        val message = resources.getString(R.string.text_empty_list_weekly_progress)
        val spannableString = SpannableString(message)
        val startIndex = message.indexOf("Mulai Aktivitas di Area")
        val endIndex = startIndex + "Mulai Aktivitas di Area".length
        spannableString.setSpan(
            StyleSpan(Typeface.BOLD), startIndex, endIndex, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        binding.tvEmpty.text = spannableString
        binding.tvDateListRoutineVisited.setOnClickListener {
            binding.tvDateListRoutineVisited.isEnabled = false
            datePickerDialog()
        }
    }

    private fun datePickerDialog() {
        val builder = MaterialDatePicker.Builder.dateRangePicker()
        builder.setTitleText("Select a date range")
        val datePicker = builder.build()
        datePicker.addOnPositiveButtonClickListener { selection ->
            val startDate = selection?.first
            val endDate = selection?.second
            val simpleDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            val simpleDateFormatResult = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val startDateStr = startDate?.let { simpleDateFormat.format(Date(it)) }
            val endDateStr = endDate?.let { simpleDateFormat.format(Date(it)) }
            val startDateStrResult = startDate?.let { simpleDateFormatResult.format(Date(it)) }
            val endDateStrResult = endDate?.let { simpleDateFormatResult.format(Date(it)) }

            page = 0
            this.startDate = startDateStrResult.toString()
            this.endDate = endDateStrResult.toString()
            binding.tvDateListRoutineVisited.text = "$startDateStr - $endDateStr"
            loadData(startDateStrResult.toString(), endDateStrResult.toString())
            getDataWeeklyProgress()
        }
        datePicker.show(childFragmentManager, "DATE_PICKER")
        binding.tvDateListRoutineVisited.isEnabled = true
    }

    private fun setDropDown() {
        val filterObject = resources.getStringArray(R.array.filter_weekly_progress)
        val adapterFilter = ArrayAdapter(requireContext(), R.layout.spinner_item, filterObject)
        adapterFilter.setDropDownViewResource(R.layout.spinner_item)
        binding.spinnerReasonChangeScheduleManagement.adapter = adapterFilter
        binding.spinnerReasonChangeScheduleManagement.onItemSelectedListener = object :
            AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, view: View?, position: Int, long: Long) {
                filter = if (filterObject[position] == "Semua") "All" else filterObject[position]
                page = 0
                loadData(startDate, endDate)
                getDataWeeklyProgress()
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }
    }

    private fun loadData(startDate: String, endDate: String) {
        weeklyProgressViewModel.getListWeeklyProgress(
            projectCode.ifBlank { projectLastVisit }, userId, startDate, endDate, filter, page, size
        )
    }

    private fun setRecycler() {
        val layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false)
        binding.rvListWeeklyProgress.layoutManager = layoutManager
        val scrollListener = object : EndlessScrollingRecyclerView(layoutManager) {
            override fun onLoadMore(totalItemsCount: Int, recyclerView: RecyclerView) {
                if (!isLastPage) {
                    page++
                    loadData(startDate, endDate)
                    getDataWeeklyProgress()
                }
            }
        }
        binding.rvListWeeklyProgress.addOnScrollListener(scrollListener)
    }

    private fun getDataWeeklyProgress() {
        weeklyProgressViewModel.isLoading?.observe(viewLifecycleOwner) { isLoading ->
            if (isLoading != null) {
                if (isLoading) {
                    Toast.makeText(requireContext(), "Terjadi Kesalahan", Toast.LENGTH_SHORT).show()
                } else {
                    binding.shimmerLayout.stopShimmerAnimation()
                    binding.shimmerLayout.visibility = View.GONE
                }
            }
        }

        weeklyProgressViewModel.listWeeklyProgressResponse.observe(viewLifecycleOwner) { it ->
            if (it != null && it.code == 200) {
                if (it.data.content.isNotEmpty()) {
                    binding.rvListWeeklyProgress.visibility = View.VISIBLE
                    binding.tvEmpty.visibility = View.GONE
                    isLastPage = it.data.last
                    if (page == 0) {
                        weeklyProgressAdapter = WeeklyProgressAdapter(
                            userName,
                            it.data.content.distinct().toMutableList(),
                            object : WeeklyProgressAdapter.OnClickWeeklyProgressAdapter {
                                override fun onDetail(data: Content) {
                                    val i = Intent(requireContext(), DetailWeeklyProgressActivity::class.java).also {
                                        it.putExtra("id_weekly", data.idWeekly)
                                        it.putExtra("is_view_only", true)
                                    }
                                    resultLauncher.launch(i)
                                }
                            })
                        binding.rvListWeeklyProgress.adapter = weeklyProgressAdapter
                    } else {
                        val newFilteredContent = it.data.content.distinct().filter { newItem ->
                            weeklyProgressAdapter.data.none { existingItem -> existingItem.idWeekly == newItem.idWeekly }
                        }
                        weeklyProgressAdapter.data.addAll(newFilteredContent)
                        weeklyProgressAdapter.notifyItemRangeInserted(
                            weeklyProgressAdapter.data.size - newFilteredContent.size,
                            newFilteredContent.size
                        )
                    }
                } else {
                    binding.rvListWeeklyProgress.adapter = null
                    binding.tvEmpty.visibility = View.VISIBLE
                    binding.rvListWeeklyProgress.visibility = View.GONE
                }
            } else {
                Toast.makeText(requireContext(), "Gagal mengambil data weekly progress", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getDateRangeFromStartOfMonth() {
        val today = Calendar.getInstance()
        val startOfMonth = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val simpleDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        startDate = formatter.format(startOfMonth.time)
        endDate = formatter.format(today.time)
        binding.tvDateListRoutineVisited.text = "${simpleDateFormat.format(startOfMonth.time)} - ${simpleDateFormat.format(today.time)}"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}