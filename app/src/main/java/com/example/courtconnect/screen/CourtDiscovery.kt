package com.example.courtconnect.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.courtconnect.R
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.courtconnect.data.BookingRepository
import com.example.courtconnect.data.CourtFacility
import com.example.courtconnect.data.standardTimeline
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

data class CalendarDay(
    val dayNumber: Int,
    val status: String
)

@Composable
fun CourtDiscoveryScreen(
    bookingRepository: BookingRepository,
    onBookNowClick: (sport: String, courtName: String, monthName: String, day: Int) -> Unit
) {
    val liveCourtsDb = remember { mutableStateListOf<CourtFacility>() }
    var selectedCourt by remember { mutableStateOf<CourtFacility?>(null) }
    var currentYearMonth by remember { mutableStateOf(YearMonth.of(2026, 6)) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val targetedMonthLabel = currentYearMonth.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    
    // 🚀 THE LIVE DATA SOURCE OF TRUTH PIPELINE
    val liveBookingsDb by bookingRepository.bookingsStream.collectAsState()

    // Calculate occupancy map from the repository's live stream
    val slotOccupancyMap = remember(liveBookingsDb, selectedCourt) {
        val courtId = selectedCourt?.id
        if (courtId == null) emptyMap<String, Int>()
        else {
            liveBookingsDb
                .filter { it.status != "Cancelled" && it.courtId == courtId }
                .flatMap { booking ->
                    // Count each individual slot booked for this date/court
                    booking.selectedTimeSlots.map { booking.bookingDate to it }
                }
                .groupBy { it.first }
                .mapValues { it.value.size }
        }
    }

    LaunchedEffect(Unit) {
        scope.launch {
            bookingRepository.fetchAllBookings()
        }
        val courts = bookingRepository.fetchCourts()
        liveCourtsDb.clear()
        liveCourtsDb.addAll(courts)
        if (courts.isNotEmpty() && selectedCourt == null) {
            selectedCourt = courts.first()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFDCEFFF))
            .verticalScroll(scrollState)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        CourtDropdown(
            selectedCourt = selectedCourt,
            courtsList = liveCourtsDb,
            onCourtSelected = { selectedCourt = it }
        )

        Spacer(modifier = Modifier.height(4.dp))

        CalendarView(
            currentYearMonth = currentYearMonth,
            selectedCourt = selectedCourt,
            slotOccupancyMap = slotOccupancyMap,
            onMonthChange = { currentYearMonth = it },
            onDateClick = { dayNumber ->
                selectedCourt?.let {
                    onBookNowClick(it.courtType, it.courtName, targetedMonthLabel, dayNumber)
                }
            }
        )

        CalendarLegend()

        Spacer(modifier = Modifier.height(4.dp))

        selectedCourt?.let {
            CourtDetailsCard(details = it)
        }
    }
}

@Composable
fun CourtDropdown(
    selectedCourt: CourtFacility?,
    courtsList: List<CourtFacility>,
    onCourtSelected: (CourtFacility) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val displayTitle = selectedCourt?.let { "${it.courtType} ${it.courtName}" } ?: "Select Court"

    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(Color.White, RoundedCornerShape(14.dp))
                .border(1.5.dp, Color(0xFF4A5FC1).copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = displayTitle, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color(0xFF2D3748))
            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF4A5FC1), modifier = Modifier.size(28.dp))
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth(0.9f).background(Color.White, RoundedCornerShape(12.dp))
        ) {
            courtsList.forEach { court ->
                val itemTitle = "${court.courtType} ${court.courtName}"
                DropdownMenuItem(
                    text = {
                        Text(
                            text = itemTitle, fontSize = 16.sp,
                            fontWeight = if (court.id == selectedCourt?.id) FontWeight.Bold else FontWeight.Normal,
                            color = if (court.id == selectedCourt?.id) Color(0xFF4A5FC1) else Color(0xFF2D3748)
                        )
                    },
                    onClick = {
                        onCourtSelected(court)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun CalendarView(
    currentYearMonth: YearMonth,
    selectedCourt: CourtFacility?,
    slotOccupancyMap: Map<String, Int>,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    onDateClick: (Int) -> Unit
) {
    val daysInMonth = currentYearMonth.lengthOfMonth()
    val firstDayOfWeekOffset = currentYearMonth.atDay(1).dayOfWeek.value % 7

    val dynamicDays = remember(currentYearMonth, selectedCourt, slotOccupancyMap) {
        List(daysInMonth) { index ->
            val day = index + 1
            // Database format is YYYY-MM-DD
            val dbDateString = String.format(Locale.ENGLISH, "%d-%02d-%02d", currentYearMonth.year, currentYearMonth.monthValue, day)
            val registeredSlotsCount = slotOccupancyMap[dbDateString] ?: 0

            val date = currentYearMonth.atDay(day)
            val isSunday = date.dayOfWeek == java.time.DayOfWeek.SUNDAY

            val status = when {
                isSunday -> "Closed"
                registeredSlotsCount >= standardTimeline.size -> "Booked"
                else -> "Available"
            }
            CalendarDay(dayNumber = day, status = status)
        }
    }

    val monthTitle = currentYearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).uppercase()
    val yearTitle = currentYearMonth.year

    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onMonthChange(currentYearMonth.minusMonths(1)) }) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Prev", tint = Color(0xFF4A5FC1), modifier = Modifier.size(28.dp))
                }
                Text(
                    text = "$monthTitle $yearTitle",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color(0xFF4A5FC1),
                    letterSpacing = 1.sp
                )
                IconButton(onClick = { onMonthChange(currentYearMonth.plusMonths(1)) }) {
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next", tint = Color(0xFF4A5FC1), modifier = Modifier.size(28.dp))
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                val daysOfWeek = listOf("SU", "MO", "TU", "WE", "TH", "FR", "SA")
                daysOfWeek.forEach { day ->
                    Text(text = day, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF718096).copy(alpha = 0.6f), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().height(275.dp),
                userScrollEnabled = false
            ) {
                items(firstDayOfWeekOffset) { Box(modifier = Modifier.aspectRatio(1f)) }
                items(dynamicDays) { day ->
                    CalendarDayButton(dayNumber = day.dayNumber, status = day.status, onDateSelected = onDateClick)
                }
            }
        }
    }
}

