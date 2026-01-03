package com.scholiq.activity.common.message.conference

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.gson.annotations.SerializedName
import com.scholiq.R
import io.livekit.android.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class TokenResponse(
    @SerializedName("token") val token: String,
    @SerializedName("serverUrl") val serverUrl: String,
    @SerializedName("roomId") val roomId: String,
    @SerializedName("identity") val identity: String
)

// Chat message data class
data class ChatMessage(
    val senderName: String,
    val message: String,
    val senderId: String,
    val timestamp: Date,
    val fileInfo: ChatFileInfo? = null
)

data class ChatFileInfo(
    val fileId: String,
    val fileName: String,
    val fileSize: Long,
    val fileType: String, // MIME type or extension
    val fileUrl: String,
    val thumbnailUrl: String? = null
)

// Chat adapter class
class ChatMessageAdapter(
    private val messages: List<ChatMessage>,
    private val currentUserId: String,
    private val fileDownloadListener: FileDownloadListener? = null
) : RecyclerView.Adapter<ChatMessageAdapter.ViewHolder>() {

    interface FileDownloadListener {
        fun onDownloadFile(fileInfo: ChatFileInfo, position: Int)
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val messageContainer: CardView = view.findViewById(R.id.message_container)
        val senderNameTextView: TextView = view.findViewById(R.id.text_sender_name)
        val messageContentTextView: TextView = view.findViewById(R.id.text_message_content)
        val timestampTextView: TextView = view.findViewById(R.id.text_timestamp)

        // File attachment views
        val fileAttachmentContainer: ConstraintLayout =
            view.findViewById(R.id.file_attachment_container)
        val fileThumbnail: ImageView = view.findViewById(R.id.file_thumbnail)
        val fileName: TextView = view.findViewById(R.id.file_name)
        val fileSize: TextView = view.findViewById(R.id.file_size)
        val downloadButton: ImageButton = view.findViewById(R.id.btn_download)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_message, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context = holder.itemView.context
        val message = messages[position]

        // Set message content
        holder.senderNameTextView.text = message.senderName
        holder.messageContentTextView.text = message.message

        // Format timestamp
        val calendar = Calendar.getInstance()
        calendar.time = message.timestamp
        val timeFormat = SimpleDateFormat("HH:mm")
        holder.timestampTextView.text = timeFormat.format(calendar.time)

        // Handle alignment and styling based on message sender
        val isCurrentUser = message.senderId == currentUserId
        val isSystemMessage = message.senderId == "system"

        val layoutParams = holder.messageContainer.layoutParams as ConstraintLayout.LayoutParams

        if (isSystemMessage) {
            // Center system messages
            layoutParams.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
            layoutParams.startToStart = ConstraintLayout.LayoutParams.PARENT_ID
            layoutParams.horizontalBias = 0.5f

            // Get color or use a fallback
            val systemMessageBgColor =
                getColorWithFallback(context, "system_message_bg", android.R.color.darker_gray)
            holder.messageContainer.setCardBackgroundColor(systemMessageBgColor)
            holder.senderNameTextView.visibility = View.GONE
        } else if (isCurrentUser) {
            // Align current user messages to the right
            layoutParams.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
            layoutParams.startToStart = ConstraintLayout.LayoutParams.UNSET
            layoutParams.horizontalBias = 1.0f
            layoutParams.marginEnd = 0

            // Get color or use a fallback
            val currentUserBgColor = getColorWithFallback(
                context,
                "current_user_message_bg",
                android.R.color.holo_blue_light
            )
            holder.messageContainer.setCardBackgroundColor(currentUserBgColor)
        } else {
            // Align other users' messages to the left
            layoutParams.startToStart = ConstraintLayout.LayoutParams.PARENT_ID
            layoutParams.endToEnd = ConstraintLayout.LayoutParams.UNSET
            layoutParams.horizontalBias = 0.0f
            layoutParams.marginStart = 0

            // Get color or use a fallback
            val chatMessageBgColor =
                getColorWithFallback(context, "chat_message_bg", android.R.color.white)
            holder.messageContainer.setCardBackgroundColor(chatMessageBgColor)
        }

        holder.messageContainer.layoutParams = layoutParams

        // Handle file attachment if present
        message.fileInfo?.let { fileInfo ->
            holder.fileAttachmentContainer.visibility = View.VISIBLE

            // Set file name and size
            holder.fileName.text = fileInfo.fileName
            holder.fileSize.text = formatFileSize(fileInfo.fileSize)

            // Load thumbnail if available, otherwise use a placeholder based on file type
            if (fileInfo.thumbnailUrl != null) {
                Glide.with(context)
                    .load(fileInfo.thumbnailUrl)
                    .placeholder(getFileTypeDrawable(context, fileInfo.fileType))
                    .error(getFileTypeDrawable(context, fileInfo.fileType))
                    .into(holder.fileThumbnail)
            } else {
                holder.fileThumbnail.setImageResource(
                    getFileTypeDrawable(
                        context,
                        fileInfo.fileType
                    )
                )
            }

            // Set download button click listener
            holder.downloadButton.setOnClickListener {
                downloadFile(fileInfo,context);
                fileDownloadListener?.onDownloadFile(fileInfo, position)
            }
        } ?: run {
            holder.fileAttachmentContainer.visibility = View.GONE
        }
    }


    private fun downloadFile(fileInfo: ChatFileInfo?, context: Context) {
        if (fileInfo == null) {
            return
        }
        // Download file in background
        Thread {
            try {
                // Get Downloads directory
                val downloadsDir =
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)

                // Create unique filename
                val timeStamp =
                    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val fileName = "${fileInfo.fileName}_${timeStamp}"
                val file = File(downloadsDir, fileName)

                // Check if the URL is a local file path or a remote URL
                val fileUrl = fileInfo.fileUrl
                if (fileUrl.startsWith("http://") || fileUrl.startsWith("https://")) {
                    // Remote URL
                    val url = URL(fileUrl)
                    val connection = url.openConnection()
                    val inputStream = connection.getInputStream()
                    val outputStream = FileOutputStream(file)

                    inputStream.copyTo(outputStream)

                    inputStream.close()
                    outputStream.close()
                } else {
                    // Local file path - copy the file
                    val sourceFile = File(fileUrl)
                    if (sourceFile.exists()) {
                        sourceFile.inputStream().use { input ->
                            FileOutputStream(file).use { output ->
                                input.copyTo(output)
                            }
                        }
                    } else {
                        throw IOException("Source file not found: $fileUrl")
                    }
                }

                // Show success message on main thread
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "Downloaded: ${fileInfo.fileName}", Toast.LENGTH_SHORT)
                        .show()
                }
            } catch (e: Exception) {
                // Show error message on main thread
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }.start()
    }

    // Helper function to format file size
    private fun formatFileSize(size: Long): String {
        if (size < 1024) return "$size B"
        val kb = size / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format("%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format("%.1f GB", gb)
    }

    // Helper function to get appropriate icon based on file type
    private fun getFileTypeDrawable(context: Context, fileType: String): Int {
        return when {
            fileType.contains("image") -> R.drawable.ic_image_file
            fileType.contains("pdf") -> R.drawable.ic_pdf_file
            fileType.contains("doc") || fileType.contains("word") -> R.drawable.ic_doc_file
            fileType.contains("xls") || fileType.contains("sheet") -> R.drawable.ic_sheet_file
            fileType.contains("ppt") || fileType.contains("presentation") -> R.drawable.ic_ppt_file
            fileType.contains("zip") || fileType.contains("rar") || fileType.contains("tar") -> R.drawable.ic_archive_file
            fileType.contains("audio") || fileType.contains("mp3") -> R.drawable.ic_audio_file
            fileType.contains("video") || fileType.contains("mp4") -> R.drawable.ic_video_file
            else -> R.drawable.ic_file
        }
    }

    // Helper function to get color with fallback
    private fun getColorWithFallback(
        context: Context,
        colorName: String,
        fallbackColorRes: Int
    ): Int {
        val colorResId = context.resources.getIdentifier(colorName, "color", context.packageName)
        return if (colorResId != 0) {
            ContextCompat.getColor(context, colorResId)
        } else {
            ContextCompat.getColor(context, fallbackColorRes)
        }
    }

    override fun getItemCount() = messages.size
}

