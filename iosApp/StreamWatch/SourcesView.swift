import SwiftUI

/// "Quellen" like in the Android app: the portals with an on/off switch, add by hand (address and
/// MAC) or from a backup, remove by swiping.
struct SourcesView: View {
    @ObservedObject var store: Store
    @Environment(\.dismiss) private var dismiss
    @State private var address = ""
    @State private var mac = ""
    @State private var message: String?
    @State private var importing = false

    var body: some View {
        NavigationStack {
            Form {
                Section("Portale") {
                    if store.portals.isEmpty { Text("Noch keine Portale.").foregroundStyle(.secondary) }
                    ForEach(store.portals) { portal in
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(portal.label)
                                Text(portal.mac).font(.caption.monospaced()).foregroundStyle(.secondary)
                            }
                            Spacer()
                            if portal.id == store.selectedPortalId {
                                Image(systemName: "checkmark").foregroundStyle(.tint)
                            }
                            Toggle("", isOn: Binding(get: { portal.enabled }, set: { store.setEnabled(portal, $0) }))
                                .labelsHidden()
                        }
                        .contentShape(Rectangle())
                        .onTapGesture { store.select(portal) }
                    }
                    .onDelete { offsets in offsets.map { store.portals[$0] }.forEach(store.removePortal) }
                }
                Section {
                    TextField("Portaladresse, z. B. http://portal.example:8080/c/", text: $address)
                        .keyboardType(.URL).textInputAutocapitalization(.never).autocorrectionDisabled()
                    TextField("MAC-Adresse, z. B. 00:1A:79:12:34:56", text: $mac)
                        .textInputAutocapitalization(.characters).autocorrectionDisabled().font(.system(.body, design: .monospaced))
                    Button("Portal hinzufügen") {
                        do {
                            try store.addPortal(address: address, mac: mac)
                            address = ""
                            mac = ""
                            message = "Portal hinzugefügt."
                        } catch {
                            message = error.localizedDescription
                        }
                    }
                    .disabled(address.isEmpty || mac.isEmpty)
                } header: { Text("Portal hinzufügen") } footer: {
                    Text("Tippe auf ein Portal, um es für Live-TV zu wählen. Zum Löschen nach links wischen.")
                }
                Section {
                    Button { importing = true } label: { Label("Sicherung der Android-App importieren", systemImage: "square.and.arrow.down") }
                }
            }
            .navigationTitle("Quellen")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Fertig") { dismiss() } } }
            .alert("Quellen", isPresented: Binding(get: { message != nil }, set: { if !$0 { message = nil } })) {
                Button("OK", role: .cancel) {}
            } message: { Text(message ?? "") }
        }
        .modifier(BackupImporter(store: store, isPresented: $importing))
    }
}
