// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The Material icons of the trip screens, with the path data of `material-icons-extended`, which
 * only the Android app depends on.
 */
object TripIcons {
  val AutoMirroredFilledArrowBack: ImageVector by lazy {
    icon(
        "AutoMirroredFilledArrowBack",
        autoMirror = true,
        path = "M20 11H7.83l5.59 -5.59L12 4l-8 8l8 8l1.41 -1.41L7.83 13H20v-2z",
    )
  }

  val AutoMirroredFilledKeyboardArrowRight: ImageVector by lazy {
    icon(
        "AutoMirroredFilledKeyboardArrowRight",
        autoMirror = true,
        path = "M8.59 16.59L13.17 12L8.59 7.41L10 6l6 6l-6 6l-1.41 -1.41z",
    )
  }

  val AutoMirroredOutlinedArrowBack: ImageVector by lazy {
    icon(
        "AutoMirroredOutlinedArrowBack",
        autoMirror = true,
        path = "M20 11H7.83l5.59 -5.59L12 4l-8 8l8 8l1.41 -1.41L7.83 13H20v-2z",
    )
  }

  val AutoMirroredOutlinedArrowForward: ImageVector by lazy {
    icon(
        "AutoMirroredOutlinedArrowForward",
        autoMirror = true,
        path = "M12 4l-1.41 1.41L16.17 11H4v2h12.17l-5.58 5.59L12 20l8 -8l-8 -8z",
    )
  }

  val AutoMirroredOutlinedHelpOutline: ImageVector by lazy {
    icon(
        "AutoMirroredOutlinedHelpOutline",
        autoMirror = true,
        path =
            "M11 18h2v-2h-2v2zM12 2C6.48 2 2 6.48 2 12s4.48 10 10 10s10 -4.48 10 -10S17.52 2 12 2zM12 20c-4.41 0 -8 -3.59 -8 -8s3.59 -8 8 -8s8 3.59 8 8s-3.59 8 -8 8zM12 6c-2.21 0 -4 1.79 -4 4h2c0 -1.1 0.9 -2 2 -2s2 0.9 2 2c0 2 -3 1.75 -3 5h2c0 -2.25 3 -2.5 3 -5c0 -2.21 -1.79 -4 -4 -4z",
    )
  }

  val AutoMirroredOutlinedKeyboardArrowLeft: ImageVector by lazy {
    icon(
        "AutoMirroredOutlinedKeyboardArrowLeft",
        autoMirror = true,
        path = "M15.41 16.59L10.83 12l4.58 -4.59L14 6l-6 6l6 6l1.41 -1.41z",
    )
  }

