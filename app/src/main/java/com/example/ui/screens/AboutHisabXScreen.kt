package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.HisabXCard
import com.example.ui.theme.*
import com.example.util.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutHisabXScreen(
    useBengaliDigits: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val versionLabel = if (useBengaliDigits) {
        MoneyFormatter.toBengaliDigits(BuildConfig.VERSION_NAME)
    } else {
        BuildConfig.VERSION_NAME
    }

    Scaffold(
        containerColor = BackgroundSurface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "HisabX সম্পর্কে",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "পিছনে যান",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundSurface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BackgroundSurface),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // App Identity Hero Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        PrimaryContainerMint.copy(alpha = 0.55f),
                                        CardWhite
                                    )
                                )
                            )
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.size(92.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = PrimaryTeal,
                            shadowElevation = 2.dp
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.hisabx_logo_foreground_1797749754420),
                                contentDescription = "HisabX লোগো",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(24.dp))
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = "HisabX",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp
                            ),
                            color = TextPrimary,
                            modifier = Modifier.testTag("about_app_name")
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = "ব্যক্তিগত অফলাইন হিসাব-নিকাশ ব্যবস্থাপক",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InfoBadgePill(
                                icon = Icons.Rounded.Verified,
                                text = "ভার্সন $versionLabel",
                                tint = PrimaryTeal,
                                bgColor = PrimaryContainerMint,
                                testTag = "about_version_badge"
                            )
                            InfoBadgePill(
                                icon = Icons.Rounded.OfflinePin,
                                text = "১০০% অফলাইন",
                                tint = IncomeGreen,
                                bgColor = IncomeSoftBg
                            )
                        }
                    }
                }
            }

            // Brief Offline Privacy Assurance
            item {
                HisabXCard(
                    containerColor = CardWhite,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryContainerMint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = PrimaryTeal,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "গোপনীয়তা ও নিরাপত্তা",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "HisabX সম্পূর্ণ ইন্টারনেটবিহীনভাবে আপনার ফোনে কাজ করে। আপনার আয়, ব্যয়, ধার-দেনা, ওয়ালেট ও বাজেটের সকল তথ্য শুধুমাত্র আপনার ডিভাইসেই নিরাপদ থাকে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            // Section Title
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(PrimaryTeal)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ডেভেলপার তথ্য",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
            }

            // Developer Information Card (Exact provided info only)
            item {
                HisabXCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_developer_card"),
                    cornerRadius = 22.dp,
                    borderColor = PrimaryTeal.copy(alpha = 0.22f),
                    contentPadding = PaddingValues(20.dp)
                ) {
                    // Header with avatar initial & prominent developer name
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(PrimaryTeal, PrimaryTealDark)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "ডেভেলপার",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ডেভেলপার",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = PrimaryTeal
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "মো: লাকিবুল হাসান জয়",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp
                                ),
                                color = TextPrimary,
                                modifier = Modifier.testTag("about_dev_name_bn")
                            )
                            Text(
                                text = "Md. Lakibul Hasan Joy",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = TextSecondary,
                                modifier = Modifier.testTag("about_dev_name_en")
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = DividerSoft)
                    Spacer(Modifier.height(16.dp))

                    // Designation & Organization Row
                    DeveloperDetailRow(
                        icon = Icons.Rounded.Badge,
                        label = "পদবি ও সংগঠন",
                        value = "Convener, TBT BOYz",
                        testTag = "about_dev_designation"
                    )

                    Spacer(Modifier.height(14.dp))

                    // Complete Address Row
                    DeveloperDetailRow(
                        icon = Icons.Rounded.LocationOn,
                        label = "ঠিকানা",
                        value = "ঠাকুরবাড়ি টেক, মাসুমাবাদ, ভুলতা, রূপগঞ্জ, নারায়ণগঞ্জ",
                        testTag = "about_dev_address"
                    )
                }
            }

            // Developed By Signature Section
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_signature_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = PrimaryContainerMint.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "DEVELOPED BY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            ),
                            color = PrimaryTeal
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "মো: লাকিবুল হাসান জয়",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Md. Lakibul Hasan Joy",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = "Convener, TBT BOYz",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PrimaryTeal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(PrimaryContainerMint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PrimaryTeal,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary,
                lineHeight = 23.sp,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun InfoBadgePill(
    icon: ImageVector,
    text: String,
    tint: Color,
    bgColor: Color,
    testTag: String = ""
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.2f)),
        modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint
            )
        }
    }
}
