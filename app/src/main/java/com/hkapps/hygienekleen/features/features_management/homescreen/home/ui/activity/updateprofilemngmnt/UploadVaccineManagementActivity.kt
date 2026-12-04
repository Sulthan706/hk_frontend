package com.hkapps.hygienekleen.features.features_management.homescreen.home.ui.activity.updateprofilemngmnt

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProviders
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.hkapps.hygienekleen.BuildConfig
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.ActivityUploadVaccineManagementBinding
import com.hkapps.hygienekleen.features.features_management.homescreen.home.viewmodel.HomeManagementViewModel
import com.hkapps.hygienekleen.pref.CarefastOperationPref
import com.hkapps.hygienekleen.pref.CarefastOperationPrefConst
import com.hkapps.hygienekleen.utils.CommonUtils
import com.hkapps.hygienekleen.utils.setupEdgeToEdge
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class UploadVaccineManagementActivity : AppCompatActivity() {
    private lateinit var binding: ActivityUploadVaccineManagementBinding
    private val homeManagementViewModel: HomeManagementViewModel by lazy {
        ViewModelProviders.of(this).get(HomeManagementViewModel::class.java)
    }
    var vaccineType: String = ""
    private var loadingDialog: Dialog? = null
    private val employeeId =
        CarefastOperationPref.loadInt(CarefastOperationPrefConst.USER_ID, 0)
    private val openMedia =
        CarefastOperationPref.loadString(CarefastOperationPrefConst.MEDIA_OPENER, "")

    private var latestTmpUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        binding = ActivityUploadVaccineManagementBinding.inflate(layoutInflater)
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(binding.root, null)

        var flag = 1
        binding.btnUploadDocument.setOnClickListener {
            if (flag == 1) {
                binding.btnUploadDocument.isEnabled = false
                if (binding.ivResultSelfie.drawable == null) {
                    Toast.makeText(applicationContext, "Image not ready", Toast.LENGTH_SHORT).show()
                    onBackPressed()
                } else {
                    showLoading(getString(R.string.loading_string2))
                }
            }
            flag = 0
        }

        binding.btnDisableDocument.setOnClickListener {
            Toast.makeText(this, "Sertifikat sudah lengkap", Toast.LENGTH_SHORT).show()
        }

        // Validasi gallery or photo
        if (openMedia == "gallery") {
            setupPermissionsGallery()
        } else {
            setupPermissions()
        }

        setObserver()
        loadDataType()
    }

    private fun loadDataType() {
        homeManagementViewModel.getListTypeVaccineManagement(employeeId)
    }

    // ========== GALLERY: Photo Picker (NO PERMISSION NEEDED) ==========
    private fun setupPermissionsGallery() {
        // Langsung buka photo picker, tidak perlu permission lagi!
        openPhotoPicker()
    }

    // Photo Picker modern - bekerja di semua versi Android
    private val pickMedia = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            Glide.with(applicationContext).load(uri).into(binding.ivResultSelfie)
            binding.llResultSelfie.visibility = View.VISIBLE
        } else {
            // User cancelled selection
            finish()
        }
    }

    private fun openPhotoPicker() {
        // Hanya pilih gambar (tidak perlu READ_EXTERNAL_STORAGE permission!)
        pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // ========== CAMERA: Masih perlu permission (ini OK untuk Play Store) ==========
    private fun setupPermissions() {
        val permission = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        if (permission != PackageManager.PERMISSION_GRANTED) {
            makeRequest()
        } else {
            takeImage()
        }
    }

    private fun makeRequest() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA),
            CAMERA_REQ
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_REQ) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                takeImage()
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private val takeImageResult =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { isSuccess ->
            if (isSuccess) {
                latestTmpUri?.let { uri ->
                    Glide.with(applicationContext).load(uri).into(binding.ivResultSelfie)
                    binding.llResultSelfie.visibility = View.VISIBLE
                }
            } else {
                onBackPressed()
            }
        }

    private fun takeImage() {
        lifecycleScope.launchWhenStarted {
            getTmpFileUri().let { uri ->
                latestTmpUri = uri
                takeImageResult.launch(uri)
            }
        }
    }

    private fun getTmpFileUri(): Uri {
        val tmpFile = File.createTempFile("tmp_image_file", ".png", cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }

        return FileProvider.getUriForFile(
            applicationContext,
            "${BuildConfig.APPLICATION_ID}.provider",
            tmpFile
        )
    }

    // ========== UPLOAD & OBSERVER ==========
    private fun loadProfile(url: String) {
        Glide.with(this).load(url).into(binding.ivResultSelfie)
        Log.d("AGRI", "$url")
    }

    private fun setObserver() {
        homeManagementViewModel.uploadVaccineManagementViewModel().observe(this) {
            if (it.code == 200) {
                dialogSuccess()
                finish()
            } else {
                Toast.makeText(this, "gagal", Toast.LENGTH_SHORT).show()
                finish()
            }
            hideLoading()
        }

        homeManagementViewModel.getListTypeVaccineViewModel().observe(this) {
            if (it.code == 200) {
                Log.d("AGRI", "${it.data}")

                var data = java.util.ArrayList<String>()
                val length = it.data.size
                for (i in 0 until length) {
                    data.add(it.data[i].vaccineType)
                }

                val adapter = ArrayAdapter(this, R.layout.spinner_item, data)
                binding.AcomFieldAdapterVaccine.setAdapter(adapter)
                binding.AcomFieldAdapterVaccine.setOnItemClickListener { adapterView, view, i, l ->
                    vaccineType = adapterView.getItemAtPosition(i).toString()
                }

                if (data.isEmpty()) {
                    binding.btnUploadDocument.visibility = View.GONE
                    binding.btnDisableDocument.visibility = View.VISIBLE
                }
            } else {
                Toast.makeText(this, "gagal ambil data", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun dialogSuccess() {
        val view = View.inflate(this, R.layout.dialog_success_update_profile, null)
        val builder = AlertDialog.Builder(this)
        builder.setView(view)
        val dialog = builder.create()
        dialog.show()
        val btnBack = dialog.findViewById<ImageView>(R.id.ivBtnCloseDialog)
        btnBack.setOnClickListener {
            dialog.dismiss()
        }
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
    }

    private fun createTempFiles(bitmap: Bitmap): File? {
        val file = File(
            this.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                .toString() + "_" + "photoDcument.jpeg"
        )
        val bos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 20, bos)
        val bitmapdata = bos.toByteArray()

        try {
            val fos = FileOutputStream(file)
            fos.write(bitmapdata)
            fos.flush()
            fos.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return file
    }

    private fun showLoading(loadingText: String) {
        loadingDialog = CommonUtils.showLoadingDialog(this, loadingText)

        val bitmap: Bitmap = (binding.ivResultSelfie.drawable as BitmapDrawable).bitmap
        val file = createTempFiles(bitmap)
        val reqFile = file?.asRequestBody("image/*".toMediaTypeOrNull())
        val image: MultipartBody.Part =
            MultipartBody.Part.createFormData("file", file?.name, reqFile!!)

        homeManagementViewModel.putUploadVaccineManagement(employeeId, image, vaccineType)
    }

    private fun hideLoading() {
        loadingDialog?.let { if (it.isShowing) it.cancel() }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }

    companion object {
        const val CAMERA_REQ = 101
    }
}