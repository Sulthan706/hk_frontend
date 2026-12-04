package com.hkapps.hygienekleen.features.features_management.homescreen.operational.model.listoperationalbyprojectcode

data class Content(
    val beginDate: String,
    val createdAt: String,
    val employeeCode: String,
    val employeeEmail: String,
    val employeeName: String,
    val employeeNik: String,
    val employeePhone: String,
    val employeePhotoProfile: String,
    val endDate: String,
    val idEmployee: Int,
    val jobCode: String,
    val jobName: String,
    val projectCode: String,
    val projectName: String,
    val updatedAt: String,
    val listDailyAttendance : List<DailyAttendance>
)

data class DailyAttendance(
    val date : String,
    val statusAttendance : String
)