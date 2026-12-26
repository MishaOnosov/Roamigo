//
//  iosAppApp.swift
//  iosApp
//
//  Created by Mikhail on 25.12.2026.
//

import Shared
import SwiftUI

@main
struct iosAppApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in MainViewControllerKt.openLink(url: url.absoluteString) }
        }
    }
}
