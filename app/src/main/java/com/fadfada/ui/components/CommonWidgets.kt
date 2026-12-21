package com.fadfada.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.data.describeError

@Composable
fun AppBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LocalFadfadaPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgBrush)
            .drawBehind {
                // Refined 2026 ambient aurora mesh
                val r1 = size.minDimension * 0.78f
                val c1 = Offset(size.width * 0.90f, size.height * 0.05f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.auraPrimary, Color.Transparent), c1, r1),
                    radius = r1,
                    center = c1,
                )
                val r2 = size.minDimension * 0.85f
                val c2 = Offset(size.width * 0.06f, size.height * 0.94f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.auraSecondary, Color.Transparent), c2, r2),
                    radius = r2,
                    center = c2,
                )
                val r3 = size.minDimension * 0.56f
                val c3 = Offset(size.width * 0.36f, size.height * 0.34f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.auraTertiary, Color.Transparent), c3, r3),
                    radius = r3,
                    center = c3,
                )
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides p.textPrimary) {
            content()
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    tint: Color? = null,
    borderBrush: Brush? = null,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalFadfadaPalette.current
    val shape = RoundedCornerShape(radius)
    val bgColor = tint ?: if (elevated) p.glassFillElevated else p.glassFill
    val rim = borderBrush ?: p.glassBorderBrush

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_press_scale",
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(interactionSource = interactionSource, indication = androidx.compose.material3.ripple(), onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(scale)
            .let {
                if (!p.isDark) {
                    it.shadow(
                        elevation = if (elevated) 10.dp else 4.dp,
                        shape = shape,
                        ambientColor = Color(0x141A1238),
                        spotColor = Color(0x181A1238),
                    )
                } else it
            }
            .clip(shape)
            .background(bgColor, shape)
            .border(1.dp, rim, shape)
            .then(clickModifier)
            .padding(padding),
    ) {
        CompositionLocalProvider(LocalContentColor provides p.textPrimary) {
            Column(content = content)
        }
    }
}

/**
 * Reusable 2026 sub-screen header with crisp glass back button, high-contrast title,
 * and optional trailing action slot.
 */
@Composable
fun AppScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val p = LocalFadfadaPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (onBack != null) 12.dp else 18.dp,
                end = 12.dp,
                top = 10.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            CircleGlassButton(
                icon = AppIcons.Back,
                contentDescription = tr("back"),
                visualSize = 38.dp,
                onClick = onBack,
            )
            Spacer(Modifier.width(8.dp))
        } else if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = p.textPrimary,
                fontSize = if (onBack != null) 18.5.sp else 22.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = p.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (actions != null) {
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}

@Composable
fun AppAvatar(
    url: String?,
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    anonymous: Boolean = false,
    ring: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val p = LocalFadfadaPalette.current
    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    } else {
        Modifier
    }
    val inner: @Composable () -> Unit = {
        if (anonymous) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF332654), Color(0xFF1D1636))))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.Anonymous,
                    contentDescription = tr("anonymous"),
                    tint = Color(0xFFE7DEFF),
                    modifier = Modifier.size(size * 0.44f),
                )
            }
        } else if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = name ?: tr("profile"),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(p.glassFillMuted),
            )
        } else {
            val letter = name?.trim()?.take(1)?.uppercase()?.ifEmpty { "?" } ?: "?"
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(AppColors.BrandWideBrush),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.38f).sp,
                )
            }
        }
    }

    Box(modifier = modifier.then(clickMod), contentAlignment = Alignment.Center) {
        if (ring) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AppColors.StoryRingBrush)
                    .padding(2.4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(2.dp),
            ) {
                inner()
            }
        } else {
            inner()
        }
    }
}

@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 50.dp,
    expand: Boolean = true,
    testTag: String? = null,
) {
    val active = enabled && !loading
    val shape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (active && pressed) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "primary_btn_scale",
    )

    val baseMod = modifier
        .scale(scale)
        .let { if (expand) it.fillMaxWidth() else it }
        .let { if (testTag != null) it.testTag(testTag) else it }
        .heightIn(min = 48.dp)
        .height(height)
        .alpha(if (active) 1f else 0.52f)
        .shadow(
            elevation = if (active) 10.dp else 0.dp,
            shape = shape,
            spotColor = AppColors.Violet.copy(alpha = 0.45f),
            ambientColor = AppColors.Indigo.copy(alpha = 0.25f),
        )
        .clip(shape)
        .background(AppColors.BrandBrush, shape)
        .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(color = Color.White),
            enabled = active,
            onClick = onClick,
        )
        .padding(horizontal = if (expand) 20.dp else 24.dp)

    Box(modifier = baseMod, contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White,
                )
                Spacer(Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GhostButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color? = null,
    enabled: Boolean = true,
) {
    val p = LocalFadfadaPalette.current
    val contentColor = color ?: p.textPrimary
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
        )
    }
}

