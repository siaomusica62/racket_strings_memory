package io.github.siaomusica62.racketstrings.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.siaomusica62.racketstrings.data.RacketImages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 一度読み込んだ画像を覚えておく(ファイル名は毎回新しく作るので、名前をキーにしてよい) */
private val thumbCache = LruCache<String, ImageBitmap>(48)

/** ラケット画像のサムネイル。画像がなければ名前の頭文字を表示する */
@Composable
fun RacketThumb(
    name: String,
    imageFile: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue =imageFile?.let { thumbCache.get(it) }, imageFile) {
        if (imageFile == null) {
            value = null
            return@produceState
        }
        thumbCache.get(imageFile)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeFile(RacketImages.file(context, imageFile).path)?.asImageBitmap()
            }.getOrNull()
        }?.also { thumbCache.put(imageFile, it) }
    }

    val shape = RoundedCornerShape(12.dp)
    var boxModifier = modifier
        .size(size)
        .clip(shape)
        .background(MaterialTheme.colorScheme.secondaryContainer)
    if (selected) {
        boxModifier = boxModifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
    }

    Box(boxModifier, contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) {
            Image(
                bitmap = b,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                name.take(1).ifBlank { "?" },
                style = if (size >= 56.dp) {
                    MaterialTheme.typography.headlineSmall
                } else {
                    MaterialTheme.typography.titleMedium
                },
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
