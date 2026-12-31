package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.SmartImage
import com.example.ui.components.bounceClick
import com.example.ui.theme.DarkOrangeGlow
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.PitchBlackCanvas
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SkyBlueGlow
import com.example.util.ImageDataUtils

private val RAJASTHAN_DISTRICTS = listOf(
    "Jaipur", "Jodhpur", "Udaipur", "Kota", "Ajmer", "Bikaner",
    "Alwar", "Bharatpur", "Dholpur", "Sikar", "Nagaur", "Pali",
    "Barmer", "Jaisalmer", "Chittorgarh", "Bhilwara", "Jhunjhunu", "Churu",
    "Sri Ganganagar", "Hanumangarh", "Bundi", "Jhalawar", "Tonk",
    "Sawai Madhopur", "Karauli", "Dausa", "Rajsamand", "Banswara",
    "Dungarpur", "Pratapgarh", "Baran", "Sirohi", "Jalore"
)

@Composable
fun ProfileEditScreen(
    initialName: String,
    initialNickname: String,
    initialDistrict: String,
    initialEmail: String,
    initialMobile: String,
    initialPhotoUrl: String?,
    onSaveProfile: (name: String, nickname: String, district: String, email: String, mobile: String, photoUrl: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    var name by remember(initialName) { mutableStateOf(initialName) }
    var nickname by remember(initialNickname) { mutableStateOf(initialNickname) }
    var district by remember(initialDistrict) { mutableStateOf(initialDistrict) }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var mobile by remember(initialMobile) { mutableStateOf(initialMobile) }
    var photoUrl by remember(initialPhotoUrl) { mutableStateOf(initialPhotoUrl.orEmpty()) }
    var photoStatusHint by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val compact = ImageDataUtils.uriToCompactDataUri(context, uri, maxDimPx = 280, quality = 60)
            if (compact != null) {
                photoUrl = compact
                photoStatusHint = "✓ New gallery photo selected"
            } else {
                photoStatusHint = "Could not load photo. Try a different image."
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SkyBlueGlow,
        unfocusedBorderColor = Color(0xFF28344B),
        focusedLabelColor = DarkOrangeGlow,
        unfocusedLabelColor = Color(0xFF94A3B8),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = DarkOrangeGlow
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlackCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("profile_edit_back_btn")) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Column {
                    Text(
                        text = "Edit Student Profile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "प्रोफ़ाइल, जिला, फोटो व संपर्क विवरण अपडेट करें",
                        fontFamily = DevanagariFontFamily,
                        fontSize = 11.sp,
                        color = SkyBlueGlow
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar Hero Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0C1220),
                border = BorderStroke(1.6.dp, Brush.linearGradient(listOf(DarkOrangeGlow, SkyBlueGlow))),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.BottomEnd,
                        modifier = Modifier.size(104.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .clip(CircleShape)
                                .border(3.dp, Brush.linearGradient(listOf(DarkOrangeGlow, SkyBlueGlow)), CircleShape)
                                .bounceClick {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .testTag("profile_photo_avatar")
                        ) {
                            if (photoUrl.isNotBlank()) {
                                SmartImage(
                                    model = photoUrl,
                                    contentDescription = "Profile Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.img_student_avatar),
                                    contentDescription = "Default Profile Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = DarkOrangeGlow,
                            border = BorderStroke(2.dp, PitchBlackCanvas),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .bounceClick {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .testTag("profile_pick_photo_fab")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.PhotoCamera,
                                    contentDescription = "Change Profile Photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            border = BorderStroke(1.dp, SkyBlueGlow),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profile_change_photo_btn")
                        ) {
                            Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = SkyBlueGlow, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Change Photo", color = SkyBlueGlow, fontWeight = FontWeight.Bold)
                        }
                        if (photoUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    photoUrl = ""
                                    photoStatusHint = "Photo cleared (will use default avatar)"
                                },
                                border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.7f)),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Remove", color = RoseAlert, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    photoStatusHint?.let { hint ->
                        Text(hint, fontSize = 11.sp, color = SkyBlueGlow)
                    }
                }
            }

            // Form Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0C1220),
                border = BorderStroke(1.2.dp, Color(0xFF1F2B40)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name (पूरा नाम)") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = DarkOrangeGlow) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("Nickname / Bio (उपनाम)") },
                        placeholder = { Text("e.g., Future RAS Officer", color = Color(0xFF64748B)) },
                        leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, tint = SkyBlueGlow) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_nickname_input")
                    )

                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        label = { Text("District / Zila (अपना जिला)") },
                        placeholder = { Text("e.g., Jaipur, Dholpur, Jodhpur", color = Color(0xFF64748B)) },
                        leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null, tint = DarkOrangeGlow) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_district_input")
                    )

                    // Quick Rajasthan Districts Horizontal Selector
                    Text(
                        text = "Quick Select District (जिला चुनें):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkyBlueGlow
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RAJASTHAN_DISTRICTS.forEach { d ->
                            val selected = district.equals(d, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { district = d },
                                label = { Text(d, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DarkOrangeGlow.copy(alpha = 0.25f),
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFF131B2E),
                                    labelColor = Color(0xFFCBD5E1)
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = Color(0xFF28344B),
                                    selectedBorderColor = DarkOrangeGlow
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email ID (ईमेल आईडी)") },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = SkyBlueGlow) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_email_input")
                    )

                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { input ->
                            val cleaned = input.filter { it.isDigit() || it == '+' || it == ' ' }.take(16)
                            mobile = cleaned
                        },
                        label = { Text("Mobile Number (मोबाइल नंबर)") },
                        placeholder = { Text("e.g., 9876543210", color = Color(0xFF64748B)) },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = DarkOrangeGlow) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_mobile_input")
                    )
                }
            }

            Button(
                onClick = {
                    onSaveProfile(
                        name.trim().ifBlank { "Student" },
                        nickname.trim(),
                        district.trim(),
                        email.trim(),
                        mobile.trim(),
                        photoUrl.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkOrangeGlow,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .height(52.dp)
                    .testTag("profile_save_btn")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Profile & Sync", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
