#!/usr/bin/env python3
"""Train the compact offline Farsi advertisement model from the checked-in corpus."""
import argparse
from collections import Counter
import csv
from dataclasses import dataclass
import json
import math
from pathlib import Path
import re
import unicodedata

HERE = Path(__file__).resolve().parent
CORPUS = HERE / "messages.tsv"
MODEL = HERE.parents[1] / "app" / "src" / "main" / "assets" / "fa_sms_model.json"
MODEL_VERSION = "fa-ads-nb-1"
LETTERS = str.maketrans("يىكةۀأإٱؤ", "ییکههاااو")
MARKS = re.compile("[\u0640\u064b-\u065f\u0670\u06d6-\u06ed]")
URLS = re.compile(r"(?:https?://|www\.)\S+", re.IGNORECASE)
MIN_KNOWN_FEATURES = 3
LOG_PRIOR_ODDS = math.log(1 / 3)
MIN_FEATURE_COUNT = 2
MAX_FEATURES = 1200
SMOOTHING = 1.0


@dataclass(frozen=True)
class Sample:
    split: str
    label: str
    group: str
    text: str


def words(text):
    text = unicodedata.normalize("NFKC", text).lower().translate(LETTERS)
    text = MARKS.sub("", text)
    text = URLS.sub(" urltoken ", text)
    token = []
    tokens = []
    for char in text + " ":
        cat = unicodedata.category(char)
        if cat == "Nd":
            if not token or token[-1] != "0":
                token.append("0")
        elif cat.startswith("L"):
            token.append(char)
        elif token:
            word = "".join(token)
            if len(word) > 1 or word == "0":
                tokens.append(word)
                if len(tokens) == 100:
                    break
            token = []
    return tokens


def features(text):
    tokens = words(text)
    counts = Counter(tokens)
    counts.update(f"{left}_{right}" for left, right in zip(tokens, tokens[1:]))
    return {feature: min(count, 2) for feature, count in counts.items()}


def load(path):
    with path.open(encoding="utf-8", newline="") as data:
        samples = [Sample(**row) for row in csv.DictReader(data, delimiter="\t")]
    groups = {}
    seen = set()
    for row in samples:
        if row.label not in {"ad", "ham"} or row.split not in {"train", "calibration", "test", "stress"}:
            raise ValueError(f"Invalid label or split in {row.group}")
        if groups.setdefault(row.group, row.split) != row.split:
            raise ValueError(f"Message family leaks across splits: {row.group}")
        fingerprint = tuple(words(row.text))
        if not fingerprint or fingerprint in seen:
            raise ValueError(f"Duplicate or empty normalized SMS in {row.group}")
        seen.add(fingerprint)
    for split in ("train", "calibration", "test", "stress"):
        if {row.label for row in samples if row.split == split} != {"ad", "ham"}:
            raise ValueError(f"Missing labels in {split}")
    return samples


def train(samples):
    counts = {"ad": Counter(), "ham": Counter()}
    document_counts = Counter()
    for sample in samples:
        if sample.split == "train":
            found = features(sample.text)
            counts[sample.label].update(found)
            document_counts.update(found.keys())

    vocabulary = sorted(
        (feature for feature in document_counts if document_counts[feature] >= MIN_FEATURE_COUNT),
        key=lambda feature: (-document_counts[feature], feature),
    )[:MAX_FEATURES]
    if not vocabulary:
        raise ValueError("Training corpus produced an empty vocabulary")
    totals = {
        label: sum(counter[feature] for feature in vocabulary) + SMOOTHING * len(vocabulary)
        for label, counter in counts.items()
    }
    weights = {}
    for feature in sorted(vocabulary):
        p_ad = (counts["ad"][feature] + SMOOTHING) / totals["ad"]
        p_ham = (counts["ham"][feature] + SMOOTHING) / totals["ham"]
        weights[feature] = round(math.log(p_ad / p_ham), 6)
    return weights


def probability(text, weights):
    matched = [(weights[term], count) for term, count in features(text).items() if term in weights]
    if len(matched) < MIN_KNOWN_FEATURES:
        return 0.0
    score = LOG_PRIOR_ODDS + sum(weight * count for weight, count in matched)
    return 1 / (1 + math.exp(-score)) if score >= 0 else math.exp(score) / (1 + math.exp(score))


def evaluate(samples, split, weights, threshold):
    outcomes = Counter()
    for sample in samples:
        if sample.split != split:
            continue
        prediction = "ad" if probability(sample.text, weights) >= threshold else "ham"
        outcomes[sample.label, prediction] += 1
    tp, fp = outcomes["ad", "ad"], outcomes["ham", "ad"]
    tn, fn = outcomes["ham", "ham"], outcomes["ad", "ham"]
    return {
        "tp": tp, "fp": fp, "tn": tn, "fn": fn,
        "precision": round(tp / max(1, tp + fp), 3),
        "recall": round(tp / max(1, tp + fn), 3),
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--corpus", type=Path, default=CORPUS)
    parser.add_argument("--output", type=Path, default=MODEL)
    parser.add_argument("--check", action="store_true", help="fail if the exported weights have drifted")
    args = parser.parse_args()
    samples = load(args.corpus)
    weights = train(samples)
    thresholds = (0.98, 0.99, 0.995, 0.999)
    candidates = [(point, evaluate(samples, "calibration", weights, point)) for point in thresholds]
    threshold, calibration = min(candidates, key=lambda pair: (pair[1]["fp"], -pair[1]["tp"], pair[0]))
    if calibration["tp"] == 0:
        raise ValueError("The model failed to detect any ads in calibration")
    metrics = {name: evaluate(samples, name, weights, threshold) for name in ("calibration", "test", "stress")}
    model = {
        "schema_version": 1,
        "model_version": MODEL_VERSION,
        "log_prior_odds": round(LOG_PRIOR_ODDS, 9),
        "unknown_log_likelihood_ratio": 0,
        "weights": weights,
        "spam_probability_threshold": threshold,
        "min_known_features": MIN_KNOWN_FEATURES,
    }
    content = json.dumps(model, ensure_ascii=False, separators=(",", ":")) + "\n"
    if args.check:
        if not args.output.is_file() or args.output.read_bytes() != content.encode("utf-8"):
            raise SystemExit("Bundled model is stale. Run python3 training/persian_sms/train.py.")
    else:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(content, encoding="utf-8", newline="\n")
    print(json.dumps({
        "model_version": MODEL_VERSION,
        "training_messages": sum(row.split == "train" for row in samples),
        "features": len(weights),
        "asset_bytes": len(content.encode("utf-8")),
        "threshold": threshold,
        **metrics,
    }, indent=2))


if __name__ == "__main__":
    main()
