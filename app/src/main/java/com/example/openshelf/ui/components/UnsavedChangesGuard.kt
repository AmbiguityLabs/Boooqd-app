package com.example.openshelf.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.openshelf.model.AppLang
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone

enum class UnsavedWarningContext {
    UPLOAD_DRAFT,
    BOOKLIST_STUDIO,
    AUTHOR_SHOWCASE,
    PROFILE_EDIT,
    BOOK_REVIEW,
    BOOK_REPORT,
    BOOK_REQUEST,
    NOTE_COMPOSER,
    INLINE_NOTE_EDIT,
    PDF_SIGNATURE,
    ADMIN_REJECT_NOTE,
}

private data class UnsavedCopy(
    val icon: ImageVector,
    val titleEn: String,
    val titleBn: String,
    val bodyEn: String,
    val bodyBn: String,
    val saveLabelEn: String,
    val saveLabelBn: String,
    val keepLabelEn: String,
    val keepLabelBn: String,
    val discardLabelEn: String,
    val discardLabelBn: String,
)

private fun copyFor(context: UnsavedWarningContext): UnsavedCopy = when (context) {
    UnsavedWarningContext.UPLOAD_DRAFT -> UnsavedCopy(
        icon = Icons.Outlined.CloudUpload,
        titleEn = "Leave your upload draft?",
        titleBn = "আপলোডের খসড়া ছেড়ে যাবেন?",
        bodyEn = "You've already started preparing this book. If you leave now, the file and details you entered will be cleared.",
        bodyBn = "আপনি ইতিমধ্যেই বইটির তথ্য সাজানো শুরু করেছেন। এখন বের হয়ে গেলে ফাইল ও লেখাগুলো মুছে যাবে।",
        saveLabelEn = "Submit now",
        saveLabelBn = "এখনই জমা দিন",
        keepLabelEn = "Keep editing",
        keepLabelBn = "সম্পাদনা চালিয়ে যান",
        discardLabelEn = "Discard draft",
        discardLabelBn = "খসড়া বাদ দিন",
    )

    UnsavedWarningContext.BOOKLIST_STUDIO -> UnsavedCopy(
        icon = Icons.Outlined.CollectionsBookmark,
        titleEn = "Save your booklist first?",
        titleBn = "বুকলিস্টটি আগে সেভ করবেন?",
        bodyEn = "You've made changes to this booklist that haven't been saved yet.",
        bodyBn = "এই বুকলিস্টে আপনার করা পরিবর্তনগুলো এখনো সংরক্ষণ করা হয়নি।",
        saveLabelEn = "Save booklist",
        saveLabelBn = "বুকলিস্ট সেভ করুন",
        keepLabelEn = "Keep editing",
        keepLabelBn = "সম্পাদনা চালিয়ে যান",
        discardLabelEn = "Discard changes",
        discardLabelBn = "পরিবর্তন বাদ দিন",
    )

    UnsavedWarningContext.AUTHOR_SHOWCASE -> UnsavedCopy(
        icon = Icons.Outlined.AutoAwesome,
        titleEn = "Your showcase edits aren't saved",
        titleBn = "শোকেসের পরিবর্তনগুলো সেভ হয়নি",
        bodyEn = "You've updated your showcase layout, tagline, or Top 10 picks. Want to save before heading back?",
        bodyBn = "আপনার শোকেস সাজানো, স্লোগান বা সেরা ১০ তালিকা এখনো সেভ করা হয়নি। বের হওয়ার আগে সেভ করতে চান?",
        saveLabelEn = "Save showcase",
        saveLabelBn = "শোকেস সেভ করুন",
        keepLabelEn = "Keep editing",
        keepLabelBn = "সম্পাদনা চালিয়ে যান",
        discardLabelEn = "Discard changes",
        discardLabelBn = "পরিবর্তন বাদ দিন",
    )

    UnsavedWarningContext.PROFILE_EDIT -> UnsavedCopy(
        icon = Icons.Outlined.PersonOutline,
        titleEn = "Leave your profile edits behind?",
        titleBn = "প্রোফাইলের পরিবর্তনগুলো রেখে যাবেন?",
        bodyEn = "You've made updates to your profile that aren't saved yet.",
        bodyBn = "প্রোফাইলে আপনার করা পরিবর্তনগুলো এখনো সংরক্ষণ করা হয়নি।",
        saveLabelEn = "Save changes",
        saveLabelBn = "পরিবর্তন সেভ করুন",
        keepLabelEn = "Keep editing",
        keepLabelBn = "সম্পাদনা চালিয়ে যান",
        discardLabelEn = "Discard changes",
        discardLabelBn = "পরিবর্তন বাদ দিন",
    )

    UnsavedWarningContext.BOOK_REVIEW -> UnsavedCopy(
        icon = Icons.Outlined.RateReview,
        titleEn = "You're halfway through a review",
        titleBn = "আপনার রিভিউটি এখনো পোস্ট হয়নি",
        bodyEn = "Your thoughts on this book haven't been posted yet. Leaving now will discard what you wrote.",
        bodyBn = "বইটি নিয়ে আপনার লেখা মতামত এখনো জমা দেওয়া হয়নি। এখন বের হয়ে গেলে লেখাটি হারিয়ে যাবে।",
        saveLabelEn = "Post review & leave",
        saveLabelBn = "রিভিউ পোস্ট করুন",
        keepLabelEn = "Keep writing",
        keepLabelBn = "লেখা চালিয়ে যান",
        discardLabelEn = "Discard review",
        discardLabelBn = "রিভিউ বাদ দিন",
    )

    UnsavedWarningContext.BOOK_REPORT -> UnsavedCopy(
        icon = Icons.Outlined.Flag,
        titleEn = "Discard your report note?",
        titleBn = "রিপোর্টের লেখাটি বাদ দেবেন?",
        bodyEn = "You've written details for this report. Closing now will clear what you typed.",
        bodyBn = "আপনি রিপোর্টের জন্য বিবরণ লিখেছেন। এখন বন্ধ করলে লেখাটি মুছে যাবে।",
        saveLabelEn = "Submit report",
        saveLabelBn = "রিপোর্ট জমা দিন",
        keepLabelEn = "Keep writing",
        keepLabelBn = "লেখা চালিয়ে যান",
        discardLabelEn = "Discard note",
        discardLabelBn = "বাদ দিন",
    )

    UnsavedWarningContext.BOOK_REQUEST -> UnsavedCopy(
        icon = Icons.Outlined.MenuBook,
        titleEn = "Leave your book request?",
        titleBn = "বইয়ের অনুরোধটি বাদ দেবেন?",
        bodyEn = "You haven't submitted this request yet. Closing now will clear what you filled in.",
        bodyBn = "অনুরোধটি এখনো জমা দেওয়া হয়নি। এখন বন্ধ করলে লেখা তথ্যগুলো মুছে যাবে।",
        saveLabelEn = "Submit request",
        saveLabelBn = "অনুরোধ জমা দিন",
        keepLabelEn = "Keep editing",
        keepLabelBn = "সম্পাদনা চালিয়ে যান",
        discardLabelEn = "Discard request",
        discardLabelBn = "অনুরোধ বাদ দিন",
    )

    UnsavedWarningContext.NOTE_COMPOSER -> UnsavedCopy(
        icon = Icons.Outlined.EditNote,
        titleEn = "Your study note isn't saved yet",
        titleBn = "আপনার নোটটি এখনো যোগ হয়নি",
        bodyEn = "You've written a note that hasn't been added to the page yet.",
        bodyBn = "আপনার লেখা নোটটি এখনো পাতায় সংরক্ষণ করা হয়নি।",
        saveLabelEn = "Add note to page",
        saveLabelBn = "পাতায় নোট যোগ করুন",
        keepLabelEn = "Keep writing",
        keepLabelBn = "লেখা চালিয়ে যান",
        discardLabelEn = "Discard note",
        discardLabelBn = "নোট বাদ দিন",
    )

    UnsavedWarningContext.INLINE_NOTE_EDIT -> UnsavedCopy(
        icon = Icons.Outlined.EditNote,
        titleEn = "Save your note edits?",
        titleBn = "নোটের পরিবর্তনগুলো সেভ করবেন?",
        bodyEn = "You made changes to this note card that haven't been saved yet.",
        bodyBn = "এই নোট কার্ডে আপনার করা পরিবর্তনগুলো এখনো সংরক্ষণ করা হয়নি।",
        saveLabelEn = "Save note",
        saveLabelBn = "নোট সেভ করুন",
        keepLabelEn = "Keep editing",
        keepLabelBn = "সম্পাদনা চালিয়ে যান",
        discardLabelEn = "Discard edits",
        discardLabelBn = "পরিবর্তন বাদ দিন",
    )

    UnsavedWarningContext.PDF_SIGNATURE -> UnsavedCopy(
        icon = Icons.Outlined.Draw,
        titleEn = "Leave without stamping your signature?",
        titleBn = "স্বাক্ষর না বসিয়েই বের হবেন?",
        bodyEn = "You already drew a signature on the pad. Closing now will clear it.",
        bodyBn = "আপনি ইতিমধ্যেই স্বাক্ষর এঁকেছেন। এখন বন্ধ করলে সেটি মুছে যাবে।",
        saveLabelEn = "Stamp signature",
        saveLabelBn = "স্বাক্ষর বসান",
        keepLabelEn = "Keep drawing",
        keepLabelBn = "আঁকা চালিয়ে যান",
        discardLabelEn = "Discard signature",
        discardLabelBn = "স্বাক্ষর বাদ দিন",
    )

    UnsavedWarningContext.ADMIN_REJECT_NOTE -> UnsavedCopy(
        icon = Icons.Outlined.Gavel,
        titleEn = "Discard your moderation note?",
        titleBn = "বাতিলের কারণটি মুছে ফেলবেন?",
        bodyEn = "You've written a rejection reason that hasn't been sent yet.",
        bodyBn = "আপনার লেখা কারণটি এখনো জমা দেওয়া হয়নি।",
        saveLabelEn = "Confirm reject",
        saveLabelBn = "বাতিল নিশ্চিত করুন",
        keepLabelEn = "Keep writing",
        keepLabelBn = "লেখা চালিয়ে যান",
        discardLabelEn = "Discard note",
        discardLabelBn = "বাদ দিন",
    )
}

