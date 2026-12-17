import os
from typing import Annotated

import typer
from devkit import gradle, output, proc
from devkit.childout import system as childout
from devkit.errors import DevError
from devkit.output import OnLine

from lbandroid import core
from lbandroid.gradle_modules import MODULES
from lbandroid.paths import REPO_ROOT

WEB_TASK = ":demo-wasm:wasmJsBrowserDevelopmentRun"

app = typer.Typer()


@app.command()
def web() -> None:
    """Serve the Wasm demo and open it in the browser, until Ctrl-C."""

    def work() -> None:
        childout.show_raw()
        command = ["./gradlew", WEB_TASK]
        code = proc.stream(command, cwd=REPO_ROOT, env=dict(os.environ), on_line=output.status)
        if code != 0:
            raise DevError(f"gradlew exited {code}")

    output.guarded(work)


def run_publish_local(names: list[str], on_line: OnLine) -> None:
    if not gradle.run(core.publish_args(names, MODULES), on_line):
        raise DevError("publishing to Maven local failed")
    on_line("published to ~/.m2/repository")


@app.command("publish-local")
def publish_local(
    modules: Annotated[
        list[str] | None,
        typer.Argument(help="Modules, such as `ktor-core` or `compose:core`. Default: all."),
    ] = None,
) -> None:
    """Publish to Maven local, to try the library in another project."""
    output.guarded(lambda: run_publish_local(modules or [], output.status))
