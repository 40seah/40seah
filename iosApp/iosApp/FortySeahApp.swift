import Shared
import SwiftUI

/// Thin SwiftUI shell: everything on screen comes from the shared Compose code in the `ui` module.
@main
struct FortySeahApp: App {
    init() {
        MainViewControllerKt.startApp(aesGcm: CryptoKitAesGcm())
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
