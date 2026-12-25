// AI assistance was used for implementation support.
import Shared
import SwiftUI

/// Hosts the Compose screen from the shared Kotlin module.
struct ContentView: View {
    var body: some View {
        ComposeScreen().ignoresSafeArea()
    }
}

private struct ComposeScreen: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

#Preview {
    ContentView()
}
