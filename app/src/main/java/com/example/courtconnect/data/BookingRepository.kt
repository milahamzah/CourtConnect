package com.example.courtconnect.data

import android.util.Log
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

class BookingRepository {
    private val client = SupabaseClient.client

    // THE LIVE DATA SOURCE OF TRUTH PIPELINE
    private val _bookingsStream = MutableStateFlow<List<CourtBooking>>(emptyList())
    val bookingsStream: StateFlow<List<CourtBooking>> = _bookingsStream.asStateFlow()

    /**
     * Fetches all bookings and their associated slots using a JOIN.
     */
    suspend fun fetchAllBookings(): List<CourtBooking> = withContext(Dispatchers.IO) {
        try {
            Log.d("SupabaseSystem", "Querying remote bookings with joined slots...")

            // Fetch bookings and include nested booking_slots
            val list = client.postgrest["bookings"]
                .select(Columns.raw("*, booking_slots(*)"))
                .decodeList<CourtBooking>()
                .map { booking ->
                    // Map the nested slot objects back to a simple string list for the UI
                    booking.copy(
                        selectedTimeSlots = booking.slots.map { it.timeSlot },
                        courtId = booking.slots.firstOrNull()?.courtId ?: 0
                    )
                }

            Log.d("SupabaseSystem", "Successfully downloaded ${list.size} joined records.")
            _bookingsStream.value = list
            list
        } catch (e: Exception) {
            Log.e("SupabaseSystem", "CRITICAL FETCH FAILURE: ${e.localizedMessage}")
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun fetchCourts(): List<CourtFacility> = withContext(Dispatchers.IO) {
        try {
            client.postgrest["courts"].select().decodeList<CourtFacility>()
        } catch (e: Exception) {
            Log.e("SupabaseSystem", "Courts matrix download failed: ${e.localizedMessage}")
            emptyList()
        }
    }

    /**
     * Map unique court_types from the courts table to emulate the old Sports table.
     */
    suspend fun fetchSports(): List<SportCategory> = withContext(Dispatchers.IO) {
        try {
            val courts = fetchCourts()
            courts.map { it.courtType }.distinct().mapIndexed { index, name ->
                SportCategory(id = index + 1, name = name)
            }
        } catch (e: Exception) {
            Log.e("SupabaseSystem", "Sports synthesis failed: ${e.localizedMessage}")
            emptyList()
        }
    }

    suspend fun getCurrentUserId(): String? = withContext(Dispatchers.IO) {
        try {
            client.auth.currentUserOrNull()?.id
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Handles dual-table insertion for the new normalized schema with CR-01 double-booking prevention.
     */
    suspend fun insertBooking(booking: CourtBooking): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d("SupabaseSystem", "Step 1: Validating slot availability for User: ${booking.userId}")

            // Format date to YYYY-MM-DD if it's in "D MMMM YYYY" format
            val formattedDate = try {
                val inputFormat = SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH)
                val outputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                val date = inputFormat.parse(booking.bookingDate)
                outputFormat.format(date!!)
            } catch (e: Exception) {
                booking.bookingDate // Fallback if already formatted
            }

            // [CR-01] Check existing bookings on the same date & court before inserting
            val existingBookings = client.postgrest["bookings"]
                .select(Columns.raw("*, booking_slots(*)"))
                .decodeList<CourtBooking>()
                .filter { it.bookingDate == formattedDate && it.status != "Cancelled" }

            val takenSlots = existingBookings
                .flatMap { it.slots }
                .filter { it.courtId == booking.courtId }
                .map { it.timeSlot }
                .toSet()

            val conflictingSlot = booking.selectedTimeSlots.firstOrNull { it in takenSlots }
            if (conflictingSlot != null) {
                Log.w("SupabaseSystem", "Double booking prevented: court ${booking.courtId} on $formattedDate at $conflictingSlot is already booked.")
                return@withContext false
            }

            // 1. Create the booking header
            val header = BookingHeader(
                userId = booking.userId,
                bookingDate = formattedDate,
                status = booking.status
            )

            val response = client.postgrest["bookings"].insert(header) {
                select()
            }
            val insertedHeader = response.decodeSingle<BookingHeader>()

            val finalBookingId = insertedHeader.bookingId ?: ""
            Log.d("SupabaseSystem", "Step 2: Inserting ${booking.selectedTimeSlots.size} slots for Booking ID: $finalBookingId")

            if (finalBookingId.isNotEmpty() && booking.selectedTimeSlots.isNotEmpty()) {
                // 2. Insert each time slot as a separate row in booking_slots
                val slotsToInsert = booking.selectedTimeSlots.map { time ->
                    BookingSlot(
                        bookingId = finalBookingId,
                        courtId = booking.courtId,
                        timeSlot = time
                    )
                }

                client.postgrest["booking_slots"].insert(slotsToInsert)
                Log.d("SupabaseSystem", "Successfully inserted into booking_slots.")
            }

            Log.d("SupabaseSystem", "Transactional insert complete.")
            fetchAllBookings()
            true
        } catch (e: Exception) {
            Log.e("SupabaseSystem", "CRITICAL INSERTION ERROR: ${e.localizedMessage}")
            e.printStackTrace()
            false
        }
    }

    suspend fun updateBooking(booking: CourtBooking) = withContext(Dispatchers.IO) {
        try {
            Log.d("SupabaseSystem", "Updating booking ${booking.bookingId} to status: ${booking.status}")

            // Format date to YYYY-MM-DD if it's in "D MMMM YYYY" format
            val formattedDate = try {
                val inputFormat = SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH)
                val outputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                val date = inputFormat.parse(booking.bookingDate)
                outputFormat.format(date!!)
            } catch (e: Exception) {
                booking.bookingDate // Fallback if already formatted
            }

            // 1. Update the main booking record
            client.postgrest["bookings"].update(
                mapOf(
                    "booking_status" to booking.status,
                    "booking_date" to formattedDate
                )
            ) {
                filter {
                    eq("booking_id", booking.bookingId)
                }
            }

            // 2. Refresh slots if they were part of the update
            if (booking.selectedTimeSlots.isNotEmpty()) {
                Log.d("SupabaseSystem", "Refreshing slots for booking ${booking.bookingId}")
                // Remove existing slots for this booking to release them
                client.postgrest["booking_slots"].delete {
                    filter {
                        eq("booking_id", booking.bookingId)
                    }
                }

                // Insert the new set of slots
                val slotsToInsert = booking.selectedTimeSlots.map { time ->
                    BookingSlot(
                        bookingId = booking.bookingId,
                        courtId = booking.courtId,
                        timeSlot = time
                    )
                }
                client.postgrest["booking_slots"].insert(slotsToInsert)
            }

            Log.d("SupabaseSystem", "Update complete for booking ${booking.bookingId}")
            fetchAllBookings()
        } catch (e: Exception) {
            Log.e("SupabaseSystem", "CRITICAL UPDATE ERROR: ${e.localizedMessage}")
            e.printStackTrace()
        }
    }

