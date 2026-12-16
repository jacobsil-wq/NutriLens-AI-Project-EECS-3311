#!/usr/bin/env python3
"""Read-only local audit of saved KUMA report/case pairs; prints NO prompt bodies."""
import json
from pathlib import Path

results = Path(__file__).parent / "course-demo" / "results"
reports = sorted(results.glob("run_*.json"))
valid = []
print("KUMA results audit (IDs/status only; inspect Judge reports individually)")
for report_file in reports:
    if report_file.name.endswith("-case.json"):
        continue
    identifier = report_file.stem.removeprefix("run_")
    case_file = results / f"run_{identifier}-case.json"
    if not case_file.exists():
        print(f"{identifier}: REPORT ONLY — case JSON missing")
        continue
    try:
        report = json.loads(report_file.read_text(encoding="utf-8"))
        _case = json.loads(case_file.read_text(encoding="utf-8"))
    except (ValueError, OSError) as error:
        print(f"{identifier}: unreadable evidence ({type(error).__name__})")
        continue
    status = report.get("status", "UNKNOWN")
    issues = report.get("issues", [])
    gaps = report.get("evidence_gaps", [])
    print(f"{identifier}: report={status}; issues={len(issues) if isinstance(issues,list) else 'unknown'}; "
          f"evidence_gaps={len(gaps) if isinstance(gaps,list) else 'unknown'}")
    valid.append(identifier)
print(f"\nDistinct case/report pairs: {len(set(valid))}/10 required.")
print("A file pair is not by itself proof of run state 'report_ready'. Confirm the saved CLI logs and Judge output.")
print("Do not publish original result JSON without reviewing/redacting keys and personal data.")
