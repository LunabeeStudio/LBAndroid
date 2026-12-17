from devkit.android.app import AndroidApp
from devkit.cli import DevCli
from devkit.doctor import system as checks
from devkit.ios.app import IosApp
from devkit.project import GradleTests, Lint, Project

from lbandroid import commands
from lbandroid.gradle_modules import test_tasks
from lbandroid.paths import REPO_ROOT

ANDROID = AndroidApp(
    app_id="studio.lunabee.compose",
    activity="studio.lunabee.compose.MainActivity",
    install_task=":demo-compose:installDebug",
    build_task=":demo-compose:assembleDebug",
    run_help="Build, install and start the Compose demo.",
)
IOS = IosApp(
    bundle_id="studio.lunabee.libsIosDemo",
    process="libsIosDemo",
    directory="libsIosDemo",
    container=("-project", "libsIosDemo.xcodeproj"),
    scheme="libsIosDemo",
    configuration="Debug",
    run_help="Build, install and start the monitoring demo on one booted iOS simulator.",
)

dev = DevCli(
    Project(
        name="LBAndroid",
        root=REPO_ROOT,
        tests=GradleTests(tasks=test_tasks(), all_tasks=("test",)),
        lint=Lint(detekt_task="detekt"),
    ),
    apps=[ANDROID, IOS],
    checks=[checks.uv, checks.jdk(21), checks.android_sdk, checks.adb, checks.xcode],
)
dev.add_commands(commands.app)
dev.add_action(
    key="u",
    label="Publish local",
    id="publish-local",
    run=lambda on_line: commands.run_publish_local([], on_line),
)
