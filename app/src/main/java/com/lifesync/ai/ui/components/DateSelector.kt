
package com.lifesync.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Lavender = Color(0xFF9785CB)
private val TextMuted = Color(0xFF8F899E)

@Composable
fun DateSelector(
    dates: List<LocalDate>,
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit
) {
    val dayFormatter = DateTimeFormatter.ofPattern(
        "EEE",
        Locale.ENGLISH
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        dates.forEach { date ->

            val selected = date == selectedDate

            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(70.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (selected) Lavender
                        else Color.White
                    )
                    .clickable { onDateSelected(date) },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = date.format(dayFormatter),
                    color = if (selected) {
                        Color.White
                    } else {
                        TextMuted
                    },
                    fontSize = 10.sp
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    text = date.dayOfMonth.toString(),
                    color = if (selected) {
                        Color.White
                    } else {
                        Color(0xFF302A40)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
