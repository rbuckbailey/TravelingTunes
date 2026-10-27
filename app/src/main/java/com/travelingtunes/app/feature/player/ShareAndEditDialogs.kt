package com.travelingtunes.app.feature.player

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.travelingtunes.app.core.database.MusicDatabase
import com.travelingtunes.app.core.media.PlaybackManager
import com.travelingtunes.app.core.media.TrackSharingHelper
import com.travelingtunes.app.core.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withContext

enum class ShareTunesScope {
    TRACK,
    ALBUM
}

enum class ShareTunesFormat {
    INFO,
    FILES
}

enum class EditTagsScope {
    TRACK,
    ALBUM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareTunesDialog(
    song: Song?,
    musicDatabase: MusicDatabase? = null,
    onDismissRequest: () -> Unit,
    onShare: (scope: ShareTunesScope, format: ShareTunesFormat) -> Unit
) {
    var selectedScope by remember { mutableStateOf(ShareTunesScope.TRACK) }
    var selectedFormat by remember { mutableStateOf(ShareTunesFormat.INFO) }

    var isPreparingArchive by remember { mutableStateOf(false) }
    var progressCurrent by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    if (isPreparingArchive) {
        AlertDialog(
            onDismissRequest = { /* prevent dismissal while preparing archive */ },
            title = {
                Text("Preparing Album Archive", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Creating ZIP archive for \"${song?.album ?: "Album"}\"...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val progress = if (progressTotal > 0) progressCurrent.toFloat() / progressTotal.toFloat() else 0f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = if (progressTotal > 0) "Preparing track $progressCurrent of $progressTotal" else "Preparing tracks...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {}
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Share Tunes") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column {
                        Text(
                            text = "Selection",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = selectedScope == ShareTunesScope.TRACK,
                                onClick = { selectedScope = ShareTunesScope.TRACK },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) {
                                Text("Track")
                            }
                            SegmentedButton(
                                selected = selectedScope == ShareTunesScope.ALBUM,
                                onClick = { selectedScope = ShareTunesScope.ALBUM },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) {
                                Text("Album")
                            }
                        }
                        if (song != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (selectedScope == ShareTunesScope.TRACK) "Track: ${song.title}" else "Album: ${song.album}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Format",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = selectedFormat == ShareTunesFormat.INFO,
                                onClick = { selectedFormat = ShareTunesFormat.INFO },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) {
                                Text("Info")
                            }
                            SegmentedButton(
                                selected = selectedFormat == ShareTunesFormat.FILES,
                                onClick = { selectedFormat = ShareTunesFormat.FILES },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) {
                                Text("Files")
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (selectedFormat == ShareTunesFormat.INFO) "Share title, artist & details as text" else if (selectedScope == ShareTunesScope.TRACK) "Share audio file" else "Share album files as ZIP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedScope == ShareTunesScope.ALBUM && selectedFormat == ShareTunesFormat.FILES && musicDatabase != null && song != null) {
                            isPreparingArchive = true
                            coroutineScope.launch(Dispatchers.IO) {
                                val albumSongs = musicDatabase.getSongsByAlbumAndArtist(song.album, song.artist)
                                withContext(Dispatchers.Main) {
                                    progressTotal = albumSongs.size
                                    progressCurrent = 0
                                }
                                TrackSharingHelper.shareAlbumFilesZip(context, song.album, song.artist, albumSongs) { current, total ->
                                    coroutineScope.launch(Dispatchers.Main) {
                                        progressCurrent = current
                                        progressTotal = total
                                    }
                                }
                                withContext(Dispatchers.Main) {
                                    isPreparingArchive = false
                                    onDismissRequest()
                                }
                            }
                        } else {
                            onShare(selectedScope, selectedFormat)
                            onDismissRequest()
                        }
                    }
                ) {
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTagsChoiceDialog(
    song: Song?,
    onDismissRequest: () -> Unit,
    onSelectScope: (scope: EditTagsScope) -> Unit
) {
    var selectedScope by remember { mutableStateOf(EditTagsScope.TRACK) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Edit Tags") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose whether to edit tags for the current track or the entire album:",
                    style = MaterialTheme.typography.bodyMedium
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedScope == EditTagsScope.TRACK,
                        onClick = { selectedScope = EditTagsScope.TRACK },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Track")
                    }
                    SegmentedButton(
                        selected = selectedScope == EditTagsScope.ALBUM,
                        onClick = { selectedScope = EditTagsScope.ALBUM },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Album")
                    }
                }

                if (song != null) {
                    Text(
                        text = if (selectedScope == EditTagsScope.TRACK) "Target: ${song.title}" else "Target: ${song.album} (All Tracks)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSelectScope(selectedScope)
                    onDismissRequest()
                }
            ) {
                Text("Edit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}

enum class AlbumCrossfeedOption(val displayName: String, val amount: Float?) {
    AUTO("Smart Auto", null),
    OFF("Off (0%)", 0.0f),
    LOW("Subtle (10%)", 0.10f),
    MEDIUM("Medium (20%)", 0.20f),
    HIGH("High (30%)", 0.30f),
    STRONG("Strong (50%)", 0.50f),
    FULL_MONO("Full Mono (100%)", 1.0f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumCrossfeedDialog(
    song: Song?,
    musicDatabase: MusicDatabase?,
    playbackManager: PlaybackManager?,
    onDismissRequest: () -> Unit,
    onApplied: (message: String) -> Unit = {}
) {
    val analyzedAmount = remember(song?.id, song?.recommendedCrossfeed) {
        song?.recommendedCrossfeed ?: 0.0f
    }
    val analyzedPct = (analyzedAmount * 100f).toInt()

    val initialOption = remember(song?.id, song?.customCrossfeed, song?.recommendedCrossfeed) {
        if (song == null) AlbumCrossfeedOption.AUTO
        else if (song.customCrossfeed < 0.0f) AlbumCrossfeedOption.AUTO
        else {
            val currentAmount = song.customCrossfeed
            AlbumCrossfeedOption.entries.filter { it.amount != null }.minByOrNull { option ->
                kotlin.math.abs(option.amount!! - currentAmount)
            } ?: AlbumCrossfeedOption.AUTO
        }
    }
    var selectedOption by remember(song?.id) { mutableStateOf(initialOption) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.widthIn(max = if (isLandscape) 620.dp else 420.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CrossfeedHeadphonesIcon(
                    tint = MaterialTheme.colorScheme.primary,
                    iconSize = if (isLandscape) 22.dp else 24.dp
                )
                Text(
                    text = "Album Crossfeed Settings",
                    style = if (isLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    softWrap = true,
                    maxLines = 2
                )
            }
        },
        text = {
            val maxContentHeight = if (isLandscape) 260.dp else 420.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxContentHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 8.dp)
            ) {
                if (song != null) {
                    Text(
                        text = "Album: ${song.album}\nArtist: ${song.effectiveArtist}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        softWrap = true,
                        maxLines = 3
                    )
                    val statusText = if (analyzedPct == 0) "Auto Analyzed: 0% Off (Normal Stereo)" else "Auto Analyzed: ${analyzedPct}% Blend (Hard-Stereo Detected)"
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary,
                        softWrap = true,
                        maxLines = 2
                    )
                }
                Text(
                    text = "Select a crossfeed blend to save for all tracks in this album:",
                    style = MaterialTheme.typography.bodyMedium,
                    softWrap = true,
                    maxLines = 2
                )

                if (isLandscape) {
                    val options = AlbumCrossfeedOption.entries
                    val col1 = options.take(4)
                    val col2 = options.drop(4)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            col1.forEach { option ->
                                CrossfeedOptionRow(
                                    option = option,
                                    isSelected = selectedOption == option,
                                    isLandscape = true,
                                    analyzedPct = analyzedPct,
                                    onSelect = { selectedOption = option }
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            col2.forEach { option ->
                                CrossfeedOptionRow(
                                    option = option,
                                    isSelected = selectedOption == option,
                                    isLandscape = true,
                                    analyzedPct = analyzedPct,
                                    onSelect = { selectedOption = option }
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AlbumCrossfeedOption.entries.forEach { option ->
                            CrossfeedOptionRow(
                                option = option,
                                isSelected = selectedOption == option,
                                isLandscape = false,
                                analyzedPct = analyzedPct,
                                onSelect = { selectedOption = option }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (song != null && musicDatabase != null) {
                        coroutineScope.launch(Dispatchers.IO) {
                            val amount = selectedOption.amount
                            val dataStore = com.travelingtunes.app.core.datastore.SettingsDataStore(context)
                            if (amount == null) {
                                musicDatabase.resetAlbumCrossfeedToAuto(song.album, song.artist)
                                dataStore.removeAlbumCrossfeedOverride(song.albumKey)
                            } else {
                                musicDatabase.updateAlbumCrossfeed(song.album, song.artist, amount)
                                dataStore.saveAlbumCrossfeedOverride(song.albumKey, amount)
                            }

                            val updatedSong = song.copy(customCrossfeed = amount ?: -1.0f)
                            playbackManager?.updateCurrentSongInRealtime(updatedSong)

                            val msg = "Applied ${selectedOption.displayName} crossfeed to '${song.album}'"
                            withContext(Dispatchers.Main) {
                                playbackManager?.showActionHud(msg)
                                onApplied(msg)
                                onDismissRequest()
                            }
                        }
                    } else {
                        onDismissRequest()
                    }
                }
            ) {
                Text("Apply to Album")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CrossfeedOptionRow(
    option: AlbumCrossfeedOption,
    isSelected: Boolean,
    isLandscape: Boolean,
    analyzedPct: Int = 0,
    onSelect: () -> Unit
) {
    val displayLabel = if (option == AlbumCrossfeedOption.AUTO) {
        "Smart Auto (${analyzedPct}%)"
    } else {
        option.displayName
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .padding(vertical = if (isLandscape) 2.dp else 4.dp)
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onSelect
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = displayLabel,
            style = if (isLandscape) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            softWrap = true,
            maxLines = 2
        )
    }
}
