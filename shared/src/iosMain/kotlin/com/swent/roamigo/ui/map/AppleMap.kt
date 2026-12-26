// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlin.math.ln
import kotlin.math.pow
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectZero
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.Foundation.NSSelectorFromString
import platform.MapKit.MKAnnotationProtocol
import platform.MapKit.MKAnnotationView
import platform.MapKit.MKCoordinateRegionMake
import platform.MapKit.MKCoordinateSpanMake
import platform.MapKit.MKFeatureDisplayPriorityRequired
import platform.MapKit.MKFeatureVisibility
import platform.MapKit.MKMapPointForCoordinate
import platform.MapKit.MKMapRectMake
import platform.MapKit.MKMapView
import platform.MapKit.MKMapViewDelegateProtocol
import platform.MapKit.MKMarkerAnnotationView
import platform.MapKit.MKPointAnnotation
import platform.UIKit.UIColor
import platform.UIKit.UIEdgeInsetsMake
import platform.UIKit.UIGestureRecognizer
import platform.UIKit.UIGestureRecognizerDelegateProtocol
import platform.UIKit.UIGestureRecognizerStateBegan
import platform.UIKit.UILongPressGestureRecognizer
import platform.UIKit.UIPanGestureRecognizer
import platform.UIKit.UIPinchGestureRecognizer
import platform.UIKit.UITapGestureRecognizer
import platform.UIKit.UIView
import platform.darwin.NSObject

/** One pin of an [AppleMap]. [title] is read out by VoiceOver, and written under it if asked. */
internal data class MapPin(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val color: Color,
    val glyph: String? = null,
    val glyphColor: Color = Color.White,
    val showsTitle: Boolean = true,
)

/**
 * Where the camera of an [AppleMap] goes. It moves when the value changes; raise [request] to move
 * it again to the same place. The insets are the points covered at the top and bottom of the map.
 */
internal data class MapCamera(
    val viewport: TripMapViewport,
    val maxZoom: Double,
    val topInset: Double = 0.0,
    val bottomInset: Double = 0.0,
    val request: Int = 0,
)

/** What an [AppleMap] reports back. */
internal class MapEvents(
    val onPinClick: (String) -> Unit = {},
    val onTap: () -> Unit = {},
    val onLongPress: ((latitude: Double, longitude: Double) -> Unit)? = null,
    val onUserGesture: () -> Unit = {},
    /** The zoom level, on the scale of Mapbox, after the camera moved. */
    val onZoom: (Double) -> Unit = {},
)

/**
 * Apple's map with [pins].
 *
 * @param topPadding points at the top covered by other content, so the compass stays visible.
 * @param camera where to look, or null to leave the camera where the user put it.
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun AppleMap(
    pins: List<MapPin>,
    camera: MapCamera?,
    events: MapEvents,
    modifier: Modifier = Modifier,
    showsUserLocation: Boolean = false,
    topPadding: Double = 0.0,
) {
  val controller = remember { MapController() }
  UIKitView(
      factory = { controller.map },
      modifier = modifier,
      update = { map ->
        controller.events = events
        map.layoutMargins = UIEdgeInsetsMake(topPadding, MARGIN, MARGIN, MARGIN)
        map.showsUserLocation = showsUserLocation
        controller.show(pins)
        controller.moveTo(camera)
      },
      // The map takes its gestures at once instead of after Compose has ruled out a scroll.
      properties =
          UIKitInteropProperties(
              interactionMode = UIKitInteropInteractionMode.NonCooperative,
              isNativeAccessibilityEnabled = true,
          ),
  )
}

private const val MARGIN = 8.0

/** The width of the world, in MapKit's own units. */
private const val WORLD_UNITS = 268_435_456.0

/** Mapbox's zoom 0 shows the world 512 points wide. */
private const val TILE_SIZE = 512.0

private const val PIN_VIEW = "pin"

/** Points kept free around fitted places, so their pins are not cut off. */
private const val PIN_ROOM = 48.0