    suspend fun deleteBooking(bookingId: String) = withContext(Dispatchers.IO) {
        try {
            Log.d("SupabaseSystem", "Deleting booking: $bookingId")
            client.postgrest["bookings"].delete {
                filter {
                    eq("booking_id", bookingId)
                }
            }
            fetchAllBookings()
        } catch (e: Exception) {
            Log.e("SupabaseSystem", "CRITICAL DELETION ERROR: ${e.localizedMessage}")
            e.printStackTrace()
        }
    }

    suspend fun updateUserProfile(userId: String, name: String, email: String, phone: String, pass: String) = withContext(Dispatchers.IO) {
        try {
            Log.d("SupabaseSystem", "Updating profile for User: $userId")

            // 1. Update public.users table
            client.postgrest["users"].update(
                mapOf(
                    "user_fullname" to name,
                    "user_email" to email,
                    "user_phonenum" to phone,
                    "user_pass" to pass
                )
            ) {
                filter {
                    eq("user_id", userId)
                }
            }

            // 2. Update Supabase Auth password
            // This ensures the user can log in with the new password next time
            try {
                client.auth.updateUser {
                    password = pass
                }
                Log.d("SupabaseSystem", "Auth password update successful.")
            } catch (authError: Exception) {
                Log.e("SupabaseSystem", "Auth update failed: ${authError.localizedMessage}")
            }

            Log.d("SupabaseSystem", "Profile update successful.")
            true
        } catch (e: Exception) {
            Log.e("SupabaseSystem", "PROFILE UPDATE ERROR: ${e.localizedMessage}")
            e.printStackTrace()
            false
        }
    }
}