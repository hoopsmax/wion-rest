"""Turns Surefire's JUnit XML reports into a Markdown table for the GitHub job summary."""

import sys
import xml.etree.ElementTree as ElementTree
from pathlib import Path


def suite_rows(report_folder: Path) -> list[dict]:
    reports = sorted(report_folder.glob("TEST-*.xml"))
    if not reports:
        # No reports means the tests never ran (a compile error, say); the summary should say so.
        raise SystemExit(f"No JUnit reports in {report_folder}: did the tests run at all?")
    rows = []
    for report in reports:
        suite = ElementTree.parse(report).getroot()
        failed = [
            case.get("name", "?")
            for case in suite.iter("testcase")
            if case.find("failure") is not None or case.find("error") is not None
        ]
        rows.append(
            {
                "name": suite.get("name", report.stem).removeprefix("wionrest."),
                "tests": int(suite.get("tests", 0)),
                "failed": len(failed),
                "skipped": int(suite.get("skipped", 0)),
                "seconds": float(suite.get("time", 0)),
                "failed_names": failed,
            }
        )
    return rows


def markdown(rows: list[dict]) -> str:
    total = sum(row["tests"] for row in rows)
    failed = sum(row["failed"] for row in rows)
    verdict = "all passed" if failed == 0 else f"{failed} failed"
    lines = [
        f"### API tests: {total} tests, {verdict}",
        "",
        "| Test class | Tests | Failed | Skipped | Seconds |",
        "| --- | ---: | ---: | ---: | ---: |",
    ]
    for row in rows:
        lines.append(
            f"| {row['name']} | {row['tests']} | {row['failed']} | {row['skipped']} "
            f"| {row['seconds']:.1f} |"
        )
    failures = [(row["name"], test) for row in rows for test in row["failed_names"]]
    if failures:
        lines += ["", "Failed tests:", ""]
        lines += [f"- {suite}: {test}" for suite, test in failures]
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: junit_summary.py <folder with TEST-*.xml>")
    print(markdown(suite_rows(Path(sys.argv[1]))))