// Extension function to send chat message
fun Room.sendChatMessage(message: ChatMessage, scope: CoroutineScope) {
    scope.launch {
        val jsonObject = JSONObject().apply {
            put("type", "chat")
            put("sender", message.senderName)
            put("message", message.message)
            put("timestamp", message.timestamp.time)

            // Add file info if present
            message.fileInfo?.let { fileInfo ->
                val fileInfoJson = JSONObject().apply {
                    put("fileId", fileInfo.fileId)
                    put("fileName", fileInfo.fileName)
                    put("fileSize", fileInfo.fileSize)
                    put("fileType", fileInfo.fileType)
                    put("fileUrl", fileInfo.fileUrl)
                    fileInfo.thumbnailUrl?.let { put("thumbnailUrl", it) }
                }
                put("fileInfo", fileInfoJson)
            }
        }

        val data = jsonObject.toString().toByteArray()
        this@sendChatMessage.localParticipant.publishData(data)
    }
}

// File downloader class to handle downloading files
// File downloader class to handle downloading files
class FileDownloader(private val context: Context) {

    private val client = OkHttpClient()

    interface DownloadCallback {
        fun onDownloadStarted(fileInfo: ChatFileInfo)
        fun onDownloadProgress(fileInfo: ChatFileInfo, progress: Int)
        fun onDownloadCompleted(fileInfo: ChatFileInfo, file: File)
        fun onDownloadFailed(fileInfo: ChatFileInfo, error: Exception)
    }

