#!/usr/bin/env python3
"""Evaluate the bundled model against a consented, local-only SMS holdout."""
import argparse
from collections import defaultdict
import csv
import json
import math
from pathlib import Path

from train import CORPUS, MODEL, features, load, words

SEGMENTS = {"bank", "otp", "personal", "marketing", "shared_shortcode", "service", "other"}
FIELDS = {"split", "label", "sender_group", "segment", "text"}


def holdout(path):
    existing = {tuple(words(sample.text)) for sample in load(CORPUS)}
    sender_splits = {}
    rows = []
    with path.open(encoding="utf-8", newline="") as file:
        reader = csv.DictReader(file, delimiter="\t")
        if set(reader.fieldnames or ()) != FIELDS:
            raise ValueError("Expected split, label, sender_group, segment and text columns.")
        for row in reader:
            split, label, sender, segment, text = (row.get(field) for field in
                                                   ("split", "label", "sender_group", "segment", "text"))
            if (split not in {"calibration", "test"} or label not in {"ad", "ham"} or
                    not sender or segment not in SEGMENTS or not text):
                raise ValueError("The corpus contains an invalid row.")
            if sender_splits.setdefault(sender, split) != split:
                raise ValueError("A sender group crosses calibration and test.")
            fingerprint = tuple(words(text))
            if not fingerprint or fingerprint in existing:
                raise ValueError("The corpus contains an empty or overlapping normalized SMS.")
            existing.add(fingerprint)
            rows.append((split, label == "ad", segment, text))
    if {label for split, label, _, _ in rows if split == "test"} != {True, False}:
        raise ValueError("The test split needs both ads and clean messages.")
    return rows


def score(text, model):
    weights = model["weights"]
    values = [weights[term] * count for term, count in features(text).items() if term in weights]
    if len(values) < model["min_known_features"]:
        return None
    odds = model["log_prior_odds"] + sum(values)
    return 1 / (1 + math.exp(-odds)) if odds >= 0 else math.exp(odds) / (1 + math.exp(odds))


def ratio(numerator, denominator):
    return round(numerator / denominator, 4) if denominator else None


def report(rows, threshold):
    tp = fp = tn = fn = 0
    buckets = defaultdict(list)
    for truth, probability in rows:
        flagged = probability is not None and probability >= threshold
        if truth and flagged:
            tp += 1
        elif truth:
            fn += 1
        elif flagged:
            fp += 1
        else:
            tn += 1
        if probability is not None:
            buckets[min(9, int(probability * 10))].append((truth, probability))
    scored = [item for bucket in buckets.values() for item in bucket]
    return {
        "count": len(rows),
        "tp": tp, "fp": fp, "tn": tn, "fn": fn,
        "precision": ratio(tp, tp + fp),
        "recall": ratio(tp, tp + fn),
        "false_positive_rate": ratio(fp, fp + tn),
        "score_coverage": ratio(len(scored), len(rows)),
        "brier_scored_only": ratio(sum((probability - truth) ** 2 for truth, probability in scored), len(scored)),
        "calibration_scored_only": [
            {
                "bucket_start": bucket / 10, "count": len(items),
                "mean_score": ratio(sum(probability for _, probability in items), len(items)),
                "observed_ad_rate": ratio(sum(truth for truth, _ in items), len(items)),
            }
            for bucket, items in sorted(buckets.items())
        ],
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("corpus", type=Path)
    parser.add_argument("--consent-confirmed", action="store_true", required=True,
                        help="confirm authorization to evaluate all rows locally")
    args = parser.parse_args()
    model = json.loads(MODEL.read_text(encoding="utf-8"))
    scored = defaultdict(list)
    segments = defaultdict(list)
    try:
        for split, truth, segment, text in holdout(args.corpus):
            value = score(text, model)
            scored[split].append((truth, value))
            if split == "test":
                segments[segment].append((truth, value))
    except (csv.Error, ValueError):
        raise SystemExit("Invalid holdout. Check the columns, labels, splits and overlap rules.")
    threshold = model["spam_probability_threshold"]
    print(json.dumps({
        "model": model["model_version"],
        "method": "standalone exported model",
        "threshold": threshold,
        "test": report(scored["test"], threshold),
        "test_segments": {key: report(rows, threshold) for key, rows in sorted(segments.items()) if len(rows) >= 5},
        "calibration_thresholds": {str(point): report(scored["calibration"], point)
                                    for point in sorted({threshold, 0.99, 0.995, 0.999})} if scored["calibration"] else {},
    }, indent=2))


if __name__ == "__main__":
    main()
