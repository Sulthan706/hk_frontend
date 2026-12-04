package com.hkapps.hygienekleen.features.features_management.homescreen.project.ui.activity

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.hkapps.hygienekleen.databinding.ActivityBeritaAcaraBinding
import com.hkapps.hygienekleen.databinding.DialogApproveRejectBinding
import com.hkapps.hygienekleen.features.features_management.homescreen.project.model.beritaacara.BeritaAcaraDetail
import com.hkapps.hygienekleen.features.features_management.homescreen.project.ui.adapter.ListBaAdapter
import com.hkapps.hygienekleen.features.features_management.project.viewmodel.ProjectManagementViewModel
import com.hkapps.hygienekleen.pref.CarefastOperationPref
import com.hkapps.hygienekleen.pref.CarefastOperationPrefConst
import com.hkapps.hygienekleen.utils.CommonUtils
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.getValue

class BeritaAcaraActivity : AppCompatActivity() {

    private lateinit var binding : ActivityBeritaAcaraBinding

    private val onBackPressedCallback = object : OnBackPressedCallback(true){
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private val projectCode = CarefastOperationPref.loadString(CarefastOperationPrefConst.PROJECT_ID_PROJECT_MANAGEMENT,"")

    private val userId = CarefastOperationPref.loadInt(CarefastOperationPrefConst.USER_ID,0)

    private var loadingDialog: Dialog? = null

    private val viewModel by viewModels<ProjectManagementViewModel>()

    private lateinit var baAdapter : ListBaAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBeritaAcaraBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initView()
        showLoading("Please Wait")
    }

    private fun initView(){
        binding.appBar.tvAppbarTitle.text = "Berita Acara"
        binding.appBar.ivAppbarBack.setOnClickListener {
            onBackPressedCallback.handleOnBackPressed()
        }
        onBackPressedDispatcher.addCallback(onBackPressedCallback)
        getData()
        viewModel.BAModel.observe(this){
            if(it.code == 200){
                hideLoading()
                if(it.data.isNotEmpty()){
                    binding.rvBa.visibility = View.VISIBLE
                    binding.tvEmpty.visibility = View.GONE
                    val sortedList = it.data.sortedByDescending { item ->
                        SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).parse(item.dateTime)
                    }
                    showRecycler(sortedList)
                }else{
                    binding.rvBa.visibility = View.GONE
                    binding.tvEmpty.visibility = View.VISIBLE
                    Toast.makeText(this, "Data Kosong", Toast.LENGTH_SHORT).show()
                }
            }else{
                hideLoading()
                Toast.makeText(this, "Failed get BA data", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.approveBA.observe(this){
            if(it.code == 200){
                hideLoading()
                showSuccessDialog()
            }else{
                hideLoading()
                if(it.code == 400){
                    Toast.makeText(this, "${it.message}", Toast.LENGTH_SHORT).show()
                }else{
                    Toast.makeText(this, "Failed approve", Toast.LENGTH_SHORT).show()
                }
            }
        }

    }

    private fun getData(){
        viewModel.getBA(projectCode)
    }

    private fun showRecycler(data : List<BeritaAcaraDetail>){
        baAdapter = ListBaAdapter(this,data,object : ListBaAdapter.OnClickBA{
            override fun onApprove(id: Int) {
                showConfirmationDialog(id)
            }
        })
        binding.rvBa.apply {
            adapter = baAdapter
            layoutManager = LinearLayoutManager(this@BeritaAcaraActivity)
        }
    }

    private fun showConfirmationDialog(id : Int) {

        val dialogBinding = DialogApproveRejectBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(false)
            .create()

        dialogBinding.linearApproved.visibility = View.VISIBLE
        dialogBinding.linearRejected.visibility = View.GONE
        dialogBinding.tvSuccessRegisMekari.text = "Approve BA"
        dialogBinding.tvInfoBak.text = "Are you sure you want to Approve this BA?"

        dialogBinding.btnApproveReject.setOnClickListener {
            dialog.dismiss()
            showLoading("Approve BA...")
            viewModel.approveBa(userId,id)

        }

        dialogBinding.btnBackBakVendor.setOnClickListener {
            dialog.dismiss()
        }

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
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
        dialogBinding.tvInfoBak.text = "Approve Successfully"

        dialogBinding.btnApproveReject.visibility = View.GONE
        dialogBinding.btnBackBakVendor.text = "OK"
        dialogBinding.btnBackBakVendor.setOnClickListener {
            dialog.dismiss()

        }

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
    }

    private fun showLoading(loadingText: String) {
        loadingDialog = CommonUtils.showLoadingCancelableDialog(this, loadingText)
    }

    private fun hideLoading() {
        loadingDialog?.cancel()
    }
}