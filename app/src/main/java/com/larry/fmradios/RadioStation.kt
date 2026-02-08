package com.larry.fmradios

import com.google.gson.annotations.SerializedName

// 1. The Container
// This matches the top-level "stations" list in your JSON file
data class StationList(
    @SerializedName("stations") val stations: List<RadioStation>
)

// 2. The Object
// This represents a single station from your Cleveland list
data class RadioStation(
    @SerializedName("display") val display: String,       // e.g., "88.1"
    @SerializedName("callLetters") val callLetters: String, // e.g., "WZIP"
    @SerializedName("location") val location: String,     // e.g., "Akron"
    @SerializedName("streamUrl") val streamUrl: String    // The audio link
)