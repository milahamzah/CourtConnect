package com.example.courtconnect.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

val standardTimeline = listOf(
    "7:00 AM", "8:00 AM", "9:00 AM", "10:00 AM", "11:00 AM", "12:00 PM",
    "1:00 PM", "2:00 PM", "3:00 PM", "4:00 PM", "5:00 PM", "6:00 PM",
    "7:00 PM", "8:00 PM", "9:00 PM"
)

@Serializable
data class UserProfile(
    @SerialName("user_id") val userId: String = "",
    @SerialName("user_fullname") val fullName: String = "",
    @SerialName("user_email") val email: String = "",
    @SerialName("user_phonenum") val phoneNum: String = "",
    @SerialName("user_pass") val pass: String? = ""
)

@Serializable
data class SportCategory(
    @SerialName("id") val id: Int = 0,
    @SerialName("name") val name: String = ""
)

@Serializable
data class CourtFacility(
    @SerialName("court_id") val id: Long = 0,
    @SerialName("court_name") val courtName: String = "",
    @SerialName("court_type") val courtType: String = "",
    @SerialName("court_description") val description: String? = null
)

@Serializable
data class BookingHeader(
    @SerialName("booking_id") val bookingId: String? = null,
    @SerialName("user_id") val userId: String = "",
    @SerialName("booking_date") val bookingDate: String = "",
    @SerialName("booking_status") var status: String = "Pending"
)

@Serializable
data class BookingSlot(
    @SerialName("slot_id") val slotId: Long? = null,
    @SerialName("booking_id") val bookingId: String = "",
    @SerialName("court_id") val courtId: Long = 0,
    @SerialName("time_slot") val timeSlot: String = ""
)

@Serializable
data class CourtBooking(
    @SerialName("booking_id") val bookingId: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("booking_date") val bookingDate: String = "",
    @SerialName("booking_status") var status: String = "Pending",
    
    // Joined data from booking_slots
    @SerialName("booking_slots") val slots: List<BookingSlot> = emptyList(),

    // UI helpers
    val selectedTimeSlots: List<String> = emptyList(),
    val courtId: Long = 0
)
