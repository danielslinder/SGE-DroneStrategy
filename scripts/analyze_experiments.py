#!/usr/bin/env python3
"""Summarize Drone Tactics experiment CSV output."""

from __future__ import annotations

import argparse
import csv
import math
import os
from collections import defaultdict
from statistics import mean


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("csv_file", help="CSV produced by DroneExperimentRunner")
    parser.add_argument(
        "--group-by",
        default="preset,budgetMs,attackerAgent,defenderAgent",
        help="Comma-separated columns used for grouping",
    )
    parser.add_argument(
        "--plot-dir",
        help="Optional directory for dependency-free SVG plots",
    )
    return parser.parse_args()


def wilson_interval(successes: int, total: int, z: float = 1.96) -> tuple[float, float]:
    if total == 0:
        return 0.0, 0.0
    p = successes / total
    denominator = 1 + z * z / total
    center = (p + z * z / (2 * total)) / denominator
    half = z * math.sqrt((p * (1 - p) + z * z / (4 * total)) / total) / denominator
    return max(0.0, center - half), min(1.0, center + half)


def percentile(values: list[float], q: float) -> float:
    if not values:
        return 0.0
    ordered = sorted(values)
    index = (len(ordered) - 1) * q
    lower = math.floor(index)
    upper = math.ceil(index)
    if lower == upper:
        return ordered[int(index)]
    return ordered[lower] + (ordered[upper] - ordered[lower]) * (index - lower)


def summarize(rows: list[dict[str, str]], group_columns: list[str]) -> list[dict[str, str]]:
    groups: dict[tuple[str, ...], list[dict[str, str]]] = defaultdict(list)
    for row in rows:
        groups[tuple(row[column] for column in group_columns)].append(row)

    summaries: list[dict[str, str]] = []
    for key, grouped_rows in sorted(groups.items()):
        games = len(grouped_rows)
        attacker_wins = sum(1 for row in grouped_rows if row["winner"] == "0")
        defender_wins = sum(1 for row in grouped_rows if row["winner"] == "1")
        timeouts = sum(1 for row in grouped_rows if row["terminalReason"] == "DEFENDER_TIMEOUT")
        no_progress = sum(
            1 for row in grouped_rows if row["terminalReason"] == "NO_PROGRESS_ADJUDICATION"
        )
        attacker_base_kills = sum(
            1
            for row in grouped_rows
            if row["terminalReason"] == "ATTACKER_DESTROYED_DEFENDER_BASE"
        )
        defender_base_kills = sum(
            1
            for row in grouped_rows
            if row["terminalReason"] == "DEFENDER_DESTROYED_ATTACKER_BASE"
        )
        utilities = [float(row["attackerUtility"]) for row in grouped_rows]
        actions = [float(row["actions"]) for row in grouped_rows]
        low, high = wilson_interval(attacker_wins, games)

        summary = {column: value for column, value in zip(group_columns, key)}
        summary.update(
            {
                "games": str(games),
                "attackerWinRate": f"{attacker_wins / games:.3f}",
                "attackerWinCi95": f"[{low:.3f},{high:.3f}]",
                "defenderWinRate": f"{defender_wins / games:.3f}",
                "timeoutRate": f"{timeouts / games:.3f}",
                "noProgressRate": f"{no_progress / games:.3f}",
                "attackerBaseKillRate": f"{attacker_base_kills / games:.3f}",
                "defenderBaseKillRate": f"{defender_base_kills / games:.3f}",
                "meanAttackerUtility": f"{mean(utilities):.3f}",
                "utilityQ25": f"{percentile(utilities, 0.25):.3f}",
                "utilityMedian": f"{percentile(utilities, 0.50):.3f}",
                "utilityQ75": f"{percentile(utilities, 0.75):.3f}",
                "meanActions": f"{mean(actions):.1f}",
            }
        )
        summaries.append(summary)
    return summaries


