"""
Trains the report-urgency model used by the app (FR6.4) and writes it to
app/src/main/assets/urgency_model.json. Plain Python 3, no packages to install.

    python3 ml/urgency/train_urgency_model.py
    python3 ml/urgency/train_urgency_model.py --check notes.csv   (only measure, on your own notes)

Method: softmax (multinomial logistic) regression on the words of a note.
Each word gets one learned weight per urgency level. A note's score for a level is the sum of
its words' weights plus a bias; softmax turns the four scores into probabilities.

Features must match UrgencyModel.features() in the app:
  w:leaking        a word
  b:not leaking    two words in a row, so "not leaking" differs from "leaking"
  p:leak           the first 4 letters, so "leak", "leaks" and "leaking" share evidence
"""
import csv
import json
import math
import random
import re
import sys
from collections import Counter
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[1] / "app/src/main/assets/urgency_model.json"
LEVELS = ["LOW", "MEDIUM", "HIGH", "URGENT"]
EPOCHS, RATE, L2 = 300, 0.5, 0.002


def features(note):
    words = re.findall(r"[a-z]+", note.lower())
    found = {"w:" + w for w in words}
    found |= {"b:" + a + " " + b for a, b in zip(words, words[1:])}
    found |= {"p:" + w[:4] for w in words if len(w) >= 4}
    return found


def load(name):
    with open(HERE / name, newline="", encoding="utf-8") as f:
        return [(features(r["note"]), LEVELS.index(r["urgency"]), r["note"]) for r in csv.DictReader(f)]


def probabilities(model, feats):
    bias, weights = model
    scores = list(bias)
    for f in feats:
        for k, w in enumerate(weights.get(f, ())):
            scores[k] += w
    top = max(scores)
    exp = [math.exp(s - top) for s in scores]
    return [e / sum(exp) for e in exp]


def train(rows):
    """Full-batch gradient descent with L2 regularisation. No randomness: same data, same model."""
    n = len(LEVELS)
    bias = [0.0] * n
    # sorted() so the result does not depend on Python's per-run set order
    weights = {f: [0.0] * n for f in sorted({f for feats, _, _ in rows for f in feats})}
    for _ in range(EPOCHS):
        grad_b = [0.0] * n
        grad = {f: [0.0] * n for f in weights}
        for feats, label, _ in rows:
            p = probabilities((bias, weights), feats)
            for k in range(n):
                error = (k == label) - p[k]
                grad_b[k] += error
                for f in feats:
                    grad[f][k] += error
        for k in range(n):
            bias[k] += RATE * grad_b[k] / len(rows)
            for f, w in weights.items():
                w[k] += RATE * (grad[f][k] / len(rows) - L2 * w[k])
    return bias, weights


def evaluate(model, rows):
    confusion = Counter()
    wrong = []
    for feats, label, note in rows:
        p = probabilities(model, feats)
        guess = p.index(max(p))
        confusion[label, guess] += 1
        if guess != label:
            wrong.append((LEVELS[label], LEVELS[guess], round(max(p), 2), note))
    return confusion, wrong


def report(title, confusion):
    n = range(len(LEVELS))
    total = sum(confusion.values())
    correct = sum(confusion[k, k] for k in n)
    print(f"\n{title}: accuracy {correct}/{total} = {correct / total:.1%}")
    print("true \\ predicted".ljust(18) + "".join(l.rjust(8) for l in LEVELS) + "  recall")
    for a in n:
        row = [confusion[a, b] for b in n]
        print(LEVELS[a].ljust(18) + "".join(str(c).rjust(8) for c in row) + f"{row[a] / max(1, sum(row)):8.0%}")


def cross_validate(rows, folds=5):
    rows = rows[:]
    random.Random(1).shuffle(rows)
    total = Counter()
    for i in range(folds):
        confusion, _ = evaluate(train([r for j, r in enumerate(rows) if j % folds != i]), rows[i::folds])
        total += confusion
    return total


def check(path):
    """Measures the model on another urgency,note file. Changes nothing."""
    confusion, wrong = evaluate(train(load("train.csv")), load(path))
    report(str(path), confusion)
    for w in wrong:
        print("  wrong: true %s, predicted %s (%.2f): %s" % w)


if __name__ == "__main__":
    if sys.argv[1:2] == ["--check"]:
        check(Path(sys.argv[2]).resolve())
        sys.exit()
    training = load("train.csv")
    report("5-fold cross-validation on train.csv", cross_validate(training))
    model = train(training)
    confusion, wrong = evaluate(model, load("test.csv"))
    report("Held-out test.csv", confusion)
    for w in wrong:
        print("  wrong: true %s, predicted %s (%.2f): %s" % w)
    bias, weights = model
    OUT.write_text(json.dumps({
        "levels": LEVELS,
        "bias": [round(b, 4) for b in bias],
        "weights": {f: [round(x, 4) for x in w] for f, w in weights.items()},
    }, separators=(",", ":")) + "\n", encoding="utf-8")
    print(f"\nWrote {OUT} ({OUT.stat().st_size // 1024} KB, {len(weights)} features)")
