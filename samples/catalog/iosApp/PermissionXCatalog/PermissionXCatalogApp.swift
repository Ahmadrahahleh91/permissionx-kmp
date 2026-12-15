import SwiftUI
import PermissionXCatalogShared

@main
struct PermissionXCatalogApp: App {
    var body: some Scene {
        WindowGroup {
            PermissionXCatalogContent()
                .ignoresSafeArea(.keyboard, edges: .bottom)
        }
    }
}

struct PermissionXCatalogContent: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        CatalogBridgeKt.createPermissionXCatalogViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
