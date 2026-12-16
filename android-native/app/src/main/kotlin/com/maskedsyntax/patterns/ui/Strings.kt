package com.maskedsyntax.patterns.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.maskedsyntax.patterns.data.l10n.StringTable

/** Flutter's translated text (the ARB files) for the effective locale. */
val LocalStrings = staticCompositionLocalOf<StringTable> { error("No strings provided") }

/** `context.l10n.<key>` in Flutter. */
@Composable
@ReadOnlyComposable
fun l10n(key: String, vararg args: Pair<String, Any>): String = LocalStrings.current.string(key, *args)
