package com.hkapps.hygienekleen.features.features_management.homescreen.home.ui.activity.updateprofilemngmnt

import android.Manifest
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
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProviders
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.hkapps.hygienekleen.BuildConfig
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.ActivityChangeVaccineManagementBinding
import com.hkapps.hygienekleen.features.features_management.homescreen.home.ui.fragment.BotSheetChangeVaccineMgmntFragment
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

class ChangeVaccineManagementActivity : AppCompatActivity() {
    private lateinit var binding: ActivityChangeVaccineManagementBinding
    private val homeManagementViewModel: HomeManagementViewModel by lazy {
        ViewModelProviders.of(this).get(HomeManagementViewModel::class.java)
    }

    private var loadingDialog: Dialog? = null
    private val vaccineName =
        CarefastOperationPref.loadString(CarefastOperationPrefConst.VACCINE_NAME, "")
    private val idVaccine =
        CarefastOperationPref.loadInt(CarefastOperationPrefConst.ID_VACCINE, 0)
    private val vaccineCertificate =
        CarefastOperationPref.loadString(CarefastOperationPrefConst.VACCINE_CERTIFICATE, "")
    private val changeVaccine =
        CarefastOperationPref.loadString(CarefastOperationPrefConst.CHANGE_VACCINE, "")
    private val mediaOpener =
        CarefastOperationPref.loadString(CarefastOperationPrefConst.MEDIA_OPENER, "")

    private var latestTmpUri: Uri? = null

    companion object {
        const val CAMERA_REQ = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        binding = ActivityChangeVaccineManagementBinding.inflate(layoutInflater)
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        setupEdgeToEdge(binding.root, null)

        binding.tvNameVaksinUpdate.text = vaccineName

        val imgVaccineClient = vaccineCertificate
        val urlClient =
            this.getString(R.string.url) + "assets.admin_master/images/vaccine/$imgVaccineClient"

        if (imgVaccineClient == "null" || imgVaccineClient == null || imgVaccineClient == "") {
            val uri = "@drawable/profile_default"
            val imaResource = this.resources.getIdentifier(uri, null, this.packageName)
            val res = this.resources.getDrawable(imaResource)
            binding.ivResultSelfie.setImageDrawable(res)
        } else {
            val requestOptions = RequestOptions()
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .error(R.drawable.ic_error_image)

            Glide.with(this)
                .load(urlClient)
                .apply(requestOptions)
                .into(binding.ivResultSelfie)
        }

        binding.btnUploadDocument.setOnClickListener {
            if (changeVaccine == "change") {
                showLoading("Loading..")
            } else {
                CarefastOperationPref.saveInt(CarefastOperationPrefConst.ID_VACCINE, idVaccine)
                BotSheetChangeVaccineMgmntFragment().show(supportFragmentManager, "bottomsheet")
            }
        }

        if (changeVaccine == "change") {
            openMedia()
        }

        setObserver()
    }

    private fun openMedia() {
        if (mediaOpener == "gallery") {
            setupPermissionGallery()
        } else {
            setupPermission()
        }
    }

    // ========== GALLERY: Photo Picker (NO PERMISSION NEEDED) ==========
    private fun setupPermissionGallery() {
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
            val intent = Intent(applicationContext, ListVaccineManagementActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(intent)
            finish()
        }
    }

    private fun openPhotoPicker() {
        // Hanya pilih gambar (tidak perlu READ_EXTERNAL_STORAGE permission!)
        pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // ========== CAMERA: Masih perlu permission (ini OK untuk Play Store) ==========
    private fun setupPermission() {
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

    // ========== OBSERVER & UPLOAD ==========
    private fun loadProfile(url: String) {
        Glide.with(this).load(url).into(binding.ivResultSelfie)
        Log.d("AGRI", "$url")
    }

    private fun setObserver() {
        homeManagementViewModel.putChangeVaccineManagementViewModel().observe(this) {
            if (it.code == 200) {
                Toast.makeText(this, "sukses ganti", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, ListVaccineManagementActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "gagal ganti", Toast.LENGTH_SHORT).show()
            }
            hideLoading()
        }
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

        homeManagementViewModel.putChangeVaccineManagement(idVaccine, image)
    }

    private fun hideLoading() {
        loadingDialog?.let { if (it.isShowing) it.cancel() }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}