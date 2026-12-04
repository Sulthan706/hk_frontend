package com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

data class ListItemPengawasResponse(
    val code : Int,
    val status : String,
    val data : List<ItemPengawasData>
)

@Parcelize
data class ItemPengawasData(
    val idMaterialRequest : Int,
    val namaItem : String,
    val namaSatuan : String,
    val quantity : Int,
    val susulan : Int,
): Parcelable