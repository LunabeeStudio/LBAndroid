import UIKit
import SwiftUI
import iosDemo
import MonitoringCore
import MonitoringUi

typealias LBMonitoring = ExportedKotlinPackages.studio.lunabee.monitoring.core.LBMonitoring
typealias LBMonitoringMainController = ExportedKotlinPackages.studio.lunabee.monitoring.ui.LBMonitoringMainController

struct LBMonitoringControllerRepresentable: UIViewControllerRepresentable {
    let navBack: () -> Void
    func makeUIViewController(context: Context) -> UIViewController {
        LBMonitoringMainController.shared.get(monitoring: LBMonitoringDemo.shared, closeMonitoring: navBack)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct LBMonitoringView: View {
    @Environment(\.presentationMode) var presentationMode

    var body: some View {
        LBMonitoringControllerRepresentable(navBack: {self.presentationMode.wrappedValue.dismiss()})
                .ignoresSafeArea(.keyboard)
                .edgesIgnoringSafeArea(.all)
                .navigationBarBackButtonHidden(true)
    }
}

class LBMonitoringDemo {
    static let shared: any LBMonitoring = DemoMonitoring.shared.monitoring
    private init() { }
}
