// AI assistance was used for implementation support.
// The system camera and photo picker.
package com.swent.roamigo.device

import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.writeToFile
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIImage
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Whether the user already allowed the camera. */
internal fun hasCameraPermission(): Boolean =
    AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) ==
        AVAuthorizationStatusAuthorized

/** Asks for the camera. iOS only asks once; later calls return the standing answer at once. */
internal suspend fun requestCameraPermission(): Boolean =
    suspendCancellableCoroutine { answer ->
      AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
        dispatch_async(dispatch_get_main_queue()) { answer.resume(granted) }
      }
    }

// UIKit holds these delegates weakly, so the one in use is kept here.
private var activeDelegate: NSObject? = null

/**
 * Shows the system camera and hands the picture to [onTaken], or null when the user takes none.
 *
 * @return false when this device has no camera, as on the simulator.
 */
internal fun openCamera(onTaken: (UIImage?) -> Unit): Boolean {
  val source = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
  val presenter = topViewController()
  if (presenter == null || !UIImagePickerController.isSourceTypeAvailable(source)) return false
  val delegate = CameraDelegate(onTaken)
  activeDelegate = delegate
  val camera = UIImagePickerController()
  camera.sourceType = source
  camera.delegate = delegate
  presenter.presentViewController(camera, animated = true, completion = null)
  return true
}

private class CameraDelegate(private val onTaken: (UIImage?) -> Unit) :
    NSObject(),
    UIImagePickerControllerDelegateProtocol,
    UINavigationControllerDelegateProtocol {
  override fun imagePickerController(
      picker: UIImagePickerController,
      didFinishPickingMediaWithInfo: Map<Any?, *>,
  ) {
    picker.dismissViewControllerAnimated(true, null)
    onTaken(didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage)
  }

  override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
    picker.dismissViewControllerAnimated(true, null)
    onTaken(null)
  }
}

/**
 * Shows the system photo picker, which needs no permission, and hands [onPicked] a temporary file
 * holding the chosen picture. It is not called when the user picks nothing.
 */
internal fun openPhotoPicker(onPicked: (path: String) -> Unit) {
  val presenter = topViewController() ?: return
  val configuration = PHPickerConfiguration()
  configuration.filter = PHPickerFilter.imagesFilter
  configuration.selectionLimit = 1
  val delegate = PickerDelegate(onPicked)
  activeDelegate = delegate
  val picker = PHPickerViewController(configuration = configuration)
  picker.delegate = delegate
  presenter.presentViewController(picker, animated = true, completion = null)
}

private class PickerDelegate(private val onPicked: (String) -> Unit) :
    NSObject(), PHPickerViewControllerDelegateProtocol {
  override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
    picker.dismissViewControllerAnimated(true, null)
    val result = didFinishPicking.firstOrNull() as? PHPickerResult ?: return
    result.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { data, _ ->
      val path = NSTemporaryDirectory() + "pick-" + NSUUID().UUIDString
      // A picture that could not be read leaves no file, so importing it reports the failure.
      data?.writeToFile(path, atomically = true)
      dispatch_async(dispatch_get_main_queue()) { onPicked(path) }
    }
  }
}
