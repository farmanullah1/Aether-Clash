package com.example.gl

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.os.Process
import android.util.Log

private const val TAG = "GlTextureThread"
private const val INITIAL_STARTUP_YIELD_MS = 120L
private const val WARMUP_STAGE_YIELD_MS = 12L
private const val TARGET_FRAME_MS = 16L

internal class GlTextureThread(
    private val callbacks: Callbacks
) : Thread("AetherGLThread") {

    internal interface Callbacks {
        fun onSurfaceCreated()
        fun onSurfaceChanged(width: Int, height: Int)
        /** Returns true while staged warm-up is still in progress. */
        fun onDrawFrame(): Boolean
        fun onRelease()
        fun onResetAfterContextLost()
    }

    @Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")
    private val lock = Object()

    private var started = false
    private var exited = false
    private var shouldExit = false
    private var paused = false
    private var renderActive = false

    private var surfaceTexture: SurfaceTexture? = null
    private var surfaceWidth = 0
    private var surfaceHeight = 0
    private var surfaceChanged = false
    private var sizeChanged = false
    private val pendingReleaseTextures = ArrayDeque<SurfaceTexture>()

    // EGL state owned strictly by this thread (nullable so construction is safe when EGL14 is uninitialized)
    private var eglDisplay: EGLDisplay? = null
    private var eglConfig: EGLConfig? = null
    private var eglContext: EGLContext? = null
    private var eglSurface: EGLSurface? = null
    private var rendererCreated = false
    private var didInitialYield = false

    private fun activeDisplay(): EGLDisplay? =
        eglDisplay?.takeIf { it != EGL14.EGL_NO_DISPLAY }

    private fun activeContext(): EGLContext? =
        eglContext?.takeIf { it != EGL14.EGL_NO_CONTEXT }

    private fun activeSurface(): EGLSurface? =
        eglSurface?.takeIf { it != EGL14.EGL_NO_SURFACE }

    fun onSurfaceAvailable(st: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            if (shouldExit || exited) return
            if (surfaceTexture !== st) {
                surfaceTexture = st
                surfaceChanged = true
            }
            surfaceWidth = width.coerceAtLeast(1)
            surfaceHeight = height.coerceAtLeast(1)
            sizeChanged = true
            if (!started && !exited) {
                started = true
                start()
            }
            lock.notifyAll()
        }
    }

    fun onSurfaceSizeChanged(width: Int, height: Int) {
        synchronized(lock) {
            val nextW = width.coerceAtLeast(1)
            val nextH = height.coerceAtLeast(1)
            if (surfaceWidth != nextW || surfaceHeight != nextH) {
                surfaceWidth = nextW
                surfaceHeight = nextH
                sizeChanged = true
                lock.notifyAll()
            }
        }
    }

    /**
     * Returns true if the caller (TextureView) should release [st] immediately; returns false
     * when this GL thread takes ownership so it can destroy the EGLSurface prior to releasing [st].
     */
    fun onSurfaceDestroyed(st: SurfaceTexture): Boolean {
        synchronized(lock) {
            if (surfaceTexture === st) {
                surfaceTexture = null
                surfaceChanged = true
            }
            if (!started || exited) {
                return true
            }
            pendingReleaseTextures.addLast(st)
            lock.notifyAll()
            return false
        }
    }

    fun onPause() {
        synchronized(lock) {
            if (paused) return
            paused = true
            lock.notifyAll()
        }
    }

    fun onResume() {
        synchronized(lock) {
            if (!paused) return
            paused = false
            lock.notifyAll()
        }
    }

    fun setRenderActive(active: Boolean) {
        synchronized(lock) {
            if (renderActive == active) return
            renderActive = active
            lock.notifyAll()
        }
    }

    fun requestExitAndRelease() {
        synchronized(lock) {
            if (shouldExit) return
            shouldExit = true
            lock.notifyAll()
        }
    }

    override fun run() {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY) }
        try {
            guardedRun()
        } catch (t: Throwable) {
            Log.e(TAG, "Unhandled error in GL render loop", t)
        } finally {
            shutdownEglAndRelease()
        }
    }

    private fun guardedRun() {
        val localRelease = ArrayList<SurfaceTexture>(2)
        while (true) {
            val exitNow: Boolean
            val st: SurfaceTexture?
            val width: Int
            val height: Int
            var surfChanged: Boolean
            var szChanged: Boolean
            val canDraw: Boolean
            localRelease.clear()

            synchronized(lock) {
                while (!shouldExit &&
                    pendingReleaseTextures.isEmpty() &&
                    !surfaceChanged &&
                    (paused || !renderActive || surfaceTexture == null)
                ) {
                    try {
                        lock.wait()
                    } catch (_: InterruptedException) {
                        if (shouldExit) break
                    }
                }
                exitNow = shouldExit
                st = surfaceTexture
                width = surfaceWidth
                height = surfaceHeight
                surfChanged = surfaceChanged
                surfaceChanged = false
                szChanged = sizeChanged
                canDraw = !paused && renderActive && st != null && width > 0 && height > 0
                while (pendingReleaseTextures.isNotEmpty()) {
                    localRelease.add(pendingReleaseTextures.removeFirst())
                }
            }

            if (exitNow) {
                releaseTextures(localRelease)
                return
            }

            if (surfChanged && activeSurface() != null) {
                // Keep eglContext alive across surface teardown to avoid re-compiling shaders.
                destroyEglSurface()
            }

            if (localRelease.isNotEmpty()) {
                releaseTextures(localRelease)
            }

            if (!canDraw || st == null) {
                continue
            }

            if (activeContext() == null) {
                if (!didInitialYield) {
                    didInitialYield = true
                    // Yield one frame before EGL context creation so HWUI completes initial SurfaceSyncGroup.
                    if (waitInterruptibly(INITIAL_STARTUP_YIELD_MS)) return
                    val stillCurrent = synchronized(lock) {
                        !shouldExit && surfaceTexture === st && !paused && renderActive
                    }
                    if (!stillCurrent) continue
                }
                if (!ensureEglContext()) {
                    Log.w(TAG, "Unable to create EGL ES 3.0 context; backing off")
                    if (waitInterruptibly(250L)) return
                    continue
                }
            }

            if (activeSurface() == null) {
                if (!createWindowSurfaceAndMakeCurrent(st)) {
                    if (waitInterruptibly(100L)) return
                    continue
                }
                if (!rendererCreated) {
                    callbacks.onSurfaceCreated()
                    rendererCreated = true
                }
                szChanged = true
            }

            if (szChanged) {
                callbacks.onSurfaceChanged(width, height)
                synchronized(lock) {
                    if (surfaceWidth == width && surfaceHeight == height) {
                        sizeChanged = false
                    }
                }
            }

            val display = activeDisplay() ?: continue
            val surface = activeSurface() ?: continue
            val frameStartNs = System.nanoTime()
            val warmingUp = callbacks.onDrawFrame()
            val swapped = EGL14.eglSwapBuffers(display, surface)
            if (!swapped) {
                when (val err = EGL14.eglGetError()) {
                    EGL14.EGL_SUCCESS -> Unit
                    EGL14.EGL_CONTEXT_LOST -> {
                        Log.w(TAG, "EGL context lost; resetting renderer state")
                        destroyEglSurface()
                        destroyEglContextOnly()
                        rendererCreated = false
                        callbacks.onResetAfterContextLost()
                        continue
                    }
                    EGL14.EGL_BAD_SURFACE, EGL14.EGL_BAD_NATIVE_WINDOW -> {
                        Log.w(TAG, "EGL surface invalidated (err=0x${Integer.toHexString(err)})")
                        destroyEglSurface()
                        continue
                    }
                    else -> {
                        Log.w(TAG, "eglSwapBuffers failed (err=0x${Integer.toHexString(err)})")
                    }
                }
            }

            val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
            val sleepMs = if (warmingUp) WARMUP_STAGE_YIELD_MS else (TARGET_FRAME_MS - elapsedMs)
            if (sleepMs > 0L) {
                synchronized(lock) {
                    if (!shouldExit &&
                        pendingReleaseTextures.isEmpty() &&
                        !surfaceChanged &&
                        !sizeChanged &&
                        !paused &&
                        renderActive
                    ) {
                        try {
                            lock.wait(sleepMs)
                        } catch (_: InterruptedException) {
                            if (shouldExit) return
                        }
                    }
                }
            }
        }
    }

    private fun waitInterruptibly(durationMs: Long): Boolean {
        synchronized(lock) {
            if (shouldExit) return true
            try {
                lock.wait(durationMs)
            } catch (_: InterruptedException) {
                // Re-check shouldExit below
            }
            return shouldExit
        }
    }

    private fun ensureEglContext(): Boolean {
        var display = activeDisplay()
        if (display == null) {
            val candidate = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (candidate == null || candidate == EGL14.EGL_NO_DISPLAY) return false
            val version = IntArray(2)
            if (!EGL14.eglInitialize(candidate, version, 0, version, 1)) {
                return false
            }
            eglDisplay = candidate
            display = candidate
        }

        val config = chooseEglConfig(display) ?: return false
        eglConfig = config

        val contextAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 3,
            EGL14.EGL_NONE
        )
        val context = EGL14.eglCreateContext(
            display,
            config,
            EGL14.EGL_NO_CONTEXT,
            contextAttribs,
            0
        )
        if (context == null || context == EGL14.EGL_NO_CONTEXT) {
            eglContext = null
            return false
        }
        eglContext = context
        return true
    }

    private fun chooseEglConfig(display: EGLDisplay): EGLConfig? {
        val renderableCandidates = intArrayOf(
            EGLExt.EGL_OPENGL_ES3_BIT_KHR,
            EGL14.EGL_OPENGL_ES2_BIT
        )
        val alphaCandidates = intArrayOf(8, 0)
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)

        for (renderable in renderableCandidates) {
            for (alphaSize in alphaCandidates) {
                val attribs = intArrayOf(
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, alphaSize,
                    EGL14.EGL_DEPTH_SIZE, 16,
                    EGL14.EGL_STENCIL_SIZE, 0,
                    EGL14.EGL_RENDERABLE_TYPE, renderable,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_NONE
                )
                if (EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, numConfigs, 0) &&
                    numConfigs[0] > 0 &&
                    configs[0] != null
                ) {
                    return configs[0]
                }
            }
        }
        return null
    }

    private fun createWindowSurfaceAndMakeCurrent(st: SurfaceTexture): Boolean {
        val display = activeDisplay() ?: return false
        val context = activeContext() ?: return false
        val config = eglConfig ?: return false
        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        val surface = try {
            EGL14.eglCreateWindowSurface(display, config, st, surfaceAttribs, 0)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "SurfaceTexture rejected by eglCreateWindowSurface", e)
            return false
        }
        if (surface == null || surface == EGL14.EGL_NO_SURFACE) {
            val err = EGL14.eglGetError()
            Log.w(TAG, "eglCreateWindowSurface failed (err=0x${Integer.toHexString(err)})")
            return false
        }
        if (!EGL14.eglMakeCurrent(display, surface, surface, context)) {
            val err = EGL14.eglGetError()
            EGL14.eglDestroySurface(display, surface)
            if (err == EGL14.EGL_CONTEXT_LOST) {
                destroyEglContextOnly()
                rendererCreated = false
                callbacks.onResetAfterContextLost()
            } else {
                Log.w(TAG, "eglMakeCurrent failed (err=0x${Integer.toHexString(err)})")
            }
            return false
        }
        eglSurface = surface
        // TextureView buffers are already composited on VSync by HWUI; explicit pacing avoids driver stalls.
        runCatching { EGL14.eglSwapInterval(display, 0) }
        return true
    }

    private fun destroyEglSurface() {
        val display = activeDisplay()
        val surface = activeSurface()
        if (display != null) {
            EGL14.eglMakeCurrent(
                display,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT
            )
            if (surface != null) {
                EGL14.eglDestroySurface(display, surface)
            }
        }
        eglSurface = null
    }

    private fun destroyEglContextOnly() {
        val display = activeDisplay()
        val context = activeContext()
        if (display != null && context != null) {
            EGL14.eglDestroyContext(display, context)
        }
        eglContext = null
    }

    private fun shutdownEglAndRelease() {
        val display = activeDisplay()
        val context = activeContext()
        val surface = activeSurface()
        val releasedViaGl = rendererCreated &&
            display != null &&
            context != null &&
            surface != null &&
            EGL14.eglMakeCurrent(display, surface, surface, context)

        if (releasedViaGl) {
            runCatching { callbacks.onRelease() }
        } else if (rendererCreated) {
            // Destroying the EGL context below reclaims GL objects without issuing glDelete* off-context.
            callbacks.onResetAfterContextLost()
        }
        rendererCreated = false

        destroyEglSurface()
        destroyEglContextOnly()
        if (display != null) {
            EGL14.eglTerminate(display)
            eglDisplay = null
        }
        eglConfig = null

        val remaining = ArrayList<SurfaceTexture>()
        synchronized(lock) {
            while (pendingReleaseTextures.isNotEmpty()) {
                remaining.add(pendingReleaseTextures.removeFirst())
            }
            exited = true
            lock.notifyAll()
        }
        releaseTextures(remaining)
    }

    private fun releaseTextures(textures: List<SurfaceTexture>) {
        for (st in textures) {
            runCatching { st.release() }
        }
    }
}
