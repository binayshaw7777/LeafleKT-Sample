import SwiftUI

// iOS home screen — pick between CMP sample and native Swift sample
struct iOSHomeView: View {
    @State private var showCmp = false
    @State private var showNative = false

    private var apiKey: String {
        Bundle.main.infoDictionary?["OLA_MAPS_API_KEY"] as? String ?? ""
    }

    var body: some View {
        if showCmp {
            ComposeView(olaMapsKey: apiKey).ignoresSafeArea()
                .overlay(alignment: .topLeading) {
                    Button(action: { showCmp = false }) {
                        Image(systemName: "arrow.left")
                            .padding(10)
                            .background(.ultraThinMaterial, in: Circle())
                    }
                    .padding(.top, 56)
                    .padding(.leading, 12)
                }
        } else if showNative {
            NativeMapView(isShowing: $showNative, olaMapsKey: apiKey)
        } else {
            homeContent
        }
    }

    private var homeContent: some View {
        VStack(spacing: 32) {
            Spacer()

            VStack(spacing: 8) {
                Text("LeafleKT Sample")
                    .font(.largeTitle.bold())
                Text("Choose a sample to run")
                    .font(.body)
                    .foregroundStyle(.secondary)
            }

            VStack(spacing: 16) {
                Button(action: { showCmp = true }) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("CMP Sample")
                            .font(.headline)
                        Text("Shared Compose UI · Android + iOS · leaflekt-compose")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding()
                    .background(Color.accentColor, in: RoundedRectangle(cornerRadius: 12))
                    .foregroundStyle(.white)
                }

                Button(action: { showNative = true }) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("Native Swift Sample")
                            .font(.headline)
                        Text("iOS-only Swift UI · LeaflektMap SPM")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding()
                    .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))
                    .foregroundStyle(.primary)
                    .overlay(
                        RoundedRectangle(cornerRadius: 12)
                            .stroke(Color.accentColor, lineWidth: 1)
                    )
                }
            }
            .padding(.horizontal, 24)

            Spacer()
        }
    }
}