    fun downloadFile(fileInfo: ChatFileInfo, callback: DownloadCallback) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withContext(Dispatchers.Main) {
                    callback.onDownloadStarted(fileInfo)
                }

                // Create download directory if it doesn't exist
                val downloadDir = File(context.getExternalFilesDir(null), "Downloads")
                if (!downloadDir.exists()) {
                    downloadDir.mkdirs()
                }

                val destinationFile = File(downloadDir, fileInfo.fileName)

                // Perform actual file download
                val request = Request.Builder()
                    .url(fileInfo.fileUrl)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Unexpected response code: ${response.code}")
                    }

                    val responseBody = response.body ?: throw IOException("Response body is null")
                    val contentLength = responseBody.contentLength()

                    val buffer = ByteArray(8192)
                    var downloaded = 0L
                    var lastProgressUpdate = 0

                    responseBody.byteStream().use { inputStream ->
                        FileOutputStream(destinationFile).use { outputStream ->
                            var read: Int
                            while (inputStream.read(buffer).also { read = it } != -1) {
                                outputStream.write(buffer, 0, read)
                                downloaded += read

                                // Update progress
                                if (contentLength > 0) {
                                    val progress = (downloaded * 100 / contentLength).toInt()
                                    if (progress > lastProgressUpdate + 5) {  // Update every 5%
                                        lastProgressUpdate = progress
                                        withContext(Dispatchers.Main) {
                                            callback.onDownloadProgress(fileInfo, progress)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Report download completed
                    withContext(Dispatchers.Main) {
                        callback.onDownloadCompleted(fileInfo, destinationFile)
                        Toast.makeText(
                            context,
                            "File downloaded: ${fileInfo.fileName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    // Open file with the appropriate app
                    openFile(destinationFile, fileInfo.fileType)
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    callback.onDownloadFailed(fileInfo, e)
                    Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }
    }

    private fun openFile(file: File, mimeType: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            intent.setDataAndType(uri, mimeType)
            intent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "No app found to open this file type", Toast.LENGTH_SHORT)
                .show()
        }
    }
}