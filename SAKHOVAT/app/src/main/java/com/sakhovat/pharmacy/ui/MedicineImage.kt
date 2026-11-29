
package com.sakhovat.pharmacy.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext

@Composable
fun MedicineImage(
    imageName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val imageId = context.resources.getIdentifier(
        imageName,
        "drawable",
        context.packageName
    )

    if (imageId != 0) {
        Image(
            painter = painterResource(imageId),
            contentDescription = imageName,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    }
}
