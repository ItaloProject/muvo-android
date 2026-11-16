import SwiftUI
import Shared

@main
struct MuvoApp: App {
    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea()
                .background(Color(red: 0.05, green: 0.05, blue: 0.05))
        }
    }
}

/// Mostra a tela do Compose Multiplatform (módulo Kotlin `shared`) dentro do SwiftUI.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