@Composable
fun CircleGlassButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 40.dp,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    val p = LocalFadfadaPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.9f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "circle_btn_scale",
    )

    Box(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = false, radius = 24.dp),
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(p.glassFillElevated, CircleShape)
                .border(1.dp, p.glassBorderBrush, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: p.textPrimary,
                modifier = Modifier.size(visualSize * 0.48f),
            )
        }
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    minLines: Int = 1,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    val p = LocalFadfadaPalette.current

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.textSecondary,
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (testTag != null) it.testTag(testTag) else it },
            placeholder = hint?.let {
                { Text(it, fontSize = 13.5.sp, color = p.textTertiary) }
            },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            isError = error != null,
            enabled = enabled,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.textPrimary,
                unfocusedTextColor = p.textPrimary,
                disabledTextColor = p.textTertiary,
                focusedContainerColor = p.inputBgFocused,
                unfocusedContainerColor = p.inputBg,
                disabledContainerColor = p.glassFillMuted,
                focusedBorderColor = AppColors.Violet,
                unfocusedBorderColor = p.hairline,
                errorBorderColor = AppColors.Danger,
                focusedLeadingIconColor = AppColors.Violet,
                unfocusedLeadingIconColor = p.textTertiary,
                focusedTrailingIconColor = p.textSecondary,
                unfocusedTrailingIconColor = p.textTertiary,
                focusedPlaceholderColor = p.textTertiary,
                unfocusedPlaceholderColor = p.textTertiary,
                cursorColor = AppColors.Violet,
            ),
        )
        if (error != null) {
            Spacer(Modifier.height(4.dp))
            Text(text = error, color = AppColors.Danger, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier, label: String? = null) {
    val p = LocalFadfadaPalette.current
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(p.accentSoft)
                    .border(1.dp, p.glassBorderBrush, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = p.accent,
                    strokeWidth = 2.6.dp,
                    modifier = Modifier.size(26.dp),
                )
            }
            if (label != null) {
                Spacer(Modifier.height(12.dp))
                Text(label, fontSize = 13.sp, color = p.textSecondary, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = AppIcons.Inbox,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val p = LocalFadfadaPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(AppColors.Violet.copy(alpha = 0.22f), AppColors.Blue.copy(alpha = 0.14f)),
                        ),
                    )
                    .border(1.dp, p.accentBorder.copy(alpha = 0.45f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = p.accentOnTint, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                color = p.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = p.textSecondary,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    label = actionLabel,
                    onClick = onAction,
                    expand = false,
                    height = 48.dp,
                )
            }
        }
    }
}

@Composable
fun ErrorStateView(
    error: Throwable,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val p = LocalFadfadaPalette.current
    val lang = LocalLangCode.current
    val msg = describeError(error) { AppStrings.get(lang, it) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            radius = 24.dp,
            padding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(p.dangerSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.CloudOff,
                        contentDescription = null,
                        tint = AppColors.Danger,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = msg,
                    fontSize = 13.5.sp,
                    color = p.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                )
                if (onRetry != null) {
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(
                        label = tr("retry"),
                        onClick = onRetry,
                        expand = false,
                        height = 48.dp,
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryChips(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalFadfadaPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            val shape = RoundedCornerShape(15.dp)
            val textColor by animateColorAsState(
                targetValue = if (active) Color.White else p.textSecondary,
                animationSpec = tween(180),
                label = "chip_text_color",
            )
            val scale by animateFloatAsState(
                targetValue = if (active) 1f else 0.97f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "chip_scale",
            )

            Box(
                modifier = Modifier
                    .scale(scale)
                    .minimumInteractiveComponentSize()
                    .clip(shape)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .let {
                            if (active) {
                                it
                                    .background(AppColors.BrandBrush, shape)
                                    .border(1.dp, Color.White.copy(alpha = 0.24f), shape)
                            } else {
                                it
                                    .background(p.chipInactiveBg, shape)
                                    .border(1.dp, p.hairline, shape)
                            }
                        }
                        .padding(horizontal = 15.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 12.2.sp,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val p = LocalFadfadaPalette.current
    Row(
        modifier = modifier.padding(start = 4.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(AppColors.BrandBrush),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 12.8.sp,
            fontWeight = FontWeight.ExtraBold,
            color = p.textSecondary,
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String? = null,
    confirmLabel: String? = null,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalFadfadaPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.dialogSurface,
        titleContentColor = p.textPrimary,
        textContentColor = p.textSecondary,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) },
        text = message?.let { { Text(it, color = p.textSecondary, fontSize = 13.5.sp, lineHeight = 20.sp) } },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel ?: tr("confirm"),
                    color = if (destructive) AppColors.Danger else p.accentOnTint,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("cancel"), color = p.textSecondary, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}