/**
 * Warm, human-centric Material 3 liquid-glass confirmation sheet for unsaved changes.
 * Only shown when a form/editor actually has unpersisted user edits.
 */
@Composable
fun UnsavedChangesDialog(
    warningContext: UnsavedWarningContext,
    lang: AppLang,
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit,
    onSaveAndLeave: (() -> Unit)? = null,
) {
    val isBn = lang == AppLang.BN
    val copy = copyFor(warningContext)

    Dialog(
        onDismissRequest = onKeepEditing,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(26.dp),
            tone = BoooqdGlassTone.SHEET,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unsaved_changes_dialog_${warningContext.name.lowercase()}"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(54.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = copy.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Text(
                    text = if (isBn) copy.titleBn else copy.titleEn,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = if (isBn) copy.bodyBn else copy.bodyEn,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(4.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onSaveAndLeave != null) {
                        Button(
                            onClick = onSaveAndLeave,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("unsaved_save_button"),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isBn) copy.saveLabelBn else copy.saveLabelEn,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        FilledTonalButton(
                            onClick = onKeepEditing,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("unsaved_keep_editing_button"),
                        ) {
                            Text(
                                text = if (isBn) copy.keepLabelBn else copy.keepLabelEn,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    } else {
                        Button(
                            onClick = onKeepEditing,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("unsaved_keep_editing_button"),
                        ) {
                            Text(
                                text = if (isBn) copy.keepLabelBn else copy.keepLabelEn,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    TextButton(
                        onClick = onDiscard,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("unsaved_discard_button"),
                    ) {
                        Text(
                            text = if (isBn) copy.discardLabelBn else copy.discardLabelEn,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
