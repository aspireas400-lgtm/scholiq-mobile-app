package com.scholiq.activity.common.message.conference

    import android.content.Context
    import android.util.AttributeSet
    import android.view.GestureDetector
    import android.view.MotionEvent
    import android.view.ScaleGestureDetector
    import android.view.animation.DecelerateInterpolator
    import android.widget.FrameLayout

    class ZoomableFrameLayout @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : FrameLayout(context, attrs, defStyleAttr) {

        private val scaleGestureDetector: ScaleGestureDetector
        private val gestureDetector: GestureDetector
        private var scaleFactor = 1.0f
        private var focusX = 0f
        private var focusY = 0f
        private var translateX = 0f
        private var translateY = 0f
        private var lastTouchX = 0f
        private var lastTouchY = 0f
        private var activePtrId = MotionEvent.INVALID_POINTER_ID
        private var velocityTracker: android.view.VelocityTracker? = null

        // For smooth animations
        private val interpolator = DecelerateInterpolator()

        // Updated zoom ranges
        private val maxZoom = 5.0f    // 5x zoom in
        private val minZoom = 0.2f    // 5x zoom out (1/5 = 0.2)
        private val defaultZoom = 1.0f

        // Double tap zoom level options
        private val doubleTapZoomIn = 2.0f
        private val doubleTapZoomOut = 0.5f

        init {
            scaleGestureDetector = ScaleGestureDetector(context, ScaleListener())
            scaleGestureDetector.isQuickScaleEnabled = false // Disable quick scale for smoother zooming

            gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                override fun onDoubleTap(e: MotionEvent): Boolean {
                    // Set focus point to double tap location
                    focusX = e.x
                    focusY = e.y

                    when {
                        // Reset to normal if significantly zoomed in or out
                        scaleFactor > 1.5f || scaleFactor < 0.75f -> animateToScale(defaultZoom)
                        // Zoom in if at normal view
                        scaleFactor == defaultZoom -> animateToScale(doubleTapZoomIn)
                        // Otherwise zoom out a bit
                        else -> animateToScale(doubleTapZoomOut)
                    }
                    return true
                }

                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {
                    // Handle fling gestures when zoomed in for smoother scrolling
                    if (scaleFactor > 1.1f) {
                        // Apply a dampened fling effect
                        val dampingFactor = 0.15f
                        translateX += velocityX * dampingFactor
                        translateY += velocityY * dampingFactor
                        constrainTranslation()
                        applyTransformation()
                        return true
                    }
                    return false
                }
            })

            // Enable hardware acceleration for smoother rendering
            setLayerType(LAYER_TYPE_HARDWARE, null)
        }

        private fun animateToScale(targetScale: Float) {
            val startScale = scaleFactor
            post {
                val animator = android.animation.ValueAnimator.ofFloat(startScale, targetScale)
                animator.duration = 300 // 300ms animation
                animator.interpolator = interpolator

                animator.addUpdateListener { animation ->
                    val animatedValue = animation.animatedValue as Float
                    scaleFactor = animatedValue

                    if (animatedValue == defaultZoom) {
                        // Reset translation when returning to default zoom
                        translateX = 0f
                        translateY = 0f
                    }

                    applyTransformation()
                }

                animator.start()
            }
        }

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            scaleGestureDetector.onTouchEvent(ev)
            gestureDetector.onTouchEvent(ev)

            // Intercept touch events when zoomed in or out from default
            return scaleFactor != defaultZoom || super.onInterceptTouchEvent(ev)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            // Initialize velocity tracker if needed
            if (velocityTracker == null) {
                velocityTracker = android.view.VelocityTracker.obtain()
            }
            velocityTracker?.addMovement(event)

            // Process touch through gesture detectors
            scaleGestureDetector.onTouchEvent(event)
            gestureDetector.onTouchEvent(event)

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.x
                    lastTouchY = event.y
                    activePtrId = event.getPointerId(0)
                    parent.requestDisallowInterceptTouchEvent(true)
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (scaleFactor != defaultZoom) {
                        val pointerIndex = event.findPointerIndex(activePtrId)
                        if (pointerIndex >= 0) {
                            val x = event.getX(pointerIndex)
                            val y = event.getY(pointerIndex)

                            // Only move if we're not currently scaling
                            if (!scaleGestureDetector.isInProgress) {
                                val dx = x - lastTouchX
                                val dy = y - lastTouchY

                                // Apply translation with boundaries
                                // When zoomed out, invert the pan direction
                                val panMultiplier = if (scaleFactor < 1.0f) -0.5f else 1.0f
                                translateX += dx * panMultiplier
                                translateY += dy * panMultiplier
                                applyTransformation()

                                lastTouchX = x
                                lastTouchY = y
                            }
                        }
                        return true
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    activePtrId = MotionEvent.INVALID_POINTER_ID
                    parent.requestDisallowInterceptTouchEvent(false)

                    // Calculate velocity for potential fling
                    velocityTracker?.computeCurrentVelocity(1000)

                    // Snap back to boundaries if needed
                    constrainTranslation()

                    // Apply final transformation
                    applyTransformation()

                    // Clean up velocity tracker
                    velocityTracker?.recycle()
                    velocityTracker = null

                    return true
                }

                MotionEvent.ACTION_POINTER_UP -> {
                    val pointerIndex = event.actionIndex
                    val pointerId = event.getPointerId(pointerIndex)

                    if (pointerId == activePtrId) {
                        // Choose a new active pointer
                        val newPointerIndex = if (pointerIndex == 0) 1 else 0
                        lastTouchX = event.getX(newPointerIndex)
                        lastTouchY = event.getY(newPointerIndex)
                        activePtrId = event.getPointerId(newPointerIndex)
                    }
                    return true
                }
            }

            return super.onTouchEvent(event)
        }

        private fun constrainTranslation() {
            // Different constraints based on zoom level
            if (scaleFactor > 1.0f) {
                // When zoomed in, limit panning to keep content visible
                val boundX = width * (scaleFactor - 1) / 2
                val boundY = height * (scaleFactor - 1) / 2
                translateX = translateX.coerceIn(-boundX, boundX)
                translateY = translateY.coerceIn(-boundY, boundY)
            } else if (scaleFactor < 1.0f) {
                // When zoomed out, limit how far the content can shrink away
                val maxTranslate = (1.0f - scaleFactor) * width / 4
                translateX = translateX.coerceIn(-maxTranslate, maxTranslate)
                translateY = translateY.coerceIn(-maxTranslate, maxTranslate)
            } else {
                // At 1.0 scale, reset translation
                translateX = 0f
                translateY = 0f
            }
        }

        private fun applyTransformation() {
            // Apply constraints first
            constrainTranslation()

            for (i in 0 until childCount) {
                val child = getChildAt(i)
                // Set pivot point to center
                child.pivotX = width / 2f
                child.pivotY = height / 2f
                // Apply scale
                child.scaleX = scaleFactor
                child.scaleY = scaleFactor
                // Apply translation
                child.translationX = translateX
                child.translationY = translateY
            }

            // Force a redraw
            invalidate()
        }

        private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                // Save focus point for scaling
                focusX = detector.focusX
                focusY = detector.focusY
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                // Calculate new scale factor
                val prevScale = scaleFactor
                scaleFactor *= detector.scaleFactor

                // Constrain scale factor with smoother limits
                scaleFactor = scaleFactor.coerceIn(minZoom, maxZoom)

                // Adjust translation to keep focus point fixed during zoom
                if (prevScale != scaleFactor) {
                    val focusShiftX = (focusX - width / 2) * (1 - scaleFactor / prevScale)
                    val focusShiftY = (focusY - height / 2) * (1 - scaleFactor / prevScale)
                    translateX += focusShiftX
                    translateY += focusShiftY
                }

                applyTransformation()
                return true
            }
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }

        // Call this method when the content of the frame layout changes
        fun resetZoom() {
            animateToScale(defaultZoom)
        }

        // Method to programmatically zoom to a specific level
        fun zoomTo(scale: Float) {
            animateToScale(scale.coerceIn(minZoom, maxZoom))
        }

        // Get current zoom level - useful for showing zoom indicator
        fun getCurrentZoom(): Float {
            return scaleFactor
        }
    }