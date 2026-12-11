# Persian promotional SMS model

QuietBox ships a multinomial Naive Bayes classifier for identifying likely Persian promotional messages. Android scores the message locally with the 8,329-byte `fa_sms_model.json` asset. The model is advisory. The Android app can apply local feedback and protects common official or transactional patterns separately.

## Data

The checked-in TSV contains 223 original, synthetic Persian examples with no user inbox data. The examples include ads for travel, cosmetic clinics, real estate, financing, retail, and local services, alongside shopping conversations, receipts, deliveries, appointments, bank alerts, verification codes, and utility notices. Examples use fictional sender names and reserved `.invalid` URLs. Complaint reporting helped select the topics and phrasing. No messages or comments from the articles were copied into the corpus.

- [DMBoard’s complaint reporting](https://dmboard.media/news/sms-spam/) covers travel ads, clinics, land sales, reused service shortcodes, and complaints about unsubscribe.
- [Tasnim’s report on regulator guidance](https://www.tasnimnews.ir/fa/news/1402/07/29/2975399/) describes the `لغو ۱۱` instruction for service shortcodes. The token also occurs in legitimate examples and is never a sufficient promotional signal.
- [Zenodo PSSC v0.3](https://doi.org/10.5281/zenodo.7832188) and [MahdiyarGHD’s SMS collection](https://github.com/MahdiyarGHD/sms-spam-dataset) were reviewed as possible sources. PSSC’s index reports no rights information, its changelog describes privacy-based removals, and the GitHub collection describes research use without an explicit dataset license. Neither contributed SMS text to this corpus. [PSSC rights listing](https://datasetcatalog.nlm.nih.gov/dataset?q=0002247273) · [PSSC changelog](https://zenodo.org/records/7832188/files/README.md?download=1)

## Reproduce

From the repository root with Python 3.10 or later:

```sh
python3 training/persian_sms/train.py
python3 training/persian_sms/train.py --check
```

The **Train Persian SMS model** GitHub Actions workflow runs the trainer, checks the bundled bytes, and uploads the model and metrics. The algorithm uses NFKC, Arabic/Persian letter normalization, replacement of digits and URLs, and unigram and adjacent bigram counts capped at two. It requires at least three distinct vocabulary features. Calibration gives preference to fewer false positives and considers thresholds from 0.98 upwards. The threshold is a scoring cutoff, not a guarantee about the probability of advertising in a real inbox.

## Evaluation

The split keeps each message family in exactly one split and rejects exact normalized duplicates. The trainer uses 122 examples to fit weights and 32 separate examples to choose the threshold. The separate development stress suite was reviewed while improving the training examples. These results are from the standalone exported model before Android’s protection and feedback rules.

| Synthetic split | Ads detected | Ads missed | Non-ads flagged | Non-ads kept |
| --- | ---: | ---: | ---: | ---: |
| Calibration | 12 | 0 | 0 | 20 |
| Held-out examples | 18 | 0 | 0 | 20 |
| Development stress suite | 6 | 9 | 0 | 16 |

The model misses many indirect pitches and short informal ads. Synthetic results do not estimate real-inbox error rates. Keep real-world SMS out of public commits and GitHub Actions logs.

## Independent evaluation

Issue #18 needs a consented Persian/mixed-language holdout. The repository has no qualifying corpus. This evaluator keeps raw text and sender-group identifiers local and prints aggregate counts, precision, recall, false-positive rate, coverage and calibration. Segment rows with fewer than five fixtures are omitted from the aggregate report. The evaluation covers the bundled classifier before Android rule and feedback protections.

Prepare a TSV outside the repository with columns `split`, `label`, `sender_group`, `segment` and `text`. Use `ad` or `ham`, with opaque sender groups disjoint between calibration and test. Use `bank`, `otp`, `personal`, `marketing`, `shared_shortcode`, `service` or `other` for the segment. Require consent, remove names, full phone numbers and live codes, and resolve ambiguous labels in a private adjudication pass. Never use a test split to pick the threshold.

```sh
python3 training/persian_sms/evaluate_independent.py /private/path/holdout.tsv --consent-confirmed
```

---

<sub>Made with ❤️ Hamid</sub>
