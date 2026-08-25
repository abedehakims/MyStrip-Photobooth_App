package com.abdul.mystrip.extension

import android.content.Context
import android.net.Uri
import com.abdul.mystrip.backend.StripProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

// This function will return StripProject object if succeeded, or null if failed
suspend fun importProjectFromPbstrip(context: Context, zipUri: Uri): StripProject? {
    return withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(zipUri) ?: return@withContext null
            val zipIn = ZipInputStream(BufferedInputStream(inputStream))

            var jsonString = ""
            val extractedFiles = mutableMapOf<String, File>()

            // MAKE SPECIAL FOLDER FOR SAVE THE IMPORT PHOTO
            // We save to the internal application
            val projectDir = File(context.filesDir, "imported_mystrip_${System.currentTimeMillis()}")
            if (!projectDir.exists()) projectDir.mkdirs()

            // DEMOLISH THE ZIP FILE
            var entry = zipIn.nextEntry
            while (entry != null) {
                if (entry.name == "project.json") {
                    // Read Text Data
                    jsonString = zipIn.bufferedReader().readText()
                } else if (entry.name.endsWith(".jpg") || entry.name.endsWith(".png")) {
                    // Extract and Save the physic photo file in the internal folder
                    val imageFile = File(projectDir, entry.name)
                    FileOutputStream(imageFile).use { out ->
                        zipIn.copyTo(out)
                    }
                    extractedFiles[entry.name] = imageFile
                }
                zipIn.closeEntry()
                entry = zipIn.nextEntry
            }
            zipIn.close()

            // If there is no JSON, means the file is broke
            if (jsonString.isEmpty()) return@withContext null

            // RECRAFT THE JSON DATA TO STRIP PROJECT OBJECT
            val json = JSONObject(jsonString)
            val title = json.optString("title", "Imported Project")
            val description = json.optString("description", "Imported from pbstrip")
            val projectType = json.optString("projectType", "STRIP")

            // We use the timestamp as the latest of ID Project
            val timestamp = System.currentTimeMillis()

            val imagesArray = json.optJSONArray("images")
            val photoUris = mutableListOf<Uri>()

            if (imagesArray != null) {
                for (i in 0 until imagesArray.length()) {
                    val imgName = imagesArray.getString(i)
                    val imgFile = extractedFiles[imgName]
                    if (imgFile != null) {
                        // Change file path to Uri
                        photoUris.add(Uri.fromFile(imgFile))
                    }
                }
            }

            // Return object which has been neatly assembled
            return@withContext StripProject(
                title = title,
                description = description,
                projectType = projectType,
                timestamp = timestamp,
                photoUris = photoUris
            )

        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }
}
