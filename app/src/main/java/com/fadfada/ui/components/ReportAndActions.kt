package com.fadfada.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.l10n.isArabic
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette

private data class ReportReason(val id: String, val ar: String, val en: String)

private val reportReasons = listOf(
    ReportReason("spam", "محتوى مزعج أو دعائي", "Spam or ads"),
    ReportReason("harassment", "تحرش أو إساءة", "Harassment or abuse"),
    ReportReason("hate", "خطاب كراهية", "Hate speech"),
    ReportReason("nudity", "محتوى غير لائق", "Inappropriate content"),
    ReportReason("violence", "عنف أو تهديد", "Violence or threats"),
    ReportReason("scam", "احتيال أو نصّاب", "Scam or fraud"),
    ReportReason("other", "سبب آخر", "Something else"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(
    onSelectReason: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val ar = isArabic()
    val p = LocalFadfadaPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = p.sheetSurface,
        contentColor = p.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Flag, contentDescription = null, tint = AppColors.Danger, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("report"), color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
            reportReasons.forEach { reason ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.glassFillMuted)
                        .clickable { onSelectReason(reason.id) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (ar) reason.ar else reason.en,
                        color = p.textPrimary,
                        fontSize = 13.8.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = p.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserActionsSheet(
    username: String,
    isBlocked: Boolean,
    onToggleBlock: () -> Unit,
    onReport: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalFadfadaPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = p.sheetSurface,
        contentColor = p.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isBlocked) p.successSoft else p.dangerSoft)
                    .clickable(onClick = onToggleBlock)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isBlocked) AppIcons.LockOpen else AppIcons.Block,
                    contentDescription = null,
                    tint = if (isBlocked) AppColors.Success else AppColors.Danger,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (isBlocked) tr("unblock") else "${tr("block")} @$username",
                    color = if (isBlocked) AppColors.Success else AppColors.Danger,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.glassFillMuted)
                    .clickable(onClick = onReport)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Flag,
                    contentDescription = null,
                    tint = p.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(tr("report"), color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
