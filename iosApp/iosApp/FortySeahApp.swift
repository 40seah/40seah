import SwiftUI

/// Thin SwiftUI shell: everything on screen comes from the shared Compose code in the `ui` module.
@main
struct FortySeahApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
