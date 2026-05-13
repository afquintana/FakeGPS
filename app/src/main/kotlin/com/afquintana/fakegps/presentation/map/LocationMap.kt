package com.afquintana.fakegps.presentation.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.afquintana.fakegps.R
import com.afquintana.fakegps.domain.model.FakeLocation
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LocationMap(
    selectedLocation: FakeLocation,
    onLocationSelected: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            NativeTileMapView(context).apply {
                setOnLocationSelectedListener(onLocationSelected)
                setLoadingText(context.getString(R.string.map_loading))
                setLocation(selectedLocation)
            }
        },
        update = { view ->
            view.setLocation(selectedLocation)
        },
    )
}

private class NativeTileMapView(context: Context) : View(context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val tileCache = mutableMapOf<TileKey, Bitmap>()
    private val loadingTiles = mutableSetOf<TileKey>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(17, 24, 39)
        textSize = 34f
        textAlign = Paint.Align.CENTER
    }
    private val attributionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(17, 24, 39)
        textSize = 22f
        textAlign = Paint.Align.RIGHT
    }
    private val buttonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(124, 58, 237)
        style = Paint.Style.FILL
    }
    private val markerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private var onLocationSelected: (Double, Double) -> Unit = { _, _ -> }
    private var centerLatitude = FakeLocation.Madrid.latitude
    private var centerLongitude = FakeLocation.Madrid.longitude
    private var zoom = DEFAULT_ZOOM
    private var loadingText = ""
    private var downX = 0f
    private var downY = 0f
    private var startCenterX = 0.0
    private var startCenterY = 0.0
    private var moved = false
    private val zoomInRect = RectF()
    private val zoomOutRect = RectF()

    fun setOnLocationSelectedListener(listener: (Double, Double) -> Unit) {
        onLocationSelected = listener
    }

    fun setLoadingText(value: String) {
        loadingText = value
    }

    fun setLocation(location: FakeLocation) {
        if (!location.isValid) return
        val changed = abs(centerLatitude - location.latitude) > COORDINATE_EPSILON ||
            abs(centerLongitude - location.longitude) > COORDINATE_EPSILON
        if (!changed) return

        centerLatitude = location.latitude.coerceInWebMercator()
        centerLongitude = location.longitude
        requestTiles()
        invalidate()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        updateZoomButtons()
        requestTiles()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(238, 242, 247))
        drawTiles(canvas)
        drawMarker(canvas)
        drawZoomButtons(canvas)
        drawAttribution(canvas)
        if (tileCache.isEmpty()) {
            canvas.drawText(loadingText, width / 2f, height / 2f + 72f, textPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (zoomInRect.contains(event.x, event.y)) {
                    changeZoom(1)
                    return true
                }
                if (zoomOutRect.contains(event.x, event.y)) {
                    changeZoom(-1)
                    return true
                }
                parent?.requestDisallowInterceptTouchEvent(true)
                downX = event.x
                downY = event.y
                startCenterX = longitudeToPixelX(centerLongitude)
                startCenterY = latitudeToPixelY(centerLatitude)
                moved = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                val dy = event.y - downY
                if (abs(dx) + abs(dy) > TOUCH_SLOP) {
                    moved = true
                }
                centerLongitude = pixelXToLongitude(startCenterX - dx)
                centerLatitude = pixelYToLatitude(startCenterY - dy).coerceInWebMercator()
                requestTiles()
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!moved) {
                    val tapped = screenPointToLocation(event.x, event.y)
                    centerLatitude = tapped.latitude
                    centerLongitude = tapped.longitude
                }
                onLocationSelected(centerLatitude, centerLongitude)
                requestTiles()
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        scope.cancel()
        super.onDetachedFromWindow()
    }

    private fun drawTiles(canvas: Canvas) {
        val centerX = longitudeToPixelX(centerLongitude)
        val centerY = latitudeToPixelY(centerLatitude)
        val tileCount = tileCount()
        val startTileX = floor((centerX - width / 2.0) / TILE_SIZE).toInt() - 1
        val endTileX = floor((centerX + width / 2.0) / TILE_SIZE).toInt() + 1
        val startTileY = max(0, floor((centerY - height / 2.0) / TILE_SIZE).toInt() - 1)
        val endTileY = min(tileCount - 1, floor((centerY + height / 2.0) / TILE_SIZE).toInt() + 1)

        for (x in startTileX..endTileX) {
            for (y in startTileY..endTileY) {
                val wrappedX = x.floorMod(tileCount)
                val key = TileKey(zoom, wrappedX, y)
                val left = (x * TILE_SIZE - centerX + width / 2.0).toFloat()
                val top = (y * TILE_SIZE - centerY + height / 2.0).toFloat()
                val bitmap = tileCache[key]
                if (bitmap == null) {
                    paint.color = Color.rgb(219, 227, 236)
                    canvas.drawRect(left, top, left + TILE_SIZE, top + TILE_SIZE, paint)
                } else {
                    canvas.drawBitmap(bitmap, left, top, null)
                }
            }
        }
    }

    private fun drawMarker(canvas: Canvas) {
        val markerPath = Path().apply {
            moveTo(width / 2f, height / 2f + 26f)
            cubicTo(width / 2f - 34f, height / 2f - 16f, width / 2f - 24f, height / 2f - 54f, width / 2f, height / 2f - 54f)
            cubicTo(width / 2f + 24f, height / 2f - 54f, width / 2f + 34f, height / 2f - 16f, width / 2f, height / 2f + 26f)
            close()
        }
        canvas.drawPath(markerPath, markerPaint)
        canvas.drawCircle(width / 2f, height / 2f - 24f, 11f, markerDotPaint)
    }

    private fun drawZoomButtons(canvas: Canvas) {
        canvas.drawRoundRect(zoomInRect, 14f, 14f, buttonPaint)
        canvas.drawRoundRect(zoomOutRect, 14f, 14f, buttonPaint)
        canvas.drawText("+", zoomInRect.centerX(), zoomInRect.centerY() + 12f, textPaint)
        canvas.drawText("-", zoomOutRect.centerX(), zoomOutRect.centerY() + 8f, textPaint)
    }

    private fun drawAttribution(canvas: Canvas) {
        canvas.drawText("© OpenStreetMap contributors", width - 12f, height - 12f, attributionPaint)
    }

    private fun updateZoomButtons() {
        val right = width - 18f
        zoomInRect.set(right - BUTTON_SIZE, 18f, right, 18f + BUTTON_SIZE)
        zoomOutRect.set(right - BUTTON_SIZE, 30f + BUTTON_SIZE, right, 30f + BUTTON_SIZE * 2)
    }

    private fun changeZoom(delta: Int) {
        zoom = (zoom + delta).coerceIn(MIN_ZOOM, MAX_ZOOM)
        requestTiles()
        invalidate()
    }

    private fun requestTiles() {
        if (width == 0 || height == 0) return

        val centerX = longitudeToPixelX(centerLongitude)
        val centerY = latitudeToPixelY(centerLatitude)
        val tileCount = tileCount()
        val startTileX = floor((centerX - width / 2.0) / TILE_SIZE).toInt() - 1
        val endTileX = floor((centerX + width / 2.0) / TILE_SIZE).toInt() + 1
        val startTileY = max(0, floor((centerY - height / 2.0) / TILE_SIZE).toInt() - 1)
        val endTileY = min(tileCount - 1, floor((centerY + height / 2.0) / TILE_SIZE).toInt() + 1)

        for (x in startTileX..endTileX) {
            for (y in startTileY..endTileY) {
                val key = TileKey(zoom, x.floorMod(tileCount), y)
                if (key !in tileCache && key !in loadingTiles) {
                    loadTile(key)
                }
            }
        }
    }

    private fun loadTile(key: TileKey) {
        loadingTiles += key
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching { downloadTile(key) }.getOrNull()
            }
            loadingTiles -= key
            if (bitmap != null) {
                tileCache[key] = bitmap
                trimCache()
                invalidate()
            }
        }
    }

    private fun downloadTile(key: TileKey): Bitmap {
        val connection = URL("https://tile.openstreetmap.org/${key.zoom}/${key.x}/${key.y}.png")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = TILE_TIMEOUT_MILLIS
        connection.readTimeout = TILE_TIMEOUT_MILLIS
        connection.setRequestProperty("User-Agent", "FakeGPS/1.0 Android")
        connection.inputStream.use { input ->
            return BitmapFactory.decodeStream(input)
        }
    }

    private fun trimCache() {
        if (tileCache.size <= MAX_CACHED_TILES) return
        val keysToRemove = tileCache.keys.take(tileCache.size - MAX_CACHED_TILES)
        keysToRemove.forEach { key -> tileCache.remove(key) }
    }

    private fun screenPointToLocation(x: Float, y: Float): FakeLocation {
        val centerX = longitudeToPixelX(centerLongitude)
        val centerY = latitudeToPixelY(centerLatitude)
        val pixelX = centerX + x - width / 2.0
        val pixelY = centerY + y - height / 2.0
        return FakeLocation(
            latitude = pixelYToLatitude(pixelY).coerceInWebMercator(),
            longitude = pixelXToLongitude(pixelX),
        )
    }

    private fun mapScale(): Double = TILE_SIZE * 2.0.pow(zoom)

    private fun tileCount(): Int = 1 shl zoom

    private fun longitudeToPixelX(longitude: Double): Double = (longitude + 180.0) / 360.0 * mapScale()

    private fun latitudeToPixelY(latitude: Double): Double {
        val sine = sin(latitude.coerceInWebMercator() * PI / 180.0)
        return (0.5 - ln((1.0 + sine) / (1.0 - sine)) / (4.0 * PI)) * mapScale()
    }

    private fun pixelXToLongitude(x: Double): Double = x / mapScale() * 360.0 - 180.0

    private fun pixelYToLatitude(y: Double): Double {
        val value = PI * (1.0 - 2.0 * y / mapScale())
        return atan(sinh(value)) * 180.0 / PI
    }

    private fun Double.coerceInWebMercator(): Double = coerceIn(MIN_WEB_MERCATOR_LATITUDE, MAX_WEB_MERCATOR_LATITUDE)

    private fun Int.floorMod(other: Int): Int = ((this % other) + other) % other

    private data class TileKey(
        val zoom: Int,
        val x: Int,
        val y: Int,
    )

    private companion object {
        const val TILE_SIZE = 256
        const val DEFAULT_ZOOM = 13
        const val MIN_ZOOM = 2
        const val MAX_ZOOM = 18
        const val BUTTON_SIZE = 56f
        const val TOUCH_SLOP = 8f
        const val TILE_TIMEOUT_MILLIS = 8_000
        const val MAX_CACHED_TILES = 180
        const val COORDINATE_EPSILON = 0.000001
        const val MIN_WEB_MERCATOR_LATITUDE = -85.05112878
        const val MAX_WEB_MERCATOR_LATITUDE = 85.05112878
    }
}
