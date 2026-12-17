from lbandroid import core
from lbandroid.paths import REPO_ROOT

MODULES = core.modules((REPO_ROOT / "settings.gradle.kts").read_text())


def test_tasks() -> dict[str, str]:
    return core.test_tasks(
        {
            name: (REPO_ROOT / directory / "build.gradle.kts").read_text()
            for name, directory in MODULES.items()
        }
    )