@Composable
fun CalendarDayButton(dayNumber: Int, status: String, onDateSelected: (Int) -> Unit) {
    val backgroundColor = when (status) {
        "Available" -> Color(0xFF90EE90)
        "Booked" -> Color(0xFFFF9191)
        else -> Color(0xFFE2E8F0)
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(enabled = status == "Available") { onDateSelected(dayNumber) },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = dayNumber.toString(),
            fontWeight = FontWeight.Bold,
            color = if (status == "Closed") Color.Gray else Color(0xFF2D3748),
            fontSize = 13.sp
        )
    }
}

@Composable
fun CalendarLegend() {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        LegendItem(color = Color(0xFF90EE90), label = "Available")
        LegendItem(color = Color(0xFFFF9191), label = "Full/Booked")
        LegendItem(color = Color(0xFFE2E8F0), label = "Closed")
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color).border(0.5.dp, Color.Gray.copy(alpha = 0.3f), CircleShape))
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF718096))
    }
}

private fun resolveCourtPhotoRes(details: CourtFacility): Int? {
    val key = "${details.courtType} ${details.courtName}".lowercase(Locale.ENGLISH)
    val isOutdoor = "outdoor" in key
    return when {
        "netball" in key -> if (isOutdoor) R.drawable.netball_out else R.drawable.netball_in
        "badminton" in key -> if (isOutdoor) R.drawable.badminton_out else R.drawable.badminton_in
        "basketball" in key -> if (isOutdoor) R.drawable.basketball_out else R.drawable.basketball_in
        "futsal" in key -> if (isOutdoor) R.drawable.futsal_out else R.drawable.futsal_in
        else -> null
    }
}
@Composable
fun CourtDetailsCard(details: CourtFacility) {
    val photoRes = remember(details.id, details.courtType, details.courtName) {
        resolveCourtPhotoRes(details)
    }
    var showPhotoPreview by remember(details.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(85.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFF2F6FF))
                    .clickable(enabled = photoRes != null) { showPhotoPreview = true },
                contentAlignment = Alignment.Center
            ) {
                if (photoRes != null) {
                    Image(
                        painter = painterResource(id = photoRes),
                        contentDescription = "${details.courtName} photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(imageVector = Icons.Default.Place, contentDescription = null, tint = Color(0xFF4A5FC1), modifier = Modifier.size(36.dp))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = details.courtName, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color(0xFF1A202C))
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF718096), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "UMS Sports Complex", fontSize = 12.sp, color = Color(0xFF718096), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        details.description?.let {
            Text(text = it, fontSize = 13.sp, color = Color(0xFF4A5568), lineHeight = 18.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp))
        }
    }

    if (showPhotoPreview && photoRes != null) {
        Dialog(
            onDismissRequest = { showPhotoPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .clickable { showPhotoPreview = false }
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Image(
                            painter = painterResource(id = photoRes),
                            contentDescription = "${details.courtName} large photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = details.courtName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color(0xFF1A202C)
                            )
                            TextButton(onClick = { showPhotoPreview = false }) {
                                Text("Close")
                            }
                        }
                    }
                }
            }
        }
    }
}
