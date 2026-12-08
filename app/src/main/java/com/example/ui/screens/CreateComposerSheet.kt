package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Circle
import com.example.data.model.World
import com.example.ui.viewmodel.copyPickerMediaToAppStorage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostBottomSheet(
    worlds: List<World>,
    circles: List<Circle>,
    onDismiss: () -> Unit,
    onCreatePost: (
        postType: String,
        text: String,
        mediaUrl: String?,
        world: World?,
        circle: Circle?,
        pollQuestion: String?,
        pollOptions: List<String>,
    ) -> Unit,
) {
    val context = LocalContext.current
    val postTypes = listOf("text" to "Thought", "photo" to "Photo", "video" to "Video", "poll" to "Poll", "discussion" to "Discussion")
    var selectedType by remember { mutableStateOf("text") }
    var text by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf<String?>(null) }
    var selectedWorld by remember { mutableStateOf<World?>(null) }
    var selectedCircle by remember { mutableStateOf<Circle?>(null) }
    var pollQuestion by remember { mutableStateOf("") }
    val pollOptions = remember { mutableStateListOf("", "") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            mediaUrl = copyPickerMediaToAppStorage(context, uri, "jpg")
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            mediaUrl = copyPickerMediaToAppStorage(context, uri, "mp4")
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Create on Orbit", style = MaterialTheme.typography.titleLarge)

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(postTypes) { (key, label) ->
                    FilterChip(
                        selected = selectedType == key,
                        onClick = { selectedType = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("create_type_$key")
                    )
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 1000) text = it },
                label = { Text(if (selectedType == "discussion") "Discussion prompt or argument" else "What's in your orbit?") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_post_text_input"),
                minLines = 3,
                maxLines = 6
            )

            if (selectedType == "photo" || selectedType == "video") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectedType == "photo") {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Choose Photo")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            }
                        ) {
                            Icon(Icons.Outlined.VideoLibrary, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Choose Short Video")
                        }
                    }
                }
                if (!mediaUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = mediaUrl,
                        contentDescription = "Selected media preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            if (selectedType == "poll") {
                OutlinedTextField(
                    value = pollQuestion,
                    onValueChange = { if (it.length <= 200) pollQuestion = it },
                    label = { Text("Poll Question") },
                    modifier = Modifier.fillMaxWidth().testTag("poll_question_input")
                )
                pollOptions.forEachIndexed { idx, opt ->
                    OutlinedTextField(
                        value = opt,
                        onValueChange = { pollOptions[idx] = it.take(80) },
                        label = { Text("Choice ${idx + 1}") },
                        modifier = Modifier.fillMaxWidth().testTag("poll_choice_input_$idx"),
                        singleLine = true
                    )
                }
                if (pollOptions.size < 4) {
                    OutlinedButton(onClick = { pollOptions.add("") }) {
                        Text("+ Add Choice")
                    }
                }
            }

            if (worlds.isNotEmpty()) {
                Text("Link to World (optional)", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = selectedWorld == null, onClick = { selectedWorld = null }, label = { Text("None") })
                    }
                    items(worlds.take(8), key = { it.id }) { world ->
                        FilterChip(
                            selected = selectedWorld?.id == world.id,
                            onClick = { selectedWorld = world },
                            label = { Text(world.name) }
                        )
                    }
                }
            }

            if (circles.isNotEmpty()) {
                Text("Link to Circle (optional)", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = selectedCircle == null, onClick = { selectedCircle = null }, label = { Text("None") })
                    }
                    items(circles.take(8), key = { it.id }) { circle ->
                        FilterChip(
                            selected = selectedCircle?.id == circle.id,
                            onClick = { selectedCircle = circle },
                            label = { Text(circle.name) }
                        )
                    }
                }
            }

            val canSubmit = when (selectedType) {
                "poll" -> pollQuestion.isNotBlank() && pollOptions.count { it.isNotBlank() } >= 2
                else -> text.isNotBlank() || !mediaUrl.isNullOrBlank()
            }

            Button(
                onClick = {
                    onCreatePost(
                        selectedType,
                        text,
                        mediaUrl,
                        selectedWorld,
                        selectedCircle,
                        pollQuestion.takeIf { selectedType == "poll" },
                        pollOptions.filter { it.isNotBlank() }
                    )
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("publish_post_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Publish")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
