package com.abdul.mystrip.extension

import android.content.Context
import android.net.Uri
import android.widget.Toast
import com.abdul.mystrip.backend.StripProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// Suspend function to run asynchronously in the background
suspend fun exportProjectToPbstrip(context: Context, project: StripProject, destinationUri: Uri) {
    withContext(Dispatchers.IO) {
        try {
            // Open the write path to the destination file
            val outputStream = context.contentResolver.openOutputStream(destinationUri)
            val zipOut = ZipOutputStream(BufferedOutputStream(outputStream))

            // Prepare JSON Data
            val jsonManifest = JSONObject()
            jsonManifest.put("title", project.title)
            jsonManifest.put("description", project.description)
            jsonManifest.put("projectType", project.projectType)
            jsonManifest.put("timestamp", project.timestamp)

            val imagesArray = JSONArray()

            // Wrap all photos into the zip
            project.photoUris.forEachIndexed { index, photoUri ->
                val imageName = "img_$index.jpg"
                imagesArray.put(imageName) // Record file name in JSON

                // Read real photo file and write it to the zip
                context.contentResolver.openInputStream(photoUri)?.use { inputStream ->
                    val zipEntry = ZipEntry(imageName)
                    zipOut.putNextEntry(zipEntry)
                    inputStream.copyTo(zipOut)
                    zipOut.closeEntry()
                }
            }

            jsonManifest.put("images", imagesArray)

            // Write manifest data to the zip
            val jsonEntry = ZipEntry("project.json")
            zipOut.putNextEntry(jsonEntry)
            zipOut.write(jsonManifest.toString().toByteArray())
            zipOut.closeEntry()

            // Close all process
            zipOut.close()

            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Export Successful!", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Export Failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}