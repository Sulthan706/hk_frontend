package com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.ListItemFormMrBinding
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.ItemPengawasData

class SelectedMRAdapter(
    private val data: MutableList<ItemPengawasData>,
) : RecyclerView.Adapter<SelectedMRAdapter.SelectedMRViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SelectedMRViewHolder {
        val binding = ListItemFormMrBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SelectedMRViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SelectedMRViewHolder, position: Int) {
        holder.bind(data[position])
    }

    override fun getItemCount(): Int = data.size

    inner class SelectedMRViewHolder(
        private val binding: ListItemFormMrBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ItemPengawasData) {
            binding.apply {
                // Tampilkan nama item dan satuan
                tvPosition.text = item.namaItem
                tvGender.text = item.namaSatuan


                // Tampilkan jumlah (qty)
                etCount.setText(item.quantity.toString())

                // Nonaktifkan input agar tidak bisa diedit
                etCount.isEnabled = false
                tvPosition.isEnabled = false
                tvGender.isEnabled = false

                // Hilangkan tombol add/remove (kalau ada di layout)
                add.visibility = View.GONE
                remove.visibility = View.GONE

                if (item.susulan == 1) {
                    card.setBackgroundResource(R.drawable.bg_item_yellow)
                }else{
                    // Styling: putih polos
                    root.setBackgroundResource(android.R.color.white)
                    root.alpha = 1.0f
                }


            }
        }
    }

    fun updateData(newData: List<ItemPengawasData>) {
        data.clear()
        data.addAll(newData)
        notifyDataSetChanged()
    }
}
