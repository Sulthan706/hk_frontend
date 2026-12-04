package com.hkapps.hygienekleen.features.features_management.homescreen.project.model.beritaacara

data class BeritaAcaraResponse(
    val code: Int,
    val status: String,
    val data: List<BeritaAcaraDetail>
)

data class BeritaAcaraDetail(
    val idDetailEmployeeProject: Int,
    val employeeId: Int,
    val employeeName: String,
    val employeeCode: String,
    val employeePhotoProfile: String,
    val dateTime: String,
    val reasonType: String,
    val reason: String,
    val pembuatBA: String
)
