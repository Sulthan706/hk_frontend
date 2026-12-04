package com.hkapps.hygienekleen.features.features_vendor.homescreen.home.ui.new_.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hkapps.hygienekleen.R
import com.hkapps.hygienekleen.databinding.ListItemCreateMaterialRequestBinding
import com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr.ItemPengawasData

class DeliveryOrderAdapter(
    private val data: MutableList<ItemPengawasData>
) : RecyclerView.Adapter<DeliveryOrderAdapter.DeliveryOrderViewHolder>() {

    // list untuk menampung id item yang dipilih
    private val selectedIds = mutableSetOf<Int>()

    // ✅ TAMBAHKAN CALLBACK LISTENER
    private var onSelectionChangedListener: ((Int) -> Unit)? = null

    fun setOnSelectionChangedListener(listener: (Int) -> Unit) {
        onSelectionChangedListener = listener
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeliveryOrderViewHolder {
        val binding = ListItemCreateMaterialRequestBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DeliveryOrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DeliveryOrderViewHolder, position: Int) {
        val item = data[position]

        holder.binding.apply {
            tvItemReasonResign.text = item.namaItem
            tvGender.text = item.namaSatuan
            etCount.setText(item.quantity.toString())

            // Cek apakah item sudah terpilih
            checkbox.isChecked = selectedIds.contains(item.idMaterialRequest)

            // ✅ PERBAIKI EVENT LISTENER - Hapus listener dulu sebelum set ulang
            checkbox.setOnCheckedChangeListener(null)
            checkbox.isChecked = selectedIds.contains(item.idMaterialRequest)

            // Event ketika checkbox di klik
            checkbox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedIds.add(item.idMaterialRequest)
                } else {
                    selectedIds.remove(item.idMaterialRequest)
                }
                // ✅ TRIGGER CALLBACK KE ACTIVITY
                onSelectionChangedListener?.invoke(selectedIds.size)
            }

            if (item.susulan == 1) {
                card.setBackgroundResource(R.drawable.bg_item_yellow)
            }else{
                // Styling: putih polos
                root.setBackgroundResource(android.R.color.white)
                root.alpha = 1.0f
            }
        }
    }

    override fun getItemCount(): Int = data.size

    fun getSelectedIds(): List<Int> = selectedIds.toList()

    fun updateData(newData: List<ItemPengawasData>) {
        data.clear()
        data.addAll(newData)
        // ✅ RESET SELECTION SAAT UPDATE DATA
        selectedIds.clear()
        notifyDataSetChanged()
        // ✅ TRIGGER CALLBACK SETELAH CLEAR
        onSelectionChangedListener?.invoke(0)
    }

    inner class DeliveryOrderViewHolder(val binding: ListItemCreateMaterialRequestBinding) :
        RecyclerView.ViewHolder(binding.root)
}
