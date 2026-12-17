import re
from collections.abc import Mapping, Sequence

from devkit.errors import DevError

_COMPOSE = re.compile(r"^addComposeModule\((.*?)^\)", re.MULTILINE | re.DOTALL)
_COMMON = re.compile(r"^addCommonModule\((.*?)^\)", re.MULTILINE | re.DOTALL)
_SINGLE = re.compile(r'^addModule\(":([^"]+)", File\("([^"]+)"\)', re.MULTILINE)
_QUOTED = re.compile(r'"([^"]+)"')
# The only convention without the `allTests` task.
_JVM_PLUGIN = "lunabee.java-library-conventions"
_NO_TESTS = ("bom",)


def modules(settings: str) -> dict[str, str]:
    """The library modules of `settings.gradle.kts`: Gradle path without its first colon, such as
    `compose:core` or `ktor-core`, to directory."""
    found: dict[str, str] = {}
    for block, prefix, folder in ((_COMPOSE, "compose:", "compose"), (_COMMON, "", "common")):
        match = block.search(settings)
        for path in _QUOTED.findall(match[1]) if match else []:
            found[prefix + path.rsplit("/", 1)[-1]] = f"{folder}/{path}"
    found.update(_SINGLE.findall(settings))
    return found


def test_tasks(build_files: Mapping[str, str]) -> dict[str, str]:
    """The test task of each module, from the text of its `build.gradle.kts`."""
    return {
        name: f":{name}:{'test' if _JVM_PLUGIN in text else 'allTests'}"
        for name, text in build_files.items()
        if name not in _NO_TESTS
    }


def publish_args(names: Sequence[str], known: Mapping[str, str]) -> list[str]:
    for name in names:
        if name not in known:
            raise DevError(f"unknown module '{name}'. Known: {', '.join(sorted(known))}")
    return [f":{name}:publishToMavenLocal" for name in names] or ["publishToMavenLocal"]
