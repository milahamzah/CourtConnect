package com.example.courtconnect.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.courtconnect.data.BookingRepository
import com.example.courtconnect.data.CourtBooking
import com.example.courtconnect.data.CourtFacility
import kotlinx.coroutines.launch

@Composable
fun BookingRecordsScreen(
    bookingRepository: BookingRepository,
    userId: String,
    onEditRequested: (CourtBooking) -> Unit
) {
    val scope = rememberCoroutineScope()
    var bookingToCancel by remember { mutableStateOf<CourtBooking?>(null) }

    // Collect reactive live stream arrays from Supabase
    val liveBookingsFromDb by bookingRepository.bookingsStream.collectAsState()
    
    // Filter bookings to only show the current user's records
    val myBookings = remember(liveBookingsFromDb, userId) {
        liveBookingsFromDb.filter { it.userId == userId }
    }

    val courtsMatrix = remember { mutableStateListOf<CourtFacility>() }
    var isInitialLoadingByFetch by remember { mutableStateOf(true) }

    // 📥 Live cloud sync launch data block
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                bookingRepository.fetchAllBookings()
                courtsMatrix.clear()
                courtsMatrix.addAll(bookingRepository.fetchCourts())
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isInitialLoadingByFetch = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "My Booking",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (isInitialLoadingByFetch) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (myBookings.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(text = "No booking records found.", color = Color.Gray, fontSize = 16.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(myBookings) { booking ->
                    // 🔄 Cross-Reference Lookups: Map courtId -> names
                    val matchedCourt = courtsMatrix.find { it.id == booking.courtId }

                    val facilityTitle = if (matchedCourt != null) {
                        "${matchedCourt.courtType} ${matchedCourt.courtName}"
                    } else {
                        "UMS Sports Facility"
                    }

                    BookingRecordCard(
                        booking = booking,
                        courtTitle = facilityTitle,
                        onEditClick = { onEditRequested(booking) },
                        onCancelClick = { bookingToCancel = booking }
                    )
                }
            }
        }
    }

    bookingToCancel?.let { booking ->
        AlertDialog(
            onDismissRequest = { bookingToCancel = null },
            title = { Text(text = "Cancel Booking", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
            text = { Text(text = "Are you sure you want to drop this reserved facility session slot?", fontSize = 14.sp, color = Color.DarkGray, textAlign = TextAlign.Center) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        booking.status = "Cancelled"
                        bookingRepository.updateBooking(booking)
                        bookingToCancel = null
                    }
                }) { Text(text = "Yes, Cancel Booking", color = Color(0xFFC62828), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { bookingToCancel = null }) { Text(text = "Cancel", color = Color.Gray) } },
            shape = RoundedCornerShape(24.dp), containerColor = Color(0xFFEAEAEA)
        )
    }
}

@Composable
fun BookingRecordCard(
    booking: CourtBooking,
    courtTitle: String,
    onEditClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val badgeContainerColor = when (booking.status) {
        "Completed" -> Color(0xFFDCFCE7)
        "Cancelled" -> Color(0xFFFEE2E2)
        else -> Color(0xFFDBEAFE)
    }
    val badgeContentColor = when (booking.status) {
        "Completed" -> Color(0xFF15803D)
        "Cancelled" -> Color(0xFFB91C1C)
        else -> Color(0xFF1E40AF)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFD9E2EC)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Center Title
            Text(
                text = courtTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Times and Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    booking.selectedTimeSlots.sorted().forEach { slot ->
                        Text(
                            text = formatTimeRange(slot),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    color = badgeContainerColor,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = booking.status,
                        color = badgeContentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Date and Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booking.bookingDate,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                if (booking.status == "Pending") {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        IconButton(onClick = onEditClick, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit",
                                tint = Color(0xFF4A5FC1)
                            )
                        }
                        IconButton(onClick = onCancelClick, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Cancel",
                                tint = Color(0xFFB91C1C)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatTimeRange(startTime: String): String {
    return try {
        val hourPart = startTime.substringBefore(":")
        val amPmPart = startTime.substringAfter(" ")
        val startHour = hourPart.toInt()

        // Match the image style: "2:00 PM - 2:59 PM"
        "$startTime – $startHour:59 $amPmPart"
    } catch (e: Exception) { startTime }
}
