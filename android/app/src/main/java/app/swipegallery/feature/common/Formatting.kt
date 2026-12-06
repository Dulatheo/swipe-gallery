package app.swipegallery.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.swipegallery.R
import app.swipegallery.domain.format.Formatters

/** "3,2 МБ" with localized units. */
@Composable
fun sizeText(bytes: Long): String = Formatters.size(bytes, stringResource(R.string.units_mb), stringResource(R.string.units_gb))

/** "3 фото" / "1 video", with the platform's plural rules. */
@Composable
fun photosText(count: Int): String = pluralStringResource(R.plurals.count_photos, count, count)

@Composable
fun videosText(count: Int): String = pluralStringResource(R.plurals.count_videos, count, count)
