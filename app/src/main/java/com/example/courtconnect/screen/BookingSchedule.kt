package com.example.courtconnect.screen

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.courtconnect.data.BookingRepository
import com.example.courtconnect.data.CourtBooking
import com.example.courtconnect.data.CourtFacility
import com.example.courtconnect.data.SportCategory
import com.example.courtconnect.data.standardTimeline
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class BookingFlowState {
    SELECTION_GRID,
    SUMMARY_CONFIRMATION,
    SUCCESS_RECEIPT
}

data class TimeSlot(
    val time: String,
    val status: String // "Available", "Booked", "Selected"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingScheduleScreen(
    bookingRepository: BookingRepository,
    userId: String,
    editingBooking: CourtBooking?,
    preSelectedSport: String,
    preSelectedDate: String,
    preSelectedCourt: String,
    onClearDiscoveryParams: () -> Unit,
    onClearEditing: () -> Unit,
    onNavigateToRecords: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentFlowState by remember { mutableStateOf(BookingFlowState.SELECTION_GRID) }
    var wasEditing by remember { mutableStateOf(false) }
    val isEditMode = editingBooking != null


    val liveBookingsDb by bookingRepository.bookingsStream.collectAsState()
    val liveCourtsDb = remember { mutableStateListOf<CourtFacility>() }
    val liveSportsDb = remember { mutableStateListOf<SportCategory>() }

    var selectedSport by remember { mutableStateOf("Netball") }
    var isSportDropdownExpanded by remember { mutableStateOf(false) }

    val calendar = Calendar.getInstance()
    var selectedDate by remember { mutableStateOf("11 March 2026") }

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val monthsArray = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
            selectedDate = "$dayOfMonth ${monthsArray[month]} $year"
        },
        calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
    )

    var selectedCourtName by remember { mutableStateOf("Select a Court") }
    var isCourtDropdownExpanded by remember { mutableStateOf(false) }
    val selectedSlots = remember { mutableStateListOf<String>() }

    // Initial Load & External Param Sync
    LaunchedEffect(Unit) {
        scope.launch {
            bookingRepository.fetchAllBookings()
            
            val courts = bookingRepository.fetchCourts()
            liveCourtsDb.clear()
            liveCourtsDb.addAll(courts)
            
            val sports = bookingRepository.fetchSports()
            liveSportsDb.clear()
            liveSportsDb.addAll(sports)

            // Prioritize Discovery params if they exist
            if (preSelectedSport.isNotEmpty()) {
                selectedSport = preSelectedSport
                selectedDate = preSelectedDate
                selectedCourtName = if (preSelectedCourt.isNotEmpty()) preSelectedCourt else "Select a Court"
                onClearDiscoveryParams()
            } else if (isEditMode && editingBooking != null) {
                val matched = courts.find { it.id == editingBooking.courtId }
                selectedSport = matched?.courtType ?: "Netball"
                selectedCourtName = matched?.courtName ?: "Select a Court"
                selectedDate = editingBooking.bookingDate
                selectedSlots.clear()
                selectedSlots.addAll(editingBooking.selectedTimeSlots)
            } else if (sports.isNotEmpty()) {
                // If neither, default to first available sport
                selectedSport = sports.first().name
            }
        }
    }

    val calculatedTimeSlots = remember(selectedSport, selectedCourtName, selectedDate, liveBookingsDb, selectedSlots.size) {
        val targetCourt = liveCourtsDb.find { it.courtName == selectedCourtName && it.courtType == selectedSport }
        
        val dbDateFormat = try {
            val uiFormat = SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH)
            val dbFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
            val date = uiFormat.parse(selectedDate)
            dbFormat.format(date!!)
        } catch (e: Exception) { selectedDate }

        val now = Calendar.getInstance()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(now.time)
        val isToday = dbDateFormat == todayStr

        standardTimeline.map { slotTimeString ->
            val isBookedInDb = liveBookingsDb.any { b ->
                b.status != "Cancelled" && b.courtId == targetCourt?.id && b.bookingDate == dbDateFormat && b.selectedTimeSlots.contains(slotTimeString)
            }

            var isPast = false
            if (isToday) {
                try {
                    val slotTimeFormat = SimpleDateFormat("h:mm a", Locale.ENGLISH)
                    val parsedSlotDate = slotTimeFormat.parse(slotTimeString)
                    val slotCalendar = Calendar.getInstance().apply {
                        this.time = parsedSlotDate!!
                        set(Calendar.YEAR, now.get(Calendar.YEAR))
                        set(Calendar.MONTH, now.get(Calendar.MONTH))
                        set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH))
                    }
                    if (now.after(slotCalendar)) isPast = true
                } catch (e: Exception) { }
            }

            val status = when {
                selectedSlots.contains(slotTimeString) -> "Selected"
                isBookedInDb || isPast -> "Booked"
                else -> "Available"
            }
            TimeSlot(slotTimeString, status)
        }
    }

    when (currentFlowState) {
        BookingFlowState.SELECTION_GRID -> {
            Column(
                modifier = Modifier.fillMaxSize().background(Color.White),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                // 🏅 Sport Selection Header (Dropdown Trigger)
                Box {
                    Row(
                        modifier = Modifier.clickable { if (!isEditMode) isSportDropdownExpanded = true }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = selectedSport, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        if (!isEditMode) Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(36.dp))
                    }
                    DropdownMenu(expanded = isSportDropdownExpanded, onDismissRequest = { isSportDropdownExpanded = false }) {
                        liveSportsDb.forEach { sport ->
                            DropdownMenuItem(
                                text = { Text(sport.name) }, 
                                onClick = { 
                                    selectedSport = sport.name
                                    selectedCourtName = "Select a Court"
                                    selectedSlots.clear()
                                    isSportDropdownExpanded = false 
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 📅 Date Row
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)) {
                    Text(text = "Date", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = { if (!isEditMode) datePickerDialog.show() },
                            modifier = Modifier.fillMaxWidth().height(45.dp),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, Color.Black)
                        ) {
                            Text(text = selectedDate, color = Color.Black, fontSize = 16.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 🏟️ Court Row
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { if (!isEditMode) isCourtDropdownExpanded = true },
                                modifier = Modifier.fillMaxWidth().height(45.dp),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, Color.Black)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = selectedCourtName, color = Color.Black)
                                    if (!isEditMode) Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.Black)
                                }
                            }
                            DropdownMenu(expanded = isCourtDropdownExpanded, onDismissRequest = { isCourtDropdownExpanded = false }, modifier = Modifier.fillMaxWidth(0.75f)) {
                                liveCourtsDb.filter { it.courtType == selectedSport }.forEach { court ->
                                    DropdownMenuItem(
                                        text = { Text(court.courtName) }, 
                                        onClick = { 
                                            selectedCourtName = court.courtName
                                            selectedSlots.clear()
                                            isCourtDropdownExpanded = false 
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(modifier = Modifier.width(150.dp), thickness = 3.dp, color = Color.Black)
                Spacer(modifier = Modifier.height(16.dp))

                Text(text = "Time Slot", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f).padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(calculatedTimeSlots) { slot ->
                        val bgColor = when (slot.status) {
                            "Booked" -> Color.LightGray
                            "Selected" -> Color(0xFFBBDEFB)
                            else -> Color(0xFFDCFCE7)
                        }
                        val contentColor = when (slot.status) {
                            "Booked" -> Color.DarkGray
                            "Selected" -> Color(0xFF1E40AF)
                            else -> Color(0xFF15803D)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .background(bgColor, shape = RoundedCornerShape(24.dp))
                                .border(1.dp, Color.Gray, RoundedCornerShape(24.dp))
                                .clickable(enabled = slot.status != "Booked") {
                                    if (slot.status == "Selected") selectedSlots.remove(slot.time) else selectedSlots.add(slot.time)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = slot.time, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = contentColor)
                                Text(text = slot.status, fontSize = 11.sp, color = contentColor)
                            }
                        }
                    }
                }

                Button(
                    onClick = { currentFlowState = BookingFlowState.SUMMARY_CONFIRMATION },
                    enabled = selectedSlots.isNotEmpty() && selectedCourtName != "Select a Court",
                    modifier = Modifier.fillMaxWidth(0.8f).height(50.dp).padding(bottom = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0000B3)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text(text = "Book Now (${selectedSlots.size} slots)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        BookingFlowState.SUMMARY_CONFIRMATION -> {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Booking Summary", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(24.dp))
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFD9E2EC))) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "$selectedSport $selectedCourtName", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        selectedSlots.forEach { Text(text = it, fontSize = 16.sp) }
                        Text(text = selectedDate, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        scope.launch {
                            val court = liveCourtsDb.find { it.courtName == selectedCourtName && it.courtType == selectedSport }
                            val record = CourtBooking(
                                bookingId = editingBooking?.bookingId ?: "",
                                userId = userId,
                                courtId = court?.id ?: 0,
                                bookingDate = selectedDate,
                                selectedTimeSlots = selectedSlots.toList(),
                                status = "Pending"
                            )
                            
                            if (isEditMode) {
                                wasEditing = true
                                bookingRepository.updateBooking(record)
                                // Removed onClearEditing() from here to keep state stable
                            } else {
                                wasEditing = false
                                bookingRepository.insertBooking(record)
                            }
                            
                            currentFlowState = BookingFlowState.SUCCESS_RECEIPT
                        }
                    },
                    enabled = selectedSlots.isNotEmpty() && selectedCourtName != "Select a Court",
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0000B3))
                ) { Text(if (isEditMode) "Update Booking" else "Confirm Booking", color = Color.White) }
            }
        }

        BookingFlowState.SUCCESS_RECEIPT -> {
            Column(modifier = Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(100.dp), tint = Color(0xFF2E7D32))
                Text(text = if (wasEditing) "Booking Updated!" else "Booking Successful!", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { 
                        onClearEditing() // Exit edit mode
                        currentFlowState = BookingFlowState.SELECTION_GRID // Reset flow
                        wasEditing = false
                        onNavigateToRecords() // Navigate
                    }, 
                    shape = RoundedCornerShape(24.dp)
                ) { Text("View My Bookings") }
            }
        }
    }
}