  val FilledAdd: ImageVector by lazy {
    icon("FilledAdd", path = "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
  }

  val FilledCheck: ImageVector by lazy {
    icon("FilledCheck", path = "M9 16.17L4.83 12l-1.42 1.41L9 19L21 7l-1.41 -1.41z")
  }

  val FilledClose: ImageVector by lazy {
    icon(
        "FilledClose",
        path =
            "M19 6.41L17.59 5L12 10.59L6.41 5L5 6.41L10.59 12L5 17.59L6.41 19L12 13.41L17.59 19L19 17.59L13.41 12z",
    )
  }

  val FilledDateRange: ImageVector by lazy {
    icon(
        "FilledDateRange",
        path =
            "M9 11L7 11v2h2v-2zM13 11h-2v2h2v-2zM17 11h-2v2h2v-2zM19 4h-1L18 2h-2v2L8 4L8 2L6 2v2L5 4c-1.11 0 -1.99 0.9 -1.99 2L3 20c0 1.1 0.89 2 2 2h14c1.1 0 2 -0.9 2 -2L21 6c0 -1.1 -0.9 -2 -2 -2zM19 20L5 20L5 9h14v11z",
    )
  }

  val FilledLock: ImageVector by lazy {
    icon(
        "FilledLock",
        path =
            "M18 8h-1L17 6c0 -2.76 -2.24 -5 -5 -5S7 3.24 7 6v2L6 8c-1.1 0 -2 0.9 -2 2v10c0 1.1 0.9 2 2 2h12c1.1 0 2 -0.9 2 -2L20 10c0 -1.1 -0.9 -2 -2 -2zM12 17c-1.1 0 -2 -0.9 -2 -2s0.9 -2 2 -2s2 0.9 2 2s-0.9 2 -2 2zM15.1 8L8.9 8L8.9 6c0 -1.71 1.39 -3.1 3.1 -3.1c1.71 0 3.1 1.39 3.1 3.1v2z",
    )
  }

  val FilledMoreVert: ImageVector by lazy {
    icon(
        "FilledMoreVert",
        path =
            "M12 8c1.1 0 2 -0.9 2 -2s-0.9 -2 -2 -2s-2 0.9 -2 2s0.9 2 2 2zM12 10c-1.1 0 -2 0.9 -2 2s0.9 2 2 2s2 -0.9 2 -2s-0.9 -2 -2 -2zM12 16c-1.1 0 -2 0.9 -2 2s0.9 2 2 2s2 -0.9 2 -2s-0.9 -2 -2 -2z",
    )
  }

  val FilledWarning: ImageVector by lazy {
    icon("FilledWarning", path = "M1 21h22L12 2L1 21zM13 18h-2v-2h2v2zM13 14h-2v-4h2v4z")
  }

  val OutlinedAdd: ImageVector by lazy {
    icon("OutlinedAdd", path = "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
  }

  val OutlinedCalendarMonth: ImageVector by lazy {
    icon(
        "OutlinedCalendarMonth",
        path =
            "M19 4h-1V2h-2v2H8V2H6v2H5C3.89 4 3.01 4.9 3.01 6L3 20c0 1.1 0.89 2 2 2h14c1.1 0 2 -0.9 2 -2V6C21 4.9 20.1 4 19 4zM19 20H5V10h14V20zM19 8H5V6h14V8zM9 14H7v-2h2V14zM13 14h-2v-2h2V14zM17 14h-2v-2h2V14zM9 18H7v-2h2V18zM13 18h-2v-2h2V18zM17 18h-2v-2h2V18z",
    )
  }

  val OutlinedCalendarToday: ImageVector by lazy {
    icon(
        "OutlinedCalendarToday",
        path =
            "M20 3h-1L19 1h-2v2L7 3L7 1L5 1v2L4 3c-1.1 0 -2 0.9 -2 2v16c0 1.1 0.9 2 2 2h16c1.1 0 2 -0.9 2 -2L22 5c0 -1.1 -0.9 -2 -2 -2zM20 21L4 21L4 10h16v11zM20 8L4 8L4 5h16v3z",
    )
  }

  val OutlinedCheck: ImageVector by lazy {
    icon("OutlinedCheck", path = "M9 16.17L4.83 12l-1.42 1.41L9 19L21 7l-1.41 -1.41L9 16.17z")
  }

  val OutlinedCheckBox: ImageVector by lazy {
    icon(
        "OutlinedCheckBox",
        path =
            "M19 3L5 3c-1.1 0 -2 0.9 -2 2v14c0 1.1 0.9 2 2 2h14c1.1 0 2 -0.9 2 -2L21 5c0 -1.1 -0.9 -2 -2 -2zM19 19L5 19L5 5h14v14zM17.99 9l-1.41 -1.42l-6.59 6.59l-2.58 -2.57l-1.42 1.41l4 3.99z",
    )
  }

  val OutlinedClose: ImageVector by lazy {
    icon(
        "OutlinedClose",
        path =
            "M19 6.41L17.59 5L12 10.59L6.41 5L5 6.41L10.59 12L5 17.59L6.41 19L12 13.41L17.59 19L19 17.59L13.41 12L19 6.41z",
    )
  }

  val OutlinedEdit: ImageVector by lazy {
    icon(
        "OutlinedEdit",
        path =
            "M14.06 9.02l0.92 0.92L5.92 19L5 19v-0.92l9.06 -9.06M17.66 3c-0.25 0 -0.51 0.1 -0.7 0.29l-1.83 1.83l3.75 3.75l1.83 -1.83c0.39 -0.39 0.39 -1.02 0 -1.41l-2.34 -2.34c-0.2 -0.2 -0.45 -0.29 -0.71 -0.29zM14.06 6.19L3 17.25L3 21h3.75L17.81 9.94l-3.75 -3.75z",
    )
  }

  val OutlinedGroup: ImageVector by lazy {
    icon(
        "OutlinedGroup",
        path =
            "M9 13.75c-2.34 0 -7 1.17 -7 3.5L2 19h14v-1.75c0 -2.33 -4.66 -3.5 -7 -3.5zM4.34 17c0.84 -0.58 2.87 -1.25 4.66 -1.25s3.82 0.67 4.66 1.25L4.34 17zM9 12c1.93 0 3.5 -1.57 3.5 -3.5S10.93 5 9 5S5.5 6.57 5.5 8.5S7.07 12 9 12zM9 7c0.83 0 1.5 0.67 1.5 1.5S9.83 10 9 10s-1.5 -0.67 -1.5 -1.5S8.17 7 9 7zM16.04 13.81c1.16 0.84 1.96 1.96 1.96 3.44L18 19h4v-1.75c0 -2.02 -3.5 -3.17 -5.96 -3.44zM15 12c1.93 0 3.5 -1.57 3.5 -3.5S16.93 5 15 5c-0.54 0 -1.04 0.13 -1.5 0.35c0.63 0.89 1 1.98 1 3.15s-0.37 2.26 -1 3.15c0.46 0.22 0.96 0.35 1.5 0.35z",
    )
  }

  val OutlinedInfo: ImageVector by lazy {
    icon(
        "OutlinedInfo",
        path =
            "M11 7h2v2h-2zM11 11h2v6h-2zM12 2C6.48 2 2 6.48 2 12s4.48 10 10 10s10 -4.48 10 -10S17.52 2 12 2zM12 20c-4.41 0 -8 -3.59 -8 -8s3.59 -8 8 -8s8 3.59 8 8s-3.59 8 -8 8z",
    )
  }

  val OutlinedKeyboard: ImageVector by lazy {
    icon(
        "OutlinedKeyboard",
        path =
            "M20 7v10L4 17L4 7h16m0 -2L4 5c-1.1 0 -1.99 0.9 -1.99 2L2 17c0 1.1 0.9 2 2 2h16c1.1 0 2 -0.9 2 -2L22 7c0 -1.1 -0.9 -2 -2 -2zM11 8h2v2h-2zM11 11h2v2h-2zM8 8h2v2L8 10zM8 11h2v2L8 13zM5 11h2v2L5 13zM5 8h2v2L5 10zM8 14h8v2L8 16zM14 11h2v2h-2zM14 8h2v2h-2zM17 11h2v2h-2zM17 8h2v2h-2z",
    )
  }

  val OutlinedLocationOn: ImageVector by lazy {
    icon(
        "OutlinedLocationOn",
        path =
            "M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7 -7.75 7 -13c0 -3.87 -3.13 -7 -7 -7zM7 9c0 -2.76 2.24 -5 5 -5s5 2.24 5 5c0 2.88 -2.88 7.19 -5 9.88C9.92 16.21 7 11.85 7 9zM12 9m-2.5 0a2.5 2.5 0 1 1 5 0a2.5 2.5 0 1 1 -5 0",
    )
  }

  val OutlinedLock: ImageVector by lazy {
    icon(
        "OutlinedLock",
        path =
            "M18 8h-1L17 6c0 -2.76 -2.24 -5 -5 -5S7 3.24 7 6v2L6 8c-1.1 0 -2 0.9 -2 2v10c0 1.1 0.9 2 2 2h12c1.1 0 2 -0.9 2 -2L20 10c0 -1.1 -0.9 -2 -2 -2zM9 6c0 -1.66 1.34 -3 3 -3s3 1.34 3 3v2L9 8L9 6zM18 20L6 20L6 10h12v10zM12 17c1.1 0 2 -0.9 2 -2s-0.9 -2 -2 -2s-2 0.9 -2 2s0.9 2 2 2z",
    )
  }

  val OutlinedMap: ImageVector by lazy {
    icon(
        "OutlinedMap",
        path =
            "M20.5 3l-0.16 0.03L15 5.1L9 3L3.36 4.9c-0.21 0.07 -0.36 0.25 -0.36 0.48L3 20.5c0 0.28 0.22 0.5 0.5 0.5l0.16 -0.03L9 18.9l6 2.1l5.64 -1.9c0.21 -0.07 0.36 -0.25 0.36 -0.48L21 3.5c0 -0.28 -0.22 -0.5 -0.5 -0.5zM10 5.47l4 1.4v11.66l-4 -1.4L10 5.47zM5 6.46l3 -1.01v11.7l-3 1.16L5 6.46zM19 17.54l-3 1.01L16 6.86l3 -1.16v11.84z",
    )
  }

  val OutlinedPersonAdd: ImageVector by lazy {
    icon(
        "OutlinedPersonAdd",
        path =
            "M15 12c2.21 0 4 -1.79 4 -4s-1.79 -4 -4 -4s-4 1.79 -4 4s1.79 4 4 4zM15 6c1.1 0 2 0.9 2 2s-0.9 2 -2 2s-2 -0.9 -2 -2s0.9 -2 2 -2zM15 14c-2.67 0 -8 1.34 -8 4v2h16v-2c0 -2.66 -5.33 -4 -8 -4zM9 18c0.22 -0.72 3.31 -2 6 -2c2.7 0 5.8 1.29 6 2L9 18zM6 15v-3h3v-2L6 10L6 7L4 7v3L1 10v2h3v3z",
    )
  }

  val OutlinedPhotoCamera: ImageVector by lazy {
    icon(
        "OutlinedPhotoCamera",
        path =
            "M14.12 4l1.83 2L20 6v12L4 18L4 6h4.05l1.83 -2h4.24M15 2L9 2L7.17 4L4 4c-1.1 0 -2 0.9 -2 2v12c0 1.1 0.9 2 2 2h16c1.1 0 2 -0.9 2 -2L22 6c0 -1.1 -0.9 -2 -2 -2h-3.17L15 2zM12 9c1.65 0 3 1.35 3 3s-1.35 3 -3 3s-3 -1.35 -3 -3s1.35 -3 3 -3m0 -2c-2.76 0 -5 2.24 -5 5s2.24 5 5 5s5 -2.24 5 -5s-2.24 -5 -5 -5z",
    )
  }

  val OutlinedPlace: ImageVector by lazy {
    icon(
        "OutlinedPlace",
        path =
            "M12 12c-1.1 0 -2 -0.9 -2 -2s0.9 -2 2 -2s2 0.9 2 2s-0.9 2 -2 2zM18 10.2C18 6.57 15.35 4 12 4s-6 2.57 -6 6.2c0 2.34 1.95 5.44 6 9.14c4.05 -3.7 6 -6.8 6 -9.14zM12 2c4.2 0 8 3.22 8 8.2c0 3.32 -2.67 7.25 -8 11.8c-5.33 -4.55 -8 -8.48 -8 -11.8C4 5.22 7.8 2 12 2z",
    )
  }

  val OutlinedPublic: ImageVector by lazy {
    icon(
        "OutlinedPublic",
        path =
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10s10 -4.48 10 -10S17.52 2 12 2zM4 12c0 -0.61 0.08 -1.21 0.21 -1.78L8.99 15v1c0 1.1 0.9 2 2 2v1.93C7.06 19.43 4 16.07 4 12zM17.89 17.4c-0.26 -0.81 -1 -1.4 -1.9 -1.4h-1v-3c0 -0.55 -0.45 -1 -1 -1h-6v-2h2c0.55 0 1 -0.45 1 -1L10.99 7h2c1.1 0 2 -0.9 2 -2v-0.41C17.92 5.77 20 8.65 20 12c0 2.08 -0.81 3.98 -2.11 5.4z",
    )
  }

  val OutlinedSchedule: ImageVector by lazy {
    icon(
        "OutlinedSchedule",
        path =
            "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0 -8 -3.58 -8 -8s3.58 -8 8 -8s8 3.58 8 8s-3.58 8 -8 8zM12.5 7L11 7v6l5.25 3.15l0.75 -1.23l-4.5 -2.67z",
    )
  }

  val OutlinedSearch: ImageVector by lazy {
    icon(
        "OutlinedSearch",
        path =
            "M15.5 14h-0.79l-0.28 -0.27C15.41 12.59 16 11.11 16 9.5C16 5.91 13.09 3 9.5 3S3 5.91 3 9.5S5.91 16 9.5 16c1.61 0 3.09 -0.59 4.23 -1.57l0.27 0.28v0.79l5 4.99L20.49 19l-4.99 -5zM9.5 14C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5S14 7.01 14 9.5S11.99 14 9.5 14z",
    )
  }

  val OutlinedShare: ImageVector by lazy {
    icon(
        "OutlinedShare",
        path =
            "M18 16.08c-0.76 0 -1.44 0.3 -1.96 0.77L8.91 12.7c0.05 -0.23 0.09 -0.46 0.09 -0.7s-0.04 -0.47 -0.09 -0.7l7.05 -4.11c0.54 0.5 1.25 0.81 2.04 0.81c1.66 0 3 -1.34 3 -3s-1.34 -3 -3 -3s-3 1.34 -3 3c0 0.24 0.04 0.47 0.09 0.7L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0 -3 1.34 -3 3s1.34 3 3 3c0.79 0 1.5 -0.31 2.04 -0.81l7.12 4.16c-0.05 0.21 -0.08 0.43 -0.08 0.65c0 1.61 1.31 2.92 2.92 2.92s2.92 -1.31 2.92 -2.92c0 -1.61 -1.31 -2.92 -2.92 -2.92zM18 4c0.55 0 1 0.45 1 1s-0.45 1 -1 1s-1 -0.45 -1 -1s0.45 -1 1 -1zM6 13c-0.55 0 -1 -0.45 -1 -1s0.45 -1 1 -1s1 0.45 1 1s-0.45 1 -1 1zM18 20.02c-0.55 0 -1 -0.45 -1 -1s0.45 -1 1 -1s1 0.45 1 1s-0.45 1 -1 1z",
    )
  }

  private fun icon(name: String, path: String, autoMirror: Boolean = false): ImageVector =
      ImageVector.Builder(
              name = name,
              defaultWidth = 24.dp,
              defaultHeight = 24.dp,
              viewportWidth = 24f,
              viewportHeight = 24f,
              autoMirror = autoMirror,
          )
          .apply {
            addPath(addPathNodes(path), PathFillType.NonZero, fill = SolidColor(Color.Black))
          }
          .build()
}
