package dev.tvhome.launcher.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object StreamingLauncher {
    fun watch(context: Context, service: StreamService, title: DiscoverTitle, apps: AppRepository) {
        val encoded = URLEncoder.encode(title.title, StandardCharsets.UTF_8.name())
        val deepLink = when (service) {
            StreamService.Netflix -> "https://www.netflix.com/search?q=$encoded"
            StreamService.Prime -> "https://app.primevideo.com/search?phrase=$encoded"
            StreamService.AppleTv -> "https://tv.apple.com/search?term=$encoded"
            StreamService.Plex -> title.plexRatingKey?.let { "plex://server/details?key=/library/metadata/$it" }
        }
        if (deepLink != null) {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
                setPackage(service.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching { context.startActivity(view) }.isSuccess
            if (launched) return
        }
        val fallback = apps.launchIntent(service.packageName)
        if (fallback == null) {
            Toast.makeText(context, "${service.label} is not installed", Toast.LENGTH_SHORT).show()
            return
        }
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
            .onFailure {
                Toast.makeText(context, "Unable to open ${service.label}", Toast.LENGTH_SHORT).show()
            }
    }
}
