import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    let olaMapsKey: String

    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController(olaMapsKey: olaMapsKey)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        let apiKey = Bundle.main.infoDictionary?["OLA_MAPS_API_KEY"] as? String ?? ""
        ComposeView(olaMapsKey: apiKey)
            .ignoresSafeArea()
    }
}