def print_table(rows: list[dict[str, str]]) -> None:
    if not rows:
        return
    columns = list(rows[0].keys())
    widths = {
        column: max(len(column), *(len(row[column]) for row in rows))
        for column in columns
    }
    print(" | ".join(column.ljust(widths[column]) for column in columns))
    print("-+-".join("-" * widths[column] for column in columns))
    for row in rows:
        print(" | ".join(row[column].ljust(widths[column]) for column in columns))


def svg_escape(value: str) -> str:
    return (
        value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
    )


def write_svg_plots(rows: list[dict[str, str]], plot_dir: str) -> None:
    os.makedirs(plot_dir, exist_ok=True)
    write_bar_svg(
        os.path.join(plot_dir, "game-length.svg"),
        rows,
        "meanActions",
        "Mean Game Length",
    )
    robustness_rows = [row for row in rows if row.get("preset", "").startswith("asymmetry-")]
    if robustness_rows:
        write_bar_svg(
            os.path.join(plot_dir, "asymmetry-robustness.svg"),
            robustness_rows,
            "attackerWinRate",
            "Attacker Win Rate Over Asymmetry Presets",
        )


def write_bar_svg(path: str, rows: list[dict[str, str]], metric: str, title: str) -> None:
    if not rows:
        return
    width = max(720, 90 * len(rows))
    height = 420
    margin = 60
    values = [float(row[metric]) for row in rows]
    maximum = max(values) if values else 1.0
    maximum = maximum if maximum > 0 else 1.0
    bar_width = max(12, (width - 2 * margin) / len(rows) * 0.7)
    gap = ((width - 2 * margin) - bar_width * len(rows)) / max(1, len(rows) - 1)
    lines = [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}">',
        '<rect width="100%" height="100%" fill="white"/>',
        f'<text x="{width / 2:.1f}" y="28" text-anchor="middle" font-family="sans-serif" font-size="18">{svg_escape(title)}</text>',
        f'<line x1="{margin}" y1="{height - margin}" x2="{width - margin}" y2="{height - margin}" stroke="#222"/>',
        f'<line x1="{margin}" y1="{margin}" x2="{margin}" y2="{height - margin}" stroke="#222"/>',
    ]
    for index, row in enumerate(rows):
        value = float(row[metric])
        x = margin + index * (bar_width + gap)
        bar_height = (height - 2 * margin) * value / maximum
        y = height - margin - bar_height
        label = f'{row.get("preset", "")} {row.get("budgetMs", "")} {row.get("attackerAgent", "")}>{row.get("defenderAgent", "")}'
        lines.append(f'<rect x="{x:.1f}" y="{y:.1f}" width="{bar_width:.1f}" height="{bar_height:.1f}" fill="#2f6f73"/>')
        lines.append(f'<text x="{x + bar_width / 2:.1f}" y="{y - 4:.1f}" text-anchor="middle" font-family="sans-serif" font-size="10">{value:.2f}</text>')
        lines.append(f'<text x="{x + bar_width / 2:.1f}" y="{height - 38}" transform="rotate(35 {x + bar_width / 2:.1f},{height - 38})" text-anchor="start" font-family="sans-serif" font-size="9">{svg_escape(label)}</text>')
    lines.append("</svg>")
    with open(path, "w", encoding="utf-8") as handle:
        handle.write("\n".join(lines) + "\n")


def main() -> None:
    args = parse_args()
    with open(args.csv_file, newline="", encoding="utf-8") as handle:
        rows = list(csv.DictReader(handle))
    if not rows:
        print("No rows found.")
        return
    group_columns = [column.strip() for column in args.group_by.split(",") if column.strip()]
    missing = [column for column in group_columns if column not in rows[0]]
    if missing:
        raise SystemExit(f"Missing group columns: {', '.join(missing)}")
    summaries = summarize(rows, group_columns)
    print_table(summaries)
    if args.plot_dir:
        write_svg_plots(summaries, args.plot_dir)


if __name__ == "__main__":
    main()
