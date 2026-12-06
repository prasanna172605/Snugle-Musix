package com.snuggle.android.ui.snuggle.utils

import com.snuggle.android.ui.snuggle.compat.NavController
import com.snuggle.android.ui.snuggle.compat.Screens

fun NavController.backToMain() {
  val mainRoutes = Screens.MainScreens.map { it.route }

  while (
    previousBackStackEntry != null && currentBackStackEntry?.destination?.route !in mainRoutes
  ) {
    popBackStack()
  }
}
