package com.hkapps.hygienekleen.features.features_management.homescreen.project.ui.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.ListItemBaBinding
import com.hkapps.hygienekleen.features.features_management.homescreen.project.model.beritaacara.BeritaAcaraDetail
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ListBaAdapter(
    private val context: Context,
    private val data: List<BeritaAcaraDetail>,
    private val listener: OnClickBA
) : RecyclerView.Adapter<ListBaAdapter.ListBaViewHolder>() {
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ListBaViewHolder {
        return ListBaViewHolder(ListItemBaBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(
        holder: ListBaViewHolder,
        position: Int
    ) {
        holder.binding.apply{

            tvLabelKaryawan.text = data[position].employeeCode
            tvEmployeeName.text = data[position].employeeName
            tvReasonText.text = data[position].reason
            tvReasonTypeText.text = data[position].reasonType
            tvLocation.text = data[position].pembuatBA
            tvDate.text = formatTanggal(data[position].dateTime)

            val imgClient = data[position].employeePhotoProfile
            val urlClient =
                context.getString(R.string.url) + "assets.admin_master/images/photo_profile/$imgClient"
            if (imgClient == "null" || imgClient == null || imgClient == "") {
                val uri =
                    "@drawable/profile_default" // where myresource (without the extension) is the file
                val imaResource =
                    context.resources.getIdentifier(uri, null, context.packageName)
                val res = context.resources.getDrawable(imaResource)
                ivEmployeePhoto.setImageDrawable(res)
            } else {
                val requestOptions = RequestOptions()
                    .diskCacheStrategy(DiskCacheStrategy.NONE) // because file name is always same
                    .skipMemoryCache(true)
                    .error(R.drawable.ic_error_image)

                Glide.with(context)
                    .load(urlClient)
                    .apply(requestOptions)
                    .into(ivEmployeePhoto)
            }
            if(!is24Hours(data[position].dateTime)){
                ivBookmark.setOnClickListener {
                    listener.onApprove(data[position].idDetailEmployeeProject)
                }
            }else{
                ivBookmark.imageTintList = ContextCompat.getColorStateList(context, R.color.gray)
                ivBookmark.isClickable = false
            }

        }
    }

    fun formatTanggal(tanggal: String): String {
        val inputFormat = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
        val outputFormat = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale("id", "ID"))

        val date = inputFormat.parse(tanggal)
        return outputFormat.format(date)
    }

    fun is24Hours(input: String): Boolean {
        val format = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
        val date = format.parse(input) ?: return false // kalau parsing gagal, langsung return false

        // Waktu sekarang
        val now = Date()

        // Hitung selisih dalam milidetik
        val diffInMillis = now.time - date.time

        // Ubah ke jam
        val diffInHours = TimeUnit.MILLISECONDS.toHours(diffInMillis)

        // Cek apakah sudah lewat 24 jam
        val result = diffInHours >= 24

        // Log opsional
        if (result) {
            println("Sudah lewat 24 jam dari tanggal itu.")
        } else {
            println("Belum lewat 24 jam dari tanggal itu.")
        }

        println("Selisih: $diffInHours jam")

        return result
    }


    override fun getItemCount(): Int = data.size

    inner class ListBaViewHolder(val binding : ListItemBaBinding): RecyclerView.ViewHolder(binding.root)

    interface OnClickBA{
        fun onApprove(id : Int)
    }


}