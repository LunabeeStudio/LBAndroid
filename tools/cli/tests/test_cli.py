import pytest
from devkit.cli import command_names
from devkit.errors import DevError

from lbandroid import core, gradle_modules
from lbandroid.cli import dev
from lbandroid.paths import REPO_ROOT

SETTINGS = """
addComposeModule(
    "core",
    "uifield/uifield-core",
)

addCommonModule(
    "core/core",
    "bom",
)
addModule(":loading-checks", File("common/loading/loading-compose/checks"), "loading-checks")
"""


def test_verbs():
    assert command_names(dev.app) == {
        *("android", "ios", "web", "build", "devices", "logs", "stop", "clear", "uninstall"),
        *("lint", "test", "gradle", "doctor", "publish-local"),
    }


def test_modules_of_the_settings():
    assert core.modules(SETTINGS) == {
        "compose:core": "compose/core",
        "compose:uifield-core": "compose/uifield/uifield-core",
        "core": "common/core/core",
        "bom": "common/bom",
        "loading-checks": "common/loading/loading-compose/checks",
    }


def test_a_jvm_library_has_no_all_tests_task():
    files = {
        "core": 'id("lunabee.kmp-library-conventions")',
        "compose:presenter-ksp": 'id("lunabee.java-library-conventions")',
        "bom": "",
    }
    assert core.test_tasks(files) == {
        "core": ":core:allTests",
        "compose:presenter-ksp": ":compose:presenter-ksp:test",
    }


def test_every_library_of_this_repository_is_found():
    """A change in how `settings.gradle.kts` declares modules must not drop some silently."""
    on_disk = {
        str(file.parent.relative_to(REPO_ROOT))
        for folder in ("common", "compose")
        for file in (REPO_ROOT / folder).rglob("build.gradle.kts")
        if "build" not in file.relative_to(REPO_ROOT).parts and "template" not in file.parts
    }
    assert set(gradle_modules.MODULES.values()) == on_disk
    assert len(gradle_modules.test_tasks()) == len(gradle_modules.MODULES) - 1


def test_publish():
    known = {"ktor-core": "", "compose:core": ""}
    assert core.publish_args([], known) == ["publishToMavenLocal"]
    assert core.publish_args(["compose:core"], known) == [":compose:core:publishToMavenLocal"]
    with pytest.raises(DevError, match="Known: compose:core, ktor-core"):
        core.publish_args(["nope"], known)