private class PinAnnotation(val pin: MapPin) : MKPointAnnotation()

/** A map view that tells when it first has a size, which fitting the camera needs. */
@OptIn(ExperimentalForeignApi::class)
private class SizedMapView : MKMapView(frame = CGRectZero.readValue()) {
  var onLayout: () -> Unit = {}

  override fun layoutSubviews() {
    super.layoutSubviews()
    onLayout()
  }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class MapController :
    NSObject(), MKMapViewDelegateProtocol, UIGestureRecognizerDelegateProtocol {
  private val view = SizedMapView()
  val map: MKMapView
    get() = view

  var events = MapEvents()
  private var shown = emptyMap<String, PinAnnotation>()
  private var target: MapCamera? = null
  private var moved: MapCamera? = null
  private var placed = false

  init {
    view.delegate = this
    view.onLayout = ::applyCamera
    listOf(
            UITapGestureRecognizer(this, NSSelectorFromString("onTap:")),
            UILongPressGestureRecognizer(this, NSSelectorFromString("onLongPress:")),
            UIPanGestureRecognizer(this, NSSelectorFromString("onMove:")),
            UIPinchGestureRecognizer(this, NSSelectorFromString("onMove:")),
        )
        .forEach {
          it.delegate = this
          it.cancelsTouchesInView = false
          view.addGestureRecognizer(it)
        }
  }

  fun show(pins: List<MapPin>) {
    val wanted = pins.associateBy { it.id }
    val gone = shown.filter { (id, annotation) -> wanted[id] != annotation.pin }
    gone.values.forEach { view.removeAnnotation(it) }
    val kept = shown - gone.keys
    val added =
        wanted
            .filterKeys { it !in kept }
            .mapValues { (_, pin) ->
              PinAnnotation(pin).apply {
                setCoordinate(CLLocationCoordinate2DMake(pin.latitude, pin.longitude))
                setTitle(pin.title)
              }
            }
    added.values.forEach { view.addAnnotation(it) }
    shown = kept + added
  }

  fun moveTo(camera: MapCamera?) {
    // While the camera is the user's, the last target is forgotten, so going back to it moves
    // again.
    if (camera == null) moved = null
    target = camera
    applyCamera()
  }

  private fun applyCamera() {
    val camera = target ?: return
    if (camera == moved) return
    val width = view.bounds.useContents { size.width }
    val height = view.bounds.useContents { size.height }
    if (width <= 0.0 || height <= 0.0) return
    moved = camera
    // The first placement is immediate, so the map does not fly in from the whole world.
    val animated = placed
    when (val viewport = camera.viewport) {
      TripMapViewport.None -> return
      is TripMapViewport.Centered -> {
        val span = 360.0 * width / (TILE_SIZE * 2.0.pow(camera.maxZoom))
        view.setRegion(
            MKCoordinateRegionMake(
                CLLocationCoordinate2DMake(viewport.latitude, viewport.longitude),
                MKCoordinateSpanMake(span * height / width, span),
            ),
            animated,
        )
      }
      is TripMapViewport.FitAll -> fit(viewport.coordinates, camera, width, height, animated)
    }
    placed = true
  }

  private fun fit(
      coordinates: List<MapCoordinate>,
      camera: MapCamera,
      width: Double,
      height: Double,
      animated: Boolean,
  ) {
    val points = coordinates.map {
      MKMapPointForCoordinate(CLLocationCoordinate2DMake(it.latitude, it.longitude)).useContents {
        x to y
      }
    }
    // Places either side of the date line are close, not a whole world apart.
    val wraps = points.maxOf { it.first } - points.minOf { it.first } > WORLD_UNITS / 2
    val xs = points.map { (x, _) -> if (wraps && x < WORLD_UNITS / 2) x + WORLD_UNITS else x }
    val ys = points.map { it.second }
    val perPoint = WORLD_UNITS / (TILE_SIZE * 2.0.pow(camera.maxZoom))
    val rectWidth = maxOf(xs.max() - xs.min(), (width - 2 * PIN_ROOM) * perPoint)
    val rectHeight = maxOf(ys.max() - ys.min(), (height / 4) * perPoint)
    view.setVisibleMapRect(
        MKMapRectMake(
            (xs.min() + xs.max() - rectWidth) / 2,
            (ys.min() + ys.max() - rectHeight) / 2,
            rectWidth,
            rectHeight,
        ),
        UIEdgeInsetsMake(
            camera.topInset + PIN_ROOM,
            PIN_ROOM,
            camera.bottomInset + PIN_ROOM,
            PIN_ROOM,
        ),
        animated,
    )
  }

  override fun mapView(
      mapView: MKMapView,
      viewForAnnotation: MKAnnotationProtocol,
  ): MKAnnotationView? {
    // The user's own position keeps MapKit's blue dot.
    val annotation = viewForAnnotation as? PinAnnotation ?: return null
    val marker =
        mapView.dequeueReusableAnnotationViewWithIdentifier(PIN_VIEW) as? MKMarkerAnnotationView
            ?: MKMarkerAnnotationView(annotation = annotation, reuseIdentifier = PIN_VIEW)
    marker.annotation = annotation
    marker.markerTintColor = annotation.pin.color.toUIColor()
    marker.glyphTintColor = annotation.pin.glyphColor.toUIColor()
    marker.glyphText = annotation.pin.glyph
    marker.titleVisibility =
        if (annotation.pin.showsTitle) MKFeatureVisibility.MKFeatureVisibilityAdaptive
        else MKFeatureVisibility.MKFeatureVisibilityHidden
    // MapKit would otherwise hide pins that are close together.
    marker.displayPriority = MKFeatureDisplayPriorityRequired
    marker.canShowCallout = false
    return marker
  }

  override fun mapView(mapView: MKMapView, didSelectAnnotationView: MKAnnotationView) {
    val annotation = didSelectAnnotationView.annotation as? PinAnnotation ?: return
    // Left selected, the pin would not report the next tap.
    mapView.deselectAnnotation(annotation, animated = false)
    events.onPinClick(annotation.pin.id)
  }

  override fun mapView(mapView: MKMapView, regionDidChangeAnimated: Boolean) {
    val width = mapView.bounds.useContents { size.width }
    val span = mapView.region.useContents { span.longitudeDelta }
    if (width > 0.0 && span > 0.0) events.onZoom(ln(360.0 * width / (TILE_SIZE * span)) / ln(2.0))
  }

  @ObjCAction
  fun onTap(recognizer: UIGestureRecognizer) {
    if (!recognizer.isOnPin()) events.onTap()
  }

  @ObjCAction
  fun onLongPress(recognizer: UIGestureRecognizer) {
    val onLongPress = events.onLongPress ?: return
    if (recognizer.state != UIGestureRecognizerStateBegan) return
    view.convertPoint(recognizer.locationInView(view), toCoordinateFromView = view).useContents {
      onLongPress(latitude, longitude)
    }
  }

  @ObjCAction
  fun onMove(recognizer: UIGestureRecognizer) {
    if (recognizer.state == UIGestureRecognizerStateBegan) events.onUserGesture()
  }

  private fun UIGestureRecognizer.isOnPin(): Boolean {
    var touched: UIView? = this@MapController.view.hitTest(locationInView(view), withEvent = null)
    while (touched != null) {
      if (touched is MKAnnotationView) return true
      touched = touched.superview
    }
    return false
  }

  // The map's own gestures must keep working next to these.
  override fun gestureRecognizer(
      gestureRecognizer: UIGestureRecognizer,
      shouldRecognizeSimultaneouslyWithGestureRecognizer: UIGestureRecognizer,
  ): Boolean = true
}

private fun Color.toUIColor(): UIColor =
    UIColor(
        red = red.toDouble(),
        green = green.toDouble(),
        blue = blue.toDouble(),
        alpha = alpha.toDouble(),
    )
