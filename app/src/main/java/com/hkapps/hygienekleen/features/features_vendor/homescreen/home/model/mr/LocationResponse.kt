package com.hkapps.hygienekleen.features.features_vendor.homescreen.home.model.mr

data class LocationResponse(
    val code: Int,
    val status: String,
    val data: List<LocationData>
)

data class LocationData(
    val idLokasi: Int,
    val namaLokasi: String
)