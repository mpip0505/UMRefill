# Report urgency model (FR6.4)

Rates the note of a report so admins see dangerous problems first. Used by `ai/UrgencyModel.java`.

| Level | Meaning | Examples |
|---|---|---|
| URGENT | Someone could get hurt or sick | sparks, exposed wires, flood, slippery floor, worms, vomiting |
| HIGH | The station can't be used | no water, broken, big leak, dirty water |
| MEDIUM | Usable, but needs repair | slow flow, not cold, small drip, filter light |
| LOW | Working, cosmetic, or a suggestion | fixed, sticker peeling, "please add a station" |

- `train.csv`: 623 notes to learn from. `test.csv`: 72 notes kept apart to measure accuracy.
- Retrain with `python3 ml/urgency/train_urgency_model.py`. It prints the results and rewrites
  `app/src/main/assets/urgency_model.json`. Then update the numbers in `UrgencyModelTest`.

## Results (23 Dec 2026)

- 5-fold cross-validation on `train.csv`: 77% (481/623)
- Held-out `test.csv`: 85% (61/72); all 18 urgent notes found

**Limit to state in the report:** every note in both files was written by an AI tool (Claude), not
collected from UM students, so real accuracy is likely lower. Before quoting an accuracy, collect
real notes from the user test, label them by the table above without looking at the model's answer,
and measure on those.
