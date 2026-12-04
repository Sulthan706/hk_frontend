package com.hkapps.hygienekleen.features.features_vendor.damagereport.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.ActivityCreateMachineBinding
import com.hkapps.hygienekleen.features.features_vendor.homescreen.monthlyworkreport.ui.activity.PeriodicVendorResultImageActivity

class CreateMachineActivity : AppCompatActivity() {

    private val onBackPressedCallback = object : OnBackPressedCallback(true){
        override fun handleOnBackPressed() {
            setResult(RESULT_OK)
            finish()
        }

    }

    private lateinit var binding : ActivityCreateMachineBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateMachineBinding.inflate(layoutInflater)
        setContentView(binding.root)
    }

    private fun initView(){
        val buttons = listOf(binding.clUploadBeforeImgPeriodic, binding.clUploadAfterImgPeriodic)
        val uploadTypes = listOf("BEFORE", "AFTER")

        for (i in buttons.indices){
            val button = buttons[i]
            val uploadType = uploadTypes[i]

            button.setOnClickListener{
                val intent = Intent(this, PeriodicVendorResultImageActivity::class.java)
                val bundle = Bundle()
                bundle.putString("uploadType", uploadType)
                intent.putExtra("bundle", bundle)
                startActivity(intent)
                finish()
            }
        }
    }
}