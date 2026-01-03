package com.scholiq.activity.common.message.conference

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.scholiq.R
import com.scholiq.api.ApiService
import com.scholiq.api.RetrofitClient
import com.scholiq.utils.SharedService
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.renderer.SurfaceViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.track.AudioTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import livekit.org.webrtc.RendererCommon
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max

// Data class to track file transfer sessions
private data class FileTransferSession(
    val fileId: String,
    val fileName: String,
    val fileType: String,
    val fileSize: Long,
    val totalChunks: Int,
    val chunks: MutableMap<Int, ByteArray>
)

// Store active file transfers

class VideoConference : AppCompatActivity() {
    private lateinit var room: Room
    private lateinit var selfViewContainer: CardView
    private lateinit var localRenderer: SurfaceViewRenderer
    private var isSelfViewVisible = false
    private val fileTransfers = mutableMapOf<String, FileTransferSession>()

    // Add a property to track current primary video track
    private var currentVideoTrack: VideoTrack? = null
    private var currentScreenShareTrack: VideoTrack? = null

    // Add separate renderers for camera and screen share
    private lateinit var videoRenderer: SurfaceViewRenderer
    private lateinit var screenShareRenderer: SurfaceViewRenderer

    // UI Controls
    private lateinit var btnMic: ImageButton
    private lateinit var btnCamera: ImageButton
    private lateinit var btnScreenShare: ImageButton
    private lateinit var btnChat: ImageButton
    private lateinit var chatRecyclerView: RecyclerView
    private lateinit var chatMessageInput: EditText
    private lateinit var chatSendButton: ImageButton
    private var isBottomSheetInitialized = false
    private val MAX_FILE_SIZE = 10 * 1024 * 1024 // 10 MB
    private val CHUNK_SIZE = 10 * 1024 // 10 KB per chunk (safe for LiveKit limits)

    // Chat
    private val chatMessages = mutableListOf<ChatMessage>()
    private lateinit var chatAdapter: ChatMessageAdapter

    // Room details received from intent
    private var roomId: String = ""
    private var roomName: String = ""
    private var userRole: String = ""
    private var userIdentity: String = ""

    // Track states
    private var isMicEnabled = false
    private var isCameraEnabled = false
    private var isScreenShareEnabled = false
    private var isChatVisible = false
    private lateinit var bottomSheetDialog: BottomSheetDialog
    private var chatBottomSheetView: View? = null
    private var hasUnreadMessages = false
    private lateinit var chatAttachmentButton: ImageButton
    private lateinit var filePreviewContainer: LinearLayout
    private lateinit var fileNameText: TextView
    private lateinit var removeFileButton: ImageButton

    // Uri of the selected file
    private var selectedFileUri: Uri? = null
    private var selectedFileName: String? = null
    private var selectedFileSize: Long = 0
    private var selectedFileType: String? = null
    private val PICK_FILE_REQUEST_CODE = 1001
    private lateinit var btnToggleControls: FloatingActionButton
    private var areControlsVisible = true
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video_confernce)

        // Get room details from intent
        roomId = intent.getStringExtra("ROOM_ID") ?: ""
        roomName = intent.getStringExtra("ROOM_NAME") ?: ""
        userRole = intent.getStringExtra("USER_ROLE") ?: "student"

        // Set title with room name
        title = roomName

        // Initialize UI components
        initializeUI()

        // Set up room
        room = LiveKit.create(applicationContext)

        // Initialize video renderer
        videoRenderer = findViewById(R.id.renderer)
        // Initialize screen share renderer
        screenShareRenderer = findViewById(R.id.screen_share_renderer)

        // Initialize both renderers
        room.initVideoRenderer(videoRenderer)
        room.initVideoRenderer(screenShareRenderer)
        // Initialize local renderer for self view
        room.initVideoRenderer(localRenderer)

        // Hide screen share renderer initially
        screenShareRenderer.visibility = View.GONE

        // Setup draggable self view
        setupDraggableSelfView()

        // Add gesture detection for self view
        addSelfViewGestures()

        // Request permissions and connect to room
        requestNeededPermissions { connectToRoom() }
    }

    private fun initializeUI() {
        // Find views
        videoRenderer = findViewById(R.id.renderer)
        screenShareRenderer = findViewById(R.id.screen_share_renderer)
        btnMic = findViewById(R.id.btn_mic)
        btnCamera = findViewById(R.id.btn_camera)
        btnScreenShare = findViewById(R.id.btn_screen_share)
        btnChat = findViewById(R.id.btn_chat)
        val btnStop = findViewById<ImageButton>(R.id.btn_stop)
        chatMessages.clear()
        // Add self-view initialization
        selfViewContainer = findViewById(R.id.self_view_container)
        localRenderer = findViewById(R.id.local_renderer)
        btnToggleControls = findViewById(R.id.btn_toggle_controls)

        // Initialize bottom sheet chat instead of in-view chat
        initializeBottomSheetChat()

        // Initially hide screen share renderer
        screenShareRenderer.visibility = View.GONE

        // Set up button click listeners
        setupButtonListeners()
        btnStop.setOnClickListener {
            stopVideoConference()
        }

        btnToggleControls.setOnClickListener {
            toggleControlsVisibility()
        }
//video renderration
        videoRenderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_BALANCED)
        screenShareRenderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_BALANCED)
        localRenderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_BALANCED)


        // Force layout update
        videoRenderer.requestLayout()
        screenShareRenderer.requestLayout()
        localRenderer.requestLayout()
    }

    private fun stopVideoConference() {
        // Disconnect from the room
        room.disconnect()

        // Release resources
        videoRenderer.release()
        screenShareRenderer.release()
        localRenderer.release()
        // Finish the activity
        finish()
    }

    // Add this new function to initialize bottom sheet chat
    private fun initializeBottomSheetChat() {
        try {
            Log.d("VideoConference", "Initializing bottom sheet chat")
            // Inflate the chat bottom sheet layout
            chatBottomSheetView = layoutInflater.inflate(R.layout.layout_chat_bottom_sheet, null)
            // Create the bottom sheet dialog
            bottomSheetDialog = BottomSheetDialog(this)
            bottomSheetDialog.setContentView(chatBottomSheetView!!)
            // Get chat components from the bottom sheet
            chatRecyclerView = chatBottomSheetView!!.findViewById(R.id.chat_recycler_view)
            chatMessageInput = chatBottomSheetView!!.findViewById(R.id.chat_message_input)
            chatSendButton = chatBottomSheetView!!.findViewById(R.id.chat_send_button)
            chatAttachmentButton = chatBottomSheetView!!.findViewById(R.id.chat_attachment_button)
            filePreviewContainer = chatBottomSheetView!!.findViewById(R.id.file_preview_container)
            fileNameText = chatBottomSheetView!!.findViewById(R.id.file_name_text)
            removeFileButton = chatBottomSheetView!!.findViewById(R.id.remove_file_button)
            // Setup chat recycler view
            chatRecyclerView.layoutManager = LinearLayoutManager(this)
            // FIXED: Initialize adapter with empty list if not already set up
            // Make sure the adapter is initialized with the current user ID
            if (!::chatAdapter.isInitialized) {
                chatAdapter = ChatMessageAdapter(chatMessages, userIdentity)
            }
            chatRecyclerView.adapter = chatAdapter
            // Get the behavior of the bottom sheet
            val bottomSheet = chatBottomSheetView!!.parent as View
            val behavior = BottomSheetBehavior.from(bottomSheet)
            // Add callbacks for bottom sheet state changes
            behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
                override fun onStateChanged(bottomSheet: View, newState: Int) {
                    if (newState == BottomSheetBehavior.STATE_HIDDEN ||
                        newState == BottomSheetBehavior.STATE_COLLAPSED
                    ) {
                        isChatVisible = false
                        updateChatButtonState()
                    } else if (newState == BottomSheetBehavior.STATE_EXPANDED) {
                        isChatVisible = true
                        // Clear unread message indicator
                        hasUnreadMessages = false
                        updateChatButtonState()

                        // Scroll to latest message
                        if (chatMessages.isNotEmpty()) {
                            chatRecyclerView.scrollToPosition(chatMessages.size - 1)
                        }
                    }
                }

                override fun onSlide(bottomSheet: View, slideOffset: Float) {
                    // Not needed for this implementation
                }
            })
            // Set up the chat send button
            chatSendButton.setOnClickListener {
                sendChatMessage()
            }
            // Mark as initialized
            isBottomSheetInitialized = true
            Log.d("VideoConference", "Bottom sheet chat initialized successfully")
        } catch (e: Exception) {
            Log.e("VideoConference", "Error initializing bottom sheet chat: ${e.message}", e)
            // Show toast to inform user
            Toast.makeText(
                this,
                "Error initializing chat: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_FILE_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                try {
                    // Store the selected file URI
                    selectedFileUri = uri

                    // Get file details from URI
                    contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            // Get file name
                            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIndex != -1) {
                                selectedFileName = cursor.getString(nameIndex)
                            } else {
                                // Fallback if column not found
                                selectedFileName = uri.lastPathSegment
                            }

                            // Get file size
                            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (sizeIndex != -1) {
                                selectedFileSize = cursor.getLong(sizeIndex)
                            } else {
                                // Try to get size from input stream if possible
                                contentResolver.openFileDescriptor(uri, "r")?.use {
                                    selectedFileSize = it.statSize
                                }
                            }
                        }
                    }

                    // Get file MIME type
                    selectedFileType = contentResolver.getType(uri) ?: "application/octet-stream"

                    // Update UI to show selected file
                    //                updateSelectedFileUI()

                    Log.d(
                        "VideoConference", "Selected file: $selectedFileName, " +
                                "size: $selectedFileSize, type: $selectedFileType"
                    )

                } catch (e: Exception) {
                    Log.e("VideoConference", "Error processing selected file: ${e.message}", e)
                    Toast.makeText(
                        this,
                        "Error processing file: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Clear selection on error
                    clearSelectedFile()
                }
            } ?: run {
                Log.e("VideoConference", "No file URI received from picker")
                Toast.makeText(this, "No file selected", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupButtonListeners() {
        // Microphone toggle
        btnMic.setOnClickListener {
            toggleMicrophone()
        }

        // Camera toggle
        btnCamera.setOnClickListener {
            toggleCamera()
        }

        // Screen share toggle
        btnScreenShare.setOnClickListener {
            toggleScreenShare()
        }

        // Chat toggle
        btnChat.setOnClickListener {
            toggleChat()
        }

        // Chat send button
        chatSendButton.setOnClickListener {
            sendChatMessage()
        }

        chatAttachmentButton.setOnClickListener {
            openFilePicker()
        }

        removeFileButton.setOnClickListener {
            clearSelectedFile()
        }
    }

    private fun clearSelectedFile() {
        selectedFileUri = null
        selectedFileName = null
        selectedFileSize = 0
        selectedFileType = null
        filePreviewContainer.visibility = View.GONE
    }

    private fun openFilePicker() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*" // All file types
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(intent, PICK_FILE_REQUEST_CODE)
        } catch (e: Exception) {
            Log.e("VideoConference", "Error opening file picker: ${e.message}", e)
            Toast.makeText(this, "Cannot open file picker: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleMicrophone() {
        lifecycleScope.launch {
            try {
                isMicEnabled = !isMicEnabled
                room.localParticipant.setMicrophoneEnabled(isMicEnabled)

                // Update UI
                updateMicrophoneButtonState()

                Toast.makeText(
                    this@VideoConference,
                    if (isMicEnabled) "Microphone turned on" else "Microphone turned off",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this@VideoConference,
                    "Failed to toggle microphone: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun toggleCamera() {
        lifecycleScope.launch {
            try {
                isCameraEnabled = !isCameraEnabled
                room.localParticipant.setCameraEnabled(isCameraEnabled)

                // Update UI
                updateCameraButtonState()

                // Show or hide self view based on camera state - IMPORTANT!
                // Give some time for camera to initialize
                delay(500)
                updateSelfView()

                Toast.makeText(
                    this@VideoConference,
                    if (isCameraEnabled) "Camera turned on" else "Camera turned off",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("VideoConference", "Camera toggle error: ${e.message}", e)
                Toast.makeText(
                    this@VideoConference,
                    "Failed to toggle camera: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Updated method to manage self view visibility and connection
    private fun updateSelfView() {
        Log.d("VideoConference", "Updating self view, camera enabled: $isCameraEnabled")
        lifecycleScope.launch {
            try {
                if (isCameraEnabled) {
                    // Camera is on, show self view
                    withContext(Dispatchers.Main) {
                        // Make sure container is visible first
                        selfViewContainer.visibility = View.VISIBLE
                    }

                    // Small delay to ensure camera track is ready
                    delay(500)

                    // Get the local video publication SAFELY
                    val localVideoPublication =
                        room.localParticipant.getTrackPublication(Track.Source.CAMERA)
                    val localVideoTrack = localVideoPublication?.track as? VideoTrack

                    withContext(Dispatchers.Main) {
                        if (localVideoTrack != null) {
                            // First try to remove the renderer to avoid duplicate renderers
                            try {
                                localVideoTrack.removeRenderer(localRenderer)
                            } catch (e: Exception) {
                                Log.d("VideoConference", "No renderer to remove yet: ${e.message}")
                                // This is expected if renderer wasn't attached before
                            }

                            // Add self view renderer to the video track
                            try {
                                localVideoTrack.addRenderer(localRenderer)
                                isSelfViewVisible = true
                                Log.d("VideoConference", "Self view activated successfully")
                            } catch (e: Exception) {
                                Log.e("VideoConference", "Failed to add renderer: ${e.message}", e)
                                Toast.makeText(
                                    this@VideoConference,
                                    "Failed to display self view",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Log.d("VideoConference", "Local video track is not ready yet")
                            // Set up a retry with an increasing backoff
                            val handler = android.os.Handler(android.os.Looper.getMainLooper())
                            handler.postDelayed({
                                updateSelfView()
                            }, 1000) // Try again in 1 second
                        }
                    }
                } else {
                    // Camera is off, safely hide self view
                    withContext(Dispatchers.Main) {
                        try {
                            // Get the local video publication
                            val localVideoPublication =
                                room.localParticipant.getTrackPublication(Track.Source.CAMERA)
                            val localVideoTrack = localVideoPublication?.track as? VideoTrack

                            if (localVideoTrack != null) {
                                // Remove self view renderer from the video track
                                try {
                                    localVideoTrack.removeRenderer(localRenderer)
                                } catch (e: Exception) {
                                    Log.d(
                                        "VideoConference",
                                        "Error removing renderer: ${e.message}"
                                    )
                                    // Continue regardless of error here
                                }
                            }

                            // Always hide the self view container
                            selfViewContainer.visibility = View.GONE
                            isSelfViewVisible = false
                            Log.d("VideoConference", "Self view deactivated")
                        } catch (e: Exception) {
                            Log.e("VideoConference", "Error hiding self view: ${e.message}", e)
                            // Continue and hide the view anyway
                            selfViewContainer.visibility = View.GONE
                            isSelfViewVisible = false
                        }
                    }
                }
            } catch (e: Exception) {
                // Global error handler
                Log.e("VideoConference", "Error in updateSelfView: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@VideoConference,
                        "Error managing camera view",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Ensure view is in a consistent state
                    if (!isCameraEnabled) {
                        selfViewContainer.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun addSelfViewGestures() {
        val gestureDetector =
            GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
                override fun onDoubleTap(e: MotionEvent): Boolean {
                    toggleSelfViewSize()
                    return true
                }
            })

        selfViewContainer.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            false // Return false to not interfere with other touch handlers
        }
    }

    private fun toggleScreenShare() {
        lifecycleScope.launch {
            try {
                if (isScreenShareEnabled) {
                    // Stop screen sharing
                    room.localParticipant.setScreenShareEnabled(false)
                    isScreenShareEnabled = false
                    updateScreenShareButtonState()
                    Toast.makeText(
                        this@VideoConference,
                        "Screen sharing stopped",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    // Request permission to start screen sharing
                    val mediaProjectionManager = getSystemService(
                        Context.MEDIA_PROJECTION_SERVICE
                    ) as MediaProjectionManager
                    val captureIntent = mediaProjectionManager.createScreenCaptureIntent()
                    screenSharePermissionLauncher.launch(captureIntent)
                }
            } catch (e: Exception) {
                Log.e("VideoConference", "Screen share error: ${e.message}", e)
                isScreenShareEnabled = false
                updateScreenShareButtonState()
                Toast.makeText(
                    this@VideoConference,
                    "Failed to toggle screen sharing: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun toggleControlsVisibility() {
        val controlsContainer = findViewById<LinearLayout>(R.id.controls_container)

        areControlsVisible = !areControlsVisible

        // Update controls container visibility
        controlsContainer.visibility = if (areControlsVisible) View.VISIBLE else View.GONE

        // Update toggle button icon
        btnToggleControls.setImageResource(
            if (areControlsVisible) R.drawable.ic_expand_less else R.drawable.ic_expand_more
        )

        // If chat is visible and controls are hidden, adjust chat panel constraint
        val chatLayout = findViewById<ConstraintLayout>(R.id.chat_layout)
        if (chatLayout.visibility == View.VISIBLE) {
            val params = chatLayout.layoutParams as ConstraintLayout.LayoutParams
            if (areControlsVisible) {
                params.bottomToTop = R.id.controls_container
            } else {
                params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
            }
            chatLayout.layoutParams = params
        }

        // Similarly adjust any other views that depend on controls_container
        val videoContainer = findViewById<ZoomableFrameLayout>(R.id.video_container)
        val videoParams = videoContainer.layoutParams as ConstraintLayout.LayoutParams
        if (areControlsVisible) {
            videoParams.bottomToTop = R.id.controls_container
        } else {
            videoParams.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
        }
        videoContainer.layoutParams = videoParams

        // Adjust self view position if needed
        val selfViewContainer = findViewById<CardView>(R.id.self_view_container)
        val selfViewParams = selfViewContainer.layoutParams as ConstraintLayout.LayoutParams
        if (areControlsVisible) {
            selfViewParams.bottomToTop = R.id.controls_container
        } else {
            selfViewParams.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
        }
        selfViewContainer.layoutParams = selfViewParams
    }

    private val screenSharePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            lifecycleScope.launch {
                try {
                    val screenCaptureParams = result.data?.let { intent ->
                        io.livekit.android.room.track.screencapture.ScreenCaptureParams(intent)
                    }
                    room.localParticipant.setScreenShareEnabled(true, screenCaptureParams)
                    isScreenShareEnabled = true
                    updateScreenShareButtonState()
                    Toast.makeText(
                        this@VideoConference,
                        "Screen sharing started",
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (e: Exception) {
                    Log.e("VideoConference", "Screen share error: ${e.message}", e)
                    isScreenShareEnabled = false
                    updateScreenShareButtonState()
                    Toast.makeText(
                        this@VideoConference,
                        "Failed to start screen sharing: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else {
            isScreenShareEnabled = false
            updateScreenShareButtonState()
            Toast.makeText(
                this@VideoConference,
                "Screen sharing requires permission",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setupDraggableSelfView() {
        var dX = 0f
        var dY = 0f
        var lastAction = 0
        var startX = 0f
        var startY = 0f
        var hasMoved = false
        val touchSlop = 10f  // Distance in pixels before we consider it a drag

        selfViewContainer.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dX = view.x - event.rawX
                    dY = view.y - event.rawY
                    startX = event.rawX
                    startY = event.rawY
                    hasMoved = false
                    lastAction = MotionEvent.ACTION_DOWN
                    // Bring this view to front when touched
                    view.bringToFront()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val moveDistance = Math.sqrt(
                        Math.pow((event.rawX - startX).toDouble(), 2.0) +
                                Math.pow((event.rawY - startY).toDouble(), 2.0)
                    )

                    // Only consider it a move if we've moved beyond the touch slop
                    if (moveDistance > touchSlop) {
                        hasMoved = true
                    }

                    if (hasMoved) {
                        var newX = event.rawX + dX
                        var newY = event.rawY + dY

                        // Get parent container (safely cast to ViewGroup)
                        val parent = (view.parent as? ViewGroup) ?: return@setOnTouchListener false

                        // Constrain movement within parent bounds with padding
                        if (newX < 0) newX = 0f
                        if (newY < 0) newY = 0f
                        if (newX + view.width > parent.width) {
                            newX = parent.width - view.width.toFloat()
                        }

                        // Calculate controls height to prevent overlapping
                        val controlsContainer = findViewById<View>(R.id.controls_container)
                        val controlsHeight = controlsContainer?.height ?: 0

                        // Keep the view above controls
                        if (newY + view.height > parent.height - controlsHeight) {
                            newY = parent.height - view.height - controlsHeight.toFloat()
                        }

                        // Update view position
                        view.x = newX
                        view.y = newY
                        lastAction = MotionEvent.ACTION_MOVE
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!hasMoved && lastAction == MotionEvent.ACTION_DOWN) {
                        // This was a click, not a drag
                        toggleSelfViewSize()
                    }
                    true
                }

                else -> false
            }
        }
    }

    // Add this method to toggle between small and larger self view
    private fun toggleSelfViewSize() {
        val params = selfViewContainer.layoutParams
        if (params.width == 120) {
            // Expand to medium size
            params.width = 240
            params.height = 320
        } else if (params.width == 240) {
            // Return to small size
            params.width = 120
            params.height = 160
        }
        selfViewContainer.layoutParams = params
    }

    private fun toggleChat() {
        try {
            Log.d("VideoConference", "Toggling chat, current visibility: $isChatVisible")

            // Check if bottom sheet is properly initialized
            if (!isBottomSheetInitialized) {
                Log.d("VideoConference", "Bottom sheet not initialized, reinitializing...")
                initializeBottomSheetChat()
            }

            if (isChatVisible) {
                // Hide chat
                bottomSheetDialog.dismiss()
                isChatVisible = false
                Log.d("VideoConference", "Chat hidden")
            } else {
                // Show chat
                bottomSheetDialog.show()

                // Reset notification indicator
                hasUnreadMessages = false
                isChatVisible = true

                // Scroll to most recent message
                if (chatMessages.isNotEmpty()) {
                    chatRecyclerView.scrollToPosition(chatMessages.size - 1)
                }
                Log.d("VideoConference", "Chat shown")
            }

            // Update the button state
            updateChatButtonState()

        } catch (e: Exception) {
            Log.e("VideoConference", "Error toggling chat: ${e.message}", e)
            Toast.makeText(
                this,
                "Error opening chat: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()

            // Try to recover by reinitializing
            try {
                initializeBottomSheetChat()
            } catch (e2: Exception) {
                Log.e("VideoConference", "Failed to recover chat: ${e2.message}", e2)
            }
        }
    }


    // Updated sendChatMessage() function to actually send the message
    private fun sendChatMessage() {
        try {
            val messageText = chatMessageInput.text.toString().trim()
            val hasFile = selectedFileUri != null

            // Check if we have either text or file to send
            if (messageText.isEmpty() && !hasFile) {
                return
            }

            // Create a chat message
            val homeUser = SharedService.getUserDetailsFromSharedPreferences(this)
            val senderName = homeUser?.name ?: "Me"

            if (hasFile) {
                sendFileMessage(messageText, senderName)
            } else {
                // Send text-only message
                val message = ChatMessage(
                    senderName,
                    messageText,
                    userIdentity,
                    Date()
                )

                // Add to UI and scroll to the new message
                chatMessages.add(message)
                chatAdapter.notifyItemInserted(chatMessages.size - 1)
                chatRecyclerView.smoothScrollToPosition(chatMessages.size - 1)

                // Clear input
                chatMessageInput.text.clear()

                // Send to other participants using data channel
                lifecycleScope.launch {
                    try {
                        room.sendChatMessage(message, lifecycleScope)
                    } catch (e: Exception) {
                        Log.e("VideoConference", "Failed to send message: ${e.message}", e)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@VideoConference,
                                "Failed to send message",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("VideoConference", "Error in sendChatMessage: ${e.message}", e)
            Toast.makeText(
                this,
                "Error sending message: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun sendFileMessage(messageText: String, senderName: String) {
        lifecycleScope.launch {
            try {
                selectedFileUri?.let { uri ->
                    // Show sending indicator
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@VideoConference,
                            "Sending file...",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    // Get file metadata
                    val contentResolver = applicationContext.contentResolver
                    val fileName = getFileNameFromUri(uri) ?: "unknown_file"
                    val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
                    val fileSize = getFileSizeFromUri(uri)

                    // Generate a unique file ID
                    val fileId = UUID.randomUUID().toString()

                    // We'll handle the actual file URL once upload is complete
                    // For now, use a placeholder that indicates it's being uploaded
                    val tempFileUrl = "uploading:$fileId"

                    // Create file info
                    val fileInfo = ChatFileInfo(
                        fileId = fileId,
                        fileName = fileName,
                        fileSize = fileSize,
                        fileType = mimeType,
                        fileUrl = tempFileUrl,
                        thumbnailUrl = if (mimeType.startsWith("image/")) uri.toString() else null
                    )

                    // Create file message
                    val message = ChatMessage(
                        senderName,
                        messageText.ifEmpty { "Sent a file" },
                        userIdentity,
                        Date(),
                        fileInfo
                    )

                    // Add to UI immediately with "sending" state
                    withContext(Dispatchers.Main) {
                        chatMessages.add(message)
                        chatAdapter.notifyItemInserted(chatMessages.size - 1)
                        chatRecyclerView.smoothScrollToPosition(chatMessages.size - 1)

                        // Clear inputs
                        chatMessageInput.text.clear()
                        clearSelectedFile()
                    }

                    // Read file data
                    val fileData = readFileFromUri(uri)

                    // Initiate file transfer protocol
                    initiateFileTransfer(message, fileData)
                }
            } catch (e: Exception) {
                Log.e("VideoConference", "Error sending file: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@VideoConference,
                        "Error sending file: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun readFileFromUri(uri: Uri): ByteArray {
        contentResolver.openInputStream(uri)?.use { inputStream ->
            return inputStream.readBytes()
        }
        throw IOException("Cannot read file")
    }

    private fun getFileNameFromUri(uri: Uri): String? {
        val cursor = contentResolver.query(uri, null, null, null, null)
        return cursor?.use {
            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            it.moveToFirst()
            it.getString(nameIndex)
        }
    }

    private fun initiateFileTransfer(message: ChatMessage, fileData: ByteArray) {
        lifecycleScope.launch {
            try {
                // Create file transfer initialization message
                val fileInfo = message.fileInfo!!
                val initMessage = JSONObject().apply {
                    put("type", "file_init")
                    put("fileId", fileInfo.fileId)
                    put("fileName", fileInfo.fileName)
                    put("fileSize", fileInfo.fileSize)
                    put("fileType", fileInfo.fileType)
                    put("senderName", message.senderName)
                    put("senderId", message.senderId)
                    put("messageText", message.message)
                    put("timestamp", message.timestamp.time)
                    put("chunks", ceil(fileData.size / CHUNK_SIZE.toDouble()).toInt())
                }

                // Send the initialization message
                room.localParticipant.publishData(initMessage.toString().toByteArray())

                // Start sending file chunks
                sendFileInChunks(fileInfo.fileId, fileData)

            } catch (e: Exception) {
                Log.e("VideoConference", "Failed to initiate file transfer: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@VideoConference,
                        "Failed to send file",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun sendFileInChunks(fileId: String, fileData: ByteArray) {
        lifecycleScope.launch {
            try {
                // 1. Enforce 10 MB limit
                if (fileData.size > MAX_FILE_SIZE) {
                    Toast.makeText(
                        this@VideoConference,
                        "File too large. Max allowed size is 10 MB.",
                        Toast.LENGTH_SHORT
                    ).show()
                    updateFileTransferFailed(fileId)
                    return@launch
                }

                // 2. Chunking
                val totalChunks = ceil(fileData.size / CHUNK_SIZE.toDouble()).toInt()

                for (i in 0 until totalChunks) {
                    val start = i * CHUNK_SIZE
                    val end = minOf(start + CHUNK_SIZE, fileData.size)
                    val chunk = fileData.copyOfRange(start, end)

                    // 3. Create chunk message
                    val chunkMessage = JSONObject().apply {
                        put("type", "file_chunk")
                        put("fileId", fileId)
                        put("chunkIndex", i)
                        put("totalChunks", totalChunks)
                        put(
                            "data",
                            Base64.encodeToString(chunk, Base64.NO_WRAP)
                        ) // Use NO_WRAP to reduce overhead
                    }

                    // 4. Check size before sending
                    val chunkBytes = chunkMessage.toString().toByteArray()
                    if (chunkBytes.size > 15360) {
                        throw IllegalArgumentException("Chunk too large to send: ${chunkBytes.size} bytes")
                    }

                    // 5. Send chunk
                    room.localParticipant.publishData(chunkBytes)

                    // 6. Update progress every 10 chunks
                    if (i % 10 == 0 || totalChunks < 10) {
                        val progress = ((i + 1) * 100 / totalChunks)
                        withContext(Dispatchers.Main) {
                            updateFileTransferProgress(fileId, progress)
                        }
                    }

                    delay(50) // prevent flooding
                }

                // 7. Completion message
                val completionMessage = JSONObject().apply {
                    put("type", "file_complete")
                    put("fileId", fileId)
                    put("fileUrl", "https://files.example.com/$fileId")
                }

                room.localParticipant.publishData(completionMessage.toString().toByteArray())

                // 8. UI Update
                withContext(Dispatchers.Main) {
                    updateFileTransferComplete(fileId, "https://files.example.com/$fileId")
                }

            } catch (e: Exception) {
                Log.e("VideoConference", "Error sending file chunks: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@VideoConference,
                        "Error sending file: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                    updateFileTransferFailed(fileId)
                }
            }
        }
    }

    // Helper method to get file size from URI
    private fun getFileSizeFromUri(uri: Uri): Long {
        val cursor = contentResolver.query(uri, null, null, null, null)
        return cursor?.use {
            val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)
            it.moveToFirst()
            it.getLong(sizeIndex)
        } ?: 0
    }


    // Update file transfer progress in UI
    private fun updateFileTransferProgress(fileId: String, progress: Int) {
        // Find the message with this file ID and update its progress
        val messageIndex = chatMessages.indexOfFirst {
            it.fileInfo?.fileId == fileId
        }

        if (messageIndex >= 0) {
            // In a real app, you'd update a progress indicator in the message view
            // For now, just log the progress
            Log.d("VideoConference", "File $fileId upload progress: $progress%")
        }
    }

    // Update when file transfer is complete
    private fun updateFileTransferComplete(fileId: String, fileUrl: String) {
        val messageIndex = chatMessages.indexOfFirst {
            it.fileInfo?.fileId == fileId
        }

        if (messageIndex >= 0) {
            // Update the file URL in the message
            val message = chatMessages[messageIndex]
            val updatedFileInfo = message.fileInfo?.copy(fileUrl = fileUrl)
            val updatedMessage = message.copy(fileInfo = updatedFileInfo)

            chatMessages[messageIndex] = updatedMessage
            chatAdapter.notifyItemChanged(messageIndex)

            Toast.makeText(
                this@VideoConference,
                "File sent successfully",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Update when file transfer fails
    private fun updateFileTransferFailed(fileId: String) {
        val messageIndex = chatMessages.indexOfFirst {
            it.fileInfo?.fileId == fileId
        }

        if (messageIndex >= 0) {
            // In a real app, you'd update the UI to show the failure
            Log.d("VideoConference", "File $fileId upload failed")
        }
    }

    private fun updateMicrophoneButtonState() {
        btnMic.setImageResource(
            if (isMicEnabled) R.drawable.ic_mic_on else R.drawable.ic_mic_off
        )
    }

    private fun updateCameraButtonState() {
        btnCamera.setImageResource(
            if (isCameraEnabled) R.drawable.ic_video_on else R.drawable.ic_video_off
        )
    }

    private fun updateScreenShareButtonState() {
        btnScreenShare.setImageResource(
            if (isScreenShareEnabled) R.drawable.ic_screen_share_on else R.drawable.ic_screen_share_off
        )
    }

    private fun updateChatButtonState() {
        try {
            if (isChatVisible) {
                btnChat.setImageResource(R.drawable.ic_chat_active)
            } else {
                btnChat.setImageResource(
                    if (hasUnreadMessages) R.drawable.ic_chat_notification else R.drawable.ic_chat
                )
            }
        } catch (e: Exception) {
            Log.e("VideoConference", "Error updating chat button: ${e.message}", e)
            // Fail silently - don't crash the app over a button icon
        }
    }

    private fun setupRoomEventListeners() {
        lifecycleScope.launch {
            room.events.collect { event ->
                when (event) {
                    is RoomEvent.TrackSubscribed -> onTrackSubscribed(event)
                    is RoomEvent.TrackUnsubscribed -> onTrackUnsubscribed(event)
                    is RoomEvent.ParticipantConnected -> onParticipantConnected(event)
                    is RoomEvent.ParticipantDisconnected -> onParticipantDisconnected(event)
                    is RoomEvent.DataReceived -> onDataReceived(event)
                    is RoomEvent.LocalTrackSubscribed -> onLocalTrackPublished(event)
                    else -> {}
                }
            }
        }
    }

    private fun onLocalTrackPublished(event: RoomEvent.LocalTrackSubscribed) {
        Log.d("VideoConference", "Local track published: ${event.publication.source}")

        if (event.publication.source == Track.Source.CAMERA) {
            lifecycleScope.launch {
                // Short delay to ensure the track is fully ready
                delay(500)
                updateSelfView()
            }
        }
    }

    private fun connectToRoom() {
        try {
            lifecycleScope.launch {
                try {
                    // Show loading indicator
                    findViewById<View>(R.id.progress).visibility = View.VISIBLE

                    // Setup event handling BEFORE connecting
                    setupRoomEventListeners()

                    // Generate token from backend
                    val tokenResponse = generateToken()
                    userIdentity = tokenResponse.identity

                    // Update chat adapter with correct user ID
                    chatAdapter = ChatMessageAdapter(chatMessages, userIdentity)
                    chatRecyclerView.adapter = chatAdapter

                    // Connect to server using token from backend
                    room.connect(
                        tokenResponse.serverUrl,
                        tokenResponse.token
                    )

                    // Turn on audio/video recording based on user role
                    val localParticipant = room.localParticipant

                    // Enable microphone and camera based on role permissions
                    // Teachers and admins can publish by default
                    val canPublish = userRole == "teacher" || userRole == "admin"
                    isMicEnabled = canPublish
                    isCameraEnabled = canPublish

                    // Update UI button states
                    updateMicrophoneButtonState()
                    updateCameraButtonState()
                    updateScreenShareButtonState()
                    updateChatButtonState()

                    // Important: Enable tracks AFTER updating UI state
                    localParticipant.setMicrophoneEnabled(isMicEnabled)
                    localParticipant.setCameraEnabled(isCameraEnabled)

                    // For students, initially they are muted but can unmute if given permission
                    if (userRole == "student") {
                        // Show UI controls for students to request to speak
                        setupStudentControls()
                    } else {
                        // Show instructor controls
                        setupInstructorControls()
                    }

                    // Attach video of remote participant if already available
                    val remoteVideoTrack = room.remoteParticipants.values.firstOrNull()
                        ?.getTrackPublication(Track.Source.CAMERA)
                        ?.track as? VideoTrack

                    if (remoteVideoTrack != null) {
                        attachVideo(remoteVideoTrack)
                    } else {
                        // Hide loading indicator if no remote video yet
                        findViewById<View>(R.id.progress).visibility = View.GONE
                    }

                    // Show joining success message
                    Toast.makeText(
                        this@VideoConference,
                        "Connected to meeting: $roomName",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Setup local video self-view after successful connection
                    // with a slight delay to ensure camera is initialized
                    delay(1000)
                    setupLocalVideo()
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        // Hide loading indicator
                        findViewById<View>(R.id.progress).visibility = View.GONE

                        Log.e("VideoConference", "Connection failed: ${e.message}", e)
                        Toast.makeText(
                            this@VideoConference,
                            "Connection failed: ${e.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("VideoConference", "Connection attempt failed: ${e.message}", e)
            Toast.makeText(
                this@VideoConference,
                "Connection failed: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setupLocalVideo() {
        lifecycleScope.launch {
            if (isCameraEnabled) {
                try {
                    // Add a delay to ensure the camera track is published
                    delay(1000)

                    // Log to debug
                    Log.d("VideoConference", "Setting up local video")

                    // Get publication
                    val publication = room.localParticipant.getTrackPublication(Track.Source.CAMERA)

                    if (publication != null) {
                        Log.d("VideoConference", "Found camera publication")
                        val videoTrack = publication.track as? VideoTrack

                        if (videoTrack != null) {
                            Log.d("VideoConference", "Found video track, attaching to self view")

                            withContext(Dispatchers.Main) {
                                try {
                                    // Remove renderer if already attached
                                    videoTrack.removeRenderer(localRenderer)
                                } catch (e: Exception) {
                                    // Ignore if not attached yet
                                }

                                // Add renderer and make visible
                                videoTrack.addRenderer(localRenderer)
                                selfViewContainer.visibility = View.VISIBLE
                                isSelfViewVisible = true

                                Log.d("VideoConference", "Self view setup complete")
                            }
                        } else {
                            Log.d("VideoConference", "Video track is null, retrying...")
                            // Try again after a delay
                            delay(1000)
                            updateSelfView()
                        }
                    } else {
                        Log.d("VideoConference", "Camera publication not found, retrying...")
                        // Try again after a delay
                        delay(1000)
                        updateSelfView()
                    }
                } catch (e: Exception) {
                    Log.e("VideoConference", "Error in setupLocalVideo: ${e.message}", e)
                }
            }
        }
    }

    private fun setupStudentControls() {
        btnScreenShare.visibility = View.GONE // Students typically can't screen share
    }

    private fun setupInstructorControls() {
        btnScreenShare.visibility = View.VISIBLE
    }

    private suspend fun generateToken(): TokenResponse {
        val retrofit = RetrofitClient.getClient()
        val apiService = retrofit.create(ApiService::class.java)
        val homeUser = SharedService.getUserDetailsFromSharedPreferences(this)

        val token = SharedService.getAuthToken(this)
        // Generate a unique identity based on user info
        val identity = "${homeUser?.name}_${System.currentTimeMillis()}"

        try {
            // Make actual API call to generate token using the LiveKit token API
            return withContext(Dispatchers.IO) {
                // Call the LiveKit token API with positional arguments (not named)
                val response =
                    apiService.generateLiveKitToken(roomId, identity, true, userRole, token)
                        .execute()

                if (response.isSuccessful && response.body() != null) {
                    response.body()!!
                } else {
                    throw Exception("Failed to get token: ${response.errorBody()?.string()}")
                }
            }
        } catch (e: Exception) {
            // Handle error
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@VideoConference,
                    "Failed to generate token: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }

            // Throw exception to prevent continuing with invalid token
            throw e
        }
    }

    private fun onTrackSubscribed(event: RoomEvent.TrackSubscribed) {
        val track = event.track
        val participant = event.participant

        // Log track subscription for debugging
        Log.d(
            "VideoConference",
            "Track subscribed: ${track.kind} from ${participant.identity}, source: ${event.publication.source}"
        )

        // First check the track kind
        when (track.kind) {
            Track.Kind.VIDEO -> {
                // Need to cast the track to VideoTrack
                if (track is VideoTrack) {
                    // For video tracks, check the source
                    when (event.publication.source) {
                        Track.Source.CAMERA -> {
                            // Handle camera video track - use main UI thread to prevent rendering issues
                            runOnUiThread {
                                // Only attach camera if there's no screen share active
                                if (currentScreenShareTrack == null) {
                                    attachVideo(track)
                                } else {
                                    // Store reference to camera track but don't display it
                                    currentVideoTrack = track
                                }
                            }
                        }

                        Track.Source.SCREEN_SHARE -> {
                            // Handle screen share video track - use main UI thread
                            runOnUiThread {
                                // Immediately stop any rendering of the previous screen share
                                currentScreenShareTrack?.removeRenderer(screenShareRenderer)

                                // Handle the new screen share with prioritized focus
                                attachScreenShare(track)

                                // Add system message to chat
                                val systemMessage = ChatMessage(
                                    "System",
                                    "${participant.identity} started screen sharing",
                                    "system",
                                    Date()
                                )
                                chatMessages.add(systemMessage)
                                chatAdapter.notifyItemInserted(chatMessages.size - 1)
                            }
                        }

                        else -> {
                            // Handle other video tracks
                            runOnUiThread {
                                attachVideo(track)
                            }
                        }
                    }
                } else {
                    Toast.makeText(
                        this,
                        "Track kind is VIDEO but not instance of VideoTrack",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            Track.Kind.AUDIO -> {
                if (track is AudioTrack) {
                    // Handle audio tracks
                    when (event.publication.source) {
                        Track.Source.MICROPHONE -> {
                            // Handle microphone audio
                            enableAudio(track)
                        }

                        Track.Source.SCREEN_SHARE_AUDIO -> {
                            // Handle screen share audio
                            enableScreenShareAudio(track)
                        }

                        else -> {
                            // Handle other audio tracks
                            enableAudio(track)
                        }
                    }
                } else {
                    Toast.makeText(
                        this,
                        "Track kind is AUDIO but not instance of AudioTrack",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            else -> {
                // Handle unknown track kinds
                Toast.makeText(this, "Unknown track kind: ${track.kind}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun enableAudio(track: AudioTrack) {
        // LiveKit handles audio routing automatically, but we can add additional
        // control logic here if needed
        try {
            // You could add audio focus management here
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

            // Ensure audio is routed to appropriate output (speaker/earpiece)
            if (audioManager.isWiredHeadsetOn) {
                // Use wired headset if connected
                audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                audioManager.isSpeakerphoneOn = false
            } else {
                // Use speakerphone for conference calls by default
                audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                audioManager.isSpeakerphoneOn = true
            }

            // Log successful audio setup
            Log.d("VideoConference", "Audio track enabled from participant: ${track.sid}")

        } catch (e: Exception) {
            Log.e("VideoConference", "Error configuring audio: ${e.message}", e)
            // Continue anyway since LiveKit handles core audio functionality
        }
    }

    private fun onTrackUnsubscribed(event: RoomEvent.TrackUnsubscribed) {
        // Handle track unsubscription
        runOnUiThread {
            val track = event.track

            // First check the track kind
            when (track.kind) {
                Track.Kind.VIDEO -> {
                    // For video tracks, check the source and cast if necessary
                    if (track is VideoTrack) {
                        when (event.publications.source) {
                            Track.Source.SCREEN_SHARE -> {
                                Toast.makeText(this, "Screen share video ended", Toast.LENGTH_SHORT)
                                    .show()
                                detachScreenShare()
                            }

                            Track.Source.CAMERA -> {
                                Toast.makeText(this, "Video track unsubscribed", Toast.LENGTH_SHORT)
                                    .show()
                                detachVideo(track)
                            }

                            else -> {
                                Toast.makeText(this, "Video track unsubscribed", Toast.LENGTH_SHORT)
                                    .show()
                                detachVideo(track)
                            }
                        }
                    }
                }

                Track.Kind.AUDIO -> {
                    // For audio tracks, check the source and cast if necessary
                    if (track is AudioTrack) {
                        when (event.publications.source) {
                            Track.Source.SCREEN_SHARE_AUDIO -> {
                                Toast.makeText(this, "Screen share audio ended", Toast.LENGTH_SHORT)
                                    .show()
                                disableScreenShareAudio()
                            }

                            Track.Source.MICROPHONE -> {
                                Toast.makeText(this, "Audio track unsubscribed", Toast.LENGTH_SHORT)
                                    .show()
                                disableAudio(track)
                            }

                            else -> {
                                Toast.makeText(this, "Audio track unsubscribed", Toast.LENGTH_SHORT)
                                    .show()
                                disableAudio(track)
                            }
                        }
                    }
                }

                else -> {
                    Toast.makeText(this, "Unknown track unsubscribed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun enableScreenShareAudio(track: AudioTrack) {
        // Enable the screen share audio track
        // This will be automatically handled by LiveKit's audio system
        // but you might want to add specific handling logic here
        runOnUiThread {
            Toast.makeText(this, "Screen share audio enabled", Toast.LENGTH_SHORT).show()
        }
    }

    private fun detachScreenShare() {
        runOnUiThread {
            try {
                Log.d("VideoConference", "Detaching screen share")

                // Properly clean up the screen share track
                if (currentScreenShareTrack != null) {
                    // Remove from renderer
                    currentScreenShareTrack?.removeRenderer(screenShareRenderer)
                    currentScreenShareTrack = null
                }

                // Hide screen share renderer
                screenShareRenderer.visibility = View.GONE

                // Show camera view if we have one
                if (currentVideoTrack != null) {
                    videoRenderer.visibility = View.VISIBLE
                    videoRenderer.bringToFront()

                    // Make sure the camera video is properly attached
                    currentVideoTrack?.let { track ->
                        // LiveKit doesn't expose renderers list, so we'll just re-attach
                        // It should handle duplicate renderers internally
                        track.addRenderer(videoRenderer)
                    }
                } else {
                    // Show loading if no camera view is available
                    findViewById<View>(R.id.progress).visibility = View.VISIBLE

                    // Look for any available camera tracks
                    lifecycleScope.launch {
                        val replacement = room.remoteParticipants.values
                            .firstOrNull { participant ->
                                participant.getTrackPublication(Track.Source.CAMERA)?.track != null
                            }
                            ?.getTrackPublication(Track.Source.CAMERA)
                            ?.track as? VideoTrack

                        if (replacement != null) {
                            withContext(Dispatchers.Main) {
                                attachVideo(replacement)
                            }
                        }
                    }
                }

                // Force layout refresh
                findViewById<ViewGroup>(android.R.id.content).invalidate()
            } catch (e: Exception) {
                Log.e("VideoConference", "Error detaching screen share: ${e.message}", e)
            }
        }
    }

    private fun detachVideo(track: VideoTrack) {
        // Remove the track from the renderer
        track.removeRenderer(videoRenderer)

        // Only clear current track reference if it matches the one being detached
        if (currentVideoTrack == track) {
            currentVideoTrack = null
        }

        // Check if there are any other video tracks we should display instead
        lifecycleScope.launch {
            // Try to find any other participant's camera
            val replacement = room.remoteParticipants.values
                .firstOrNull { participant ->
                    participant.getTrackPublication(Track.Source.CAMERA)?.track != null &&
                            participant.getTrackPublication(Track.Source.CAMERA)?.track != track
                }
                ?.getTrackPublication(Track.Source.CAMERA)
                ?.track as? VideoTrack

            if (replacement != null) {
                attachVideo(replacement)
            } else {
                // Only show progress indicator if screen share is not active
                if (currentScreenShareTrack == null || screenShareRenderer.visibility != View.VISIBLE) {
                    findViewById<View>(R.id.progress).visibility = View.VISIBLE
                }
            }
        }
    }

    private fun disableScreenShareAudio() {
        // Handle disabling screen share audio
        // Usually handled automatically by LiveKit, but you can add UI feedback here
        runOnUiThread {
            Toast.makeText(this, "Screen share audio disabled", Toast.LENGTH_SHORT).show()
        }
    }

    private fun disableAudio(track: AudioTrack) {
        // Handle disabling an audio track
        // Usually handled automatically by LiveKit
        val participant = room.remoteParticipants.values.find { participant ->
            participant.getTrackPublication(Track.Source.MICROPHONE)?.track == track
        }

        runOnUiThread {
            // Show a subtle notification about participant audio state
            participant?.let { p ->
                // Add system message to chat about audio being muted
                val systemMessage = ChatMessage(
                    "System",
                    "${p.identity} turned off their microphone",
                    "system",
                    Date()
                )
                chatMessages.add(systemMessage)
                chatAdapter.notifyItemInserted(chatMessages.size - 1)

                // If chat is visible, scroll to show the new message
                if (isChatVisible && chatMessages.isNotEmpty()) {
                    chatRecyclerView.scrollToPosition(chatMessages.size - 1)
                }
            }
        }
    }

    private fun attachScreenShare(videoTrack: VideoTrack) {
        runOnUiThread {
            try {
                // First properly clean up any existing screen share
                currentScreenShareTrack?.removeRenderer(screenShareRenderer)

                // Set up new screen share
                currentScreenShareTrack = videoTrack

                // Initialize the screen share renderer
                // We'll always call init since LiveKit will handle already initialized renderers
                try {
                    room.initVideoRenderer(screenShareRenderer)
                } catch (e: Exception) {
                    // If already initialized, the SDK might handle it internally
                    Log.d("VideoConference", "Screen share renderer initialization: ${e.message}")
                }

                // Remove renderer first to avoid duplicate renderer issues
                videoTrack.removeRenderer(screenShareRenderer)

                // Add to our renderer
                videoTrack.addRenderer(screenShareRenderer)

                // Make screen share view visible and camera view invisible
                screenShareRenderer.visibility = View.VISIBLE
                videoRenderer.visibility = View.GONE

                // Make sure screen share is on top
                screenShareRenderer.bringToFront()

                // Hide loading indicator
                findViewById<View>(R.id.progress).visibility = View.GONE

                // Add system message to chat
                val participant = room.remoteParticipants.values.firstOrNull {
                    it.getTrackPublication(Track.Source.SCREEN_SHARE)?.track == videoTrack
                }
                val participantName = participant?.identity ?: "Someone"

                val systemMessage = ChatMessage(
                    "System",
                    "$participantName started screen sharing",
                    "system",
                    Date()
                )
                chatMessages.add(systemMessage)
                chatAdapter.notifyItemInserted(chatMessages.size - 1)

                Toast.makeText(this@VideoConference, "Screen share started", Toast.LENGTH_SHORT)
                    .show()

                // Force a layout refresh
                screenShareRenderer.requestLayout()
            } catch (e: Exception) {
                Log.e("VideoConference", "Error attaching screen share: ${e.message}", e)
                Toast.makeText(
                    this@VideoConference,
                    "Error displaying screen share: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun onParticipantConnected(event: RoomEvent.ParticipantConnected) {
        // Handle new participant connection
        runOnUiThread {
            Toast.makeText(this, "${event.participant.identity} joined", Toast.LENGTH_SHORT).show()

            // Add system message to chat
            val systemMessage = ChatMessage(
                "System",
                "${event.participant.identity} joined the meeting",
                "system",
                Date()
            )
            chatMessages.add(systemMessage)
            chatAdapter.notifyItemInserted(chatMessages.size - 1)
        }
    }

    private fun onParticipantDisconnected(event: RoomEvent.ParticipantDisconnected) {
        // Handle participant disconnection
        runOnUiThread {
            Toast.makeText(this, "${event.participant.identity} left", Toast.LENGTH_SHORT).show()

            // Add system message to chat
            val systemMessage = ChatMessage(
                "System",
                "${event.participant.identity} left the meeting",
                "system",
                Date()
            )
            chatMessages.add(systemMessage)
            chatAdapter.notifyItemInserted(chatMessages.size - 1)
        }
    }

    private fun onDataReceived(event: RoomEvent.DataReceived) {
        try {
            val data = String(event.data)
            Log.d("VideoConference", "Received data: $data")

            val json = JSONObject(data)
            val messageType = json.getString("type")

            when (messageType) {
                "chat" -> handleChatMessage(json)
                "file_init" -> handleFileInitialization(json)
                "file_chunk" -> handleFileChunk(json)
                "file_complete" -> handleFileComplete(json)
                else -> Log.d("VideoConference", "Unknown message type: $messageType")
            }
        } catch (e: Exception) {
            Log.e("VideoConference", "Error processing received data: ${e.message}", e)
        }
    }

    private fun handleChatMessage(json: JSONObject) {
        val senderName = json.getString("sender")
        val senderRole = json.optString("role", "")
        val message = json.getString("message")

        // Handle the ISO timestamp format (2025-05-18T09:09:01.798Z)
        val timestampStr = json.getString("timestamp")
        val timestamp = try {
            val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            formatter.timeZone = TimeZone.getTimeZone("UTC")
            formatter.parse(timestampStr) ?: Date()
        } catch (e: Exception) {
            Log.e("VideoConference", "Error parsing timestamp: ${e.message}", e)
            Date() // Fallback to current time if parsing fails
        }

        // Use sender name as ID if there's no specific senderId
        val senderId = senderName

        // Process fileInfo if present
        val fileInfo = if (!json.isNull("fileInfo")) {
            val fileInfoObj = json.getJSONObject("fileInfo")
            ChatFileInfo(
                fileId = fileInfoObj.optString("fileId", ""),
                fileName = fileInfoObj.optString("fileName", ""),
                fileSize = fileInfoObj.optLong("fileSize", 0),
                fileType = fileInfoObj.optString("fileType", ""),
                fileUrl = fileInfoObj.optString("fileUrl", ""),
                thumbnailUrl = fileInfoObj.optString("thumbnailUrl", "")
            )
        } else {
            null
        }

        // Check if the message is from someone else
        if (senderId != userIdentity) {
            // Create chat message with file info if available
            val chatMessage = if (fileInfo != null) {
                ChatMessage(senderName, message, senderId, timestamp, fileInfo)
            } else {
                ChatMessage(senderName, message, senderId, timestamp)
            }

            runOnUiThread {
                // Add to messages list
                chatMessages.add(chatMessage)
                chatAdapter.notifyItemInserted(chatMessages.size - 1)

                // If chat is visible, scroll to new message
                if (isChatVisible) {
                    chatRecyclerView.scrollToPosition(chatMessages.size - 1)
                } else {
                    // Set unread messages flag if chat isn't visible
                    hasUnreadMessages = true
                    updateChatButtonState()

                    // Optional: Provide feedback like vibration
                    val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    if (vibrator.hasVibrator()) {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            vibrator.vibrate(
                                VibrationEffect.createOneShot(
                                    150,
                                    VibrationEffect.DEFAULT_AMPLITUDE
                                )
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            vibrator.vibrate(150)
                        }
                    }
                }

                // Log for debugging including file info if present
                if (fileInfo != null) {
                    Log.d(
                        "VideoConference",
                        "Added message from $senderName ($senderRole): $message with file: ${fileInfo.fileName}"
                    )
                } else {
                    Log.d(
                        "VideoConference",
                        "Added message from $senderName ($senderRole): $message"
                    )
                }
            }
        }
    }

    private fun handleFileInitialization(json: JSONObject) {
        try {
            val fileId = json.getString("fileId")
            val fileName = json.getString("fileName")
            val fileSize = json.getLong("fileSize")
            val fileType = json.getString("fileType")
            val senderName = json.getString("senderName")
            val senderId = json.getString("senderId")
            val messageText = json.getString("messageText")
            val timestamp = Date(json.getLong("timestamp"))
            val totalChunks = json.getInt("chunks")

            // Create a new file transfer session
            val fileTransferSession = FileTransferSession(
                fileId = fileId,
                fileName = fileName,
                fileType = fileType,
                fileSize = fileSize,
                totalChunks = totalChunks,
                chunks = mutableMapOf()
            )

            // Store in our file transfers map
            fileTransfers[fileId] = fileTransferSession

            // Create a placeholder message to show in the UI
            val fileInfo = ChatFileInfo(
                fileId = fileId,
                fileName = fileName,
                fileSize = fileSize,
                fileType = fileType,
                fileUrl = "receiving:$fileId", // Special URL indicating file is being received
                thumbnailUrl = null
            )

            val chatMessage = ChatMessage(
                senderName = senderName,
                message = messageText.ifEmpty { "Sent a file" },
                senderId = senderId,
                timestamp = timestamp,
                fileInfo = fileInfo
            )

            runOnUiThread {
                // Add message with "receiving" state
                chatMessages.add(chatMessage)
                chatAdapter.notifyItemInserted(chatMessages.size - 1)
                chatRecyclerView.scrollToPosition(chatMessages.size - 1)

                // Show toast notification
                Toast.makeText(
                    this@VideoConference,
                    "Receiving file: $fileName",
                    Toast.LENGTH_SHORT
                ).show()
            }

            Log.d("VideoConference", "File transfer initiated: $fileId, chunks: $totalChunks")
        } catch (e: Exception) {
            Log.e("VideoConference", "Error handling file initialization: ${e.message}", e)
        }
    }

    private fun handleFileChunk(json: JSONObject) {
        try {
            val fileId = json.getString("fileId")
            val chunkIndex = json.getInt("chunkIndex")
            val totalChunks = json.getInt("totalChunks")
            val base64Data = json.getString("data")

            // Decode data
            val chunkData = Base64.decode(base64Data, Base64.NO_WRAP)

            // Store chunk in session
            val session = fileTransfers[fileId] ?: return
            session.chunks[chunkIndex] = chunkData

            // Update progress every 10% or for small files
            val progress = ((session.chunks.size.toFloat() / totalChunks) * 100).toInt()
            if (chunkIndex % max(1, totalChunks / 10) == 0 || session.chunks.size == totalChunks) {
                runOnUiThread {
                    updateFileTransferProgress(fileId, progress)
                }
            }

            // Check if we have all chunks
            if (session.chunks.size == totalChunks) {
                // We have all chunks, assemble the file
                assembleFile(fileId)
            }
        } catch (e: Exception) {
            Log.e("VideoConference", "Error handling file chunk: ${e.message}", e)
        }
    }

    private fun handleFileComplete(json: JSONObject) {
        try {
            val fileId = json.getString("fileId")
            // In a real implementation, we'd verify the assembled file here
            // For now, we just ensure the UI is updated
            runOnUiThread {
                updateFileTransferComplete(fileId, "local:$fileId")
            }
        } catch (e: Exception) {
            Log.e("VideoConference", "Error handling file completion: ${e.message}", e)
        }
    }

    private fun assembleFile(fileId: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val session = fileTransfers[fileId] ?: return@launch

                // Create directory if it doesn't exist
                val fileDir =
                    File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "conference_files")
                if (!fileDir.exists()) {
                    fileDir.mkdirs()
                }

                // Create file with unique name
                val file = File(fileDir, session.fileName)

                // Assemble chunks in order
                FileOutputStream(file).use { fos ->
                    for (i in 0 until session.totalChunks) {
                        val chunk = session.chunks[i] ?: continue
                        fos.write(chunk)
                    }
                }

                // Update UI with local file path
                withContext(Dispatchers.Main) {
                    updateFileTransferComplete(fileId, file.absolutePath)

                    // Show notification
                    Toast.makeText(
                        this@VideoConference,
                        "File downloaded: ${session.fileName}",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                // Clean up session data
                fileTransfers.remove(fileId)

            } catch (e: Exception) {
                Log.e("VideoConference", "Error assembling file: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    updateFileTransferFailed(fileId)
                    Toast.makeText(
                        this@VideoConference,
                        "Failed to save file: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun attachVideo(videoTrack: VideoTrack) {
        runOnUiThread {
            try {
                Log.d("VideoConference", "Attaching camera video track")

                // First detach current track if exists to prevent rendering conflicts
                currentVideoTrack?.removeRenderer(videoRenderer)

                // Set the new track and attach to renderer
                currentVideoTrack = videoTrack

                // Initialize the video renderer if needed
                // Since there's no direct isInitialized property, we can check if it's been set up
                // You might need to use your own tracking variable or another approach specific to your implementation
                try {
                    room.initVideoRenderer(videoRenderer)
                } catch (e: Exception) {
                    // If already initialized, the SDK might throw an exception or handle it internally
                    Log.d(
                        "VideoConference",
                        "Video renderer already initialized or error: ${e.message}"
                    )
                }

                // Only show camera if no screen share is active
                if (currentScreenShareTrack == null || screenShareRenderer.visibility != View.VISIBLE) {
                    // Since removeAllRenderers() doesn't exist, just add our renderer
                    // The VideoTrack will manage renderer references internally
                    videoTrack.addRenderer(videoRenderer)

                    // Make sure video renderer is visible
                    videoRenderer.visibility = View.VISIBLE
                    videoRenderer.bringToFront()

                    // Force layout refresh
                    videoRenderer.requestLayout()
                } else {
                    // If screen share is active, just save the track reference without showing it
                    Log.d(
                        "VideoConference",
                        "Screen share is active, storing camera track without displaying"
                    )
                }

                // Only hide progress once rendering is established
                findViewById<View>(R.id.progress).visibility = View.GONE
            } catch (e: Exception) {
                Log.e("VideoConference", "Error attaching video: ${e.message}", e)
                Toast.makeText(
                    this@VideoConference,
                    "Error displaying video: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun requestNeededPermissions(onHasPermissions: () -> Unit) {
        val requestPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { grants ->
            var hasDenied = false
            grants.entries.forEach { grant ->
                if (!grant.value) {
                    Toast.makeText(this, "Missing permission: ${grant.key}", Toast.LENGTH_SHORT)
                        .show()
                    hasDenied = true
                }
            }
            if (!hasDenied) onHasPermissions()
        }

        val neededPermissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA
        ).filter {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_DENIED
        }.toMutableList()

        // Add foreground service permission for Android 10+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            neededPermissions.add(Manifest.permission.FOREGROUND_SERVICE)
        }

        if (neededPermissions.isNotEmpty()) {
            requestPermissionLauncher.launch(neededPermissions.toTypedArray())
        } else {
            onHasPermissions()
        }
    }

    override fun onDestroy() {
        // Clean up self view renderer
        if (isSelfViewVisible) {
            try {
                val localVideoPublication =
                    room.localParticipant.getTrackPublication(Track.Source.CAMERA)
                if (localVideoPublication != null) {
                    val localVideoTrack = localVideoPublication.track as? VideoTrack
                    localVideoTrack?.removeRenderer(localRenderer)
                }
                localRenderer.release()
            } catch (e: Exception) {
                Log.e("VideoConference", "Error cleaning up self view: ${e.message}", e)
            }
        }

        // Existing cleanup code
        currentVideoTrack?.removeRenderer(videoRenderer)
        currentScreenShareTrack?.removeRenderer(screenShareRenderer)
        videoRenderer.release()
        screenShareRenderer.release()

        // Ensure room is disconnected when activity is destroyed
        room.disconnect()

        super.onDestroy()
    }
}