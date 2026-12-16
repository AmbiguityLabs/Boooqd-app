package com.example.openshelf.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.ui.components.LearnMoreAccordionCard
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdChipBorder
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance

private data class LegalSection(val heading: String, val body: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalScreen(
    docKind: LegalDocKind,
    lang: AppLang,
    onSelectDoc: (LegalDocKind) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isBn = lang == AppLang.BN

    val sections = when (docKind) {
        LegalDocKind.PRIVACY -> if (isBn) {
            listOf(
                LegalSection("১. আমরা কী তথ্য সংগ্রহ করি", "সাইন-ইন করার সময় Google অ্যাকাউন্ট থেকে কেবল আপনার নাম, ইমেইল ও প্রোফাইল ছবি সংরক্ষণ করা হয়। পড়ার অগ্রগতি, বুকমার্ক ও অফলাইন ক্যাশ আপনার ডিভাইস এবং নিরাপদ অ্যাকাউন্টে থাকে।"),
                LegalSection("২. কোনো বিজ্ঞাপন বা ট্র্যাকার নয়", "boooqd কোনো তৃতীয় পক্ষের বিজ্ঞাপন নেটওয়ার্কের সাথে আপনার ব্যক্তিগত ডেটা বিক্রি বা শেয়ার করে না।"),
                LegalSection("৩. ডেটা মুছে ফেলার অধিকার", "আপনি যেকোনো সময় আপনার আপলোড করা বই মুছে ফেলতে পারেন অথবা support@boooqd.com-এ ইমেইল করে সম্পূর্ণ অ্যাকাউন্ট মুছে ফেলার অনুরোধ করতে পারেন।"),
            )
        } else {
            listOf(
                LegalSection("1. Data We Collect", "When signing in with native Google Sign-In, boooqd stores only your account ID, display name, email, and optional profile bio. Reading progress, bookmarks, and offline PDF caches stay private to your account and device."),
                LegalSection("2. Zero Ad Tracking", "boooqd never sells reader data or embeds third-party advertising trackers."),
                LegalSection("3. Deletion & Control", "You can delete your own uploaded books at any time from your Profile or contact support@boooqd.com to request full account removal."),
            )
        }
        LegalDocKind.DMCA -> if (isBn) {
            listOf(
                LegalSection("১. কপিরাইট ও ন্যায্য ব্যবহার নীতি", "boooqd পাবলিক ডোমেইন, ওপেন-লাইসেন্সড ও কমিউনিটি-অনুমোদিত বইয়ের উন্মুক্ত ডিজিটাল লাইব্রেরি। মেধাস্বত্ব লঙ্ঘনকারী কোনো কনটেন্ট এখানে অনুমোদিত নয়।"),
                LegalSection("২. তাৎক্ষণিক অপসারণ (Takedown)", "আপনি যদি কোনো বইয়ের কপিরাইট স্বত্বাধিকারী হন এবং তা সরাতে চান, তবে বইয়ের শিরোনাম, লিংক ও মালিকানার প্রমাণসহ support@boooqd.com-এ ইমেইল করুন অথবা বইয়ের পেজ থেকে 'রিপোর্ট' বাটন ব্যবহার করুন।"),
                LegalSection("৩. দ্রুত পর্যালোচনা", "যাচাইকৃত DMCA অনুরোধ পাওয়ার ২৪–৪৮ ঘণ্টার মধ্যে সংশ্লিষ্ট ফাইলটি স্টোরেজ ও ক্যাটালগ থেকে স্থায়ীভাবে অপসারণ করা হয়।"),
            )
        } else {
            listOf(
                LegalSection("1. Respect for Intellectual Property", "boooqd is an open archival library for public-domain, openly licensed, and authorized works. Unauthorized copyrighted material is strictly prohibited."),
                LegalSection("2. Submitting a Takedown Notice", "Rights holders may report any title directly via the in-app Report button or email support@boooqd.com with the book title, URL, and ownership statement."),
                LegalSection("3. Prompt Removal", "Verified DMCA takedown notices are reviewed and removed permanently from catalog and boooqd storage within 24–48 hours."),
            )
        }
        LegalDocKind.TERMS -> if (isBn) {
            listOf(
                LegalSection("১. ব্যবহারের শর্তাবলি", "boooqd ব্যবহারের মাধ্যমে আপনি কেবল ব্যক্তিগত অধ্যয়ন ও গবেষণার উদ্দেশ্যে নথি পড়বেন এবং স্বয়ংক্রিয় স্ক্র্যাপিং বা অপব্যবহার থেকে বিরত থাকবেন।"),
                LegalSection("২. কন্ট্রিবিউটর দায়বদ্ধতা", "যেকোনো PDF আপলোড করার আগে আপলোডকারী নিশ্চিত করেন যে ফাইলটি ম্যালওয়্যারমুক্ত এবং শেয়ার করার বৈধ অধিকার রয়েছে।"),
                LegalSection("৩. কোটা ও নিরাপত্তা", "সবার জন্য দ্রুতগতির সেবা নিশ্চিত করতে দৈনিক ভিউ, ডাউনলোড ও আপলোড কোটা প্রযোজ্য হতে পারে।"),
            )
        } else {
            listOf(
                LegalSection("1. Acceptable Use", "boooqd is provided for personal reading, study, and research. Automated scraping, credential abuse, or bypassing service limits is prohibited."),
                LegalSection("2. Contributor Responsibility", "Uploaders warrant that submitted PDFs are malware-free and lawfully shareable under open licenses or public domain."),
                LegalSection("3. Fair-Use Quotas", "Daily read, download, and upload quotas help keep the open archive fast and sustainable for every reader."),
            )
        }
    }

    BoooqdAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
        val glass = LocalBoooqdGlass.current
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (docKind) {
                                LegalDocKind.PRIVACY -> if (isBn) "গোপনীয়তা নীতি" else "Privacy Policy"
                                LegalDocKind.DMCA -> if (isBn) "DMCA ও কপিরাইট" else "DMCA & Copyright"
                                LegalDocKind.TERMS -> if (isBn) "ব্যবহারের শর্তাবলি" else "Terms of Service"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_button")) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = glass.barBg),
                )
            },
            containerColor = Color.Transparent,
        ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = docKind == LegalDocKind.PRIVACY,
                        onClick = { onSelectDoc(LegalDocKind.PRIVACY) },
                        border = boooqdChipBorder(selected = docKind == LegalDocKind.PRIVACY),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(if (isBn) "গোপনীয়তা" else "Privacy") },
                    )
                    FilterChip(
                        selected = docKind == LegalDocKind.DMCA,
                        onClick = { onSelectDoc(LegalDocKind.DMCA) },
                        border = boooqdChipBorder(selected = docKind == LegalDocKind.DMCA),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text("DMCA") },
                    )
                    FilterChip(
                        selected = docKind == LegalDocKind.TERMS,
                        onClick = { onSelectDoc(LegalDocKind.TERMS) },
                        border = boooqdChipBorder(selected = docKind == LegalDocKind.TERMS),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(if (isBn) "শর্তাবলি" else "Terms") },
                    )
                }
            }

            item {
                var expandedIndex by remember(docKind) { mutableIntStateOf(0) }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    sections.forEachIndexed { idx, sec ->
                        LearnMoreAccordionCard(
                            title = sec.heading,
                            expanded = expandedIndex == idx,
                            onToggle = { expandedIndex = if (expandedIndex == idx) -1 else idx },
                            modifier = Modifier.boooqdStaggeredEntrance(idx),
                        ) {
                            Text(
                                text = sec.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@boooqd.com"))
                        runCatching { context.startActivity(intent) }
                    },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("legal_contact_button"),
                ) {
                    Icon(
                        Icons.Outlined.MailOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("support@boooqd.com")
                }
            }
        }
    }
    }
}
