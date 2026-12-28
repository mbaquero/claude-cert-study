import json, hashlib, importlib.util, sys, collections
import os
src = os.path.dirname(os.path.abspath(__file__))
topics, qs = [], []
def load(name):
    spec = importlib.util.spec_from_file_location(name, f"{src}/{name}.py"); m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m); return m
for name in ["d1","d2","d34","d5","d6","d7","d8","d9"]:
    m = load(name); o = load("o" + name[1:]).O
    q = list(m.Q)
    for i, opts in o.items():
        tk, text, old, expl = q[i]
        assert len(opts) == 4, (name, i)
        q[i] = (tk, text, opts, expl)
    # Multiple-response questions: (topic, text, options, explanation, k) with the k correct options first.
    q = [e if len(e) == 5 else (*e, 1) for e in q]
    topics += m.TOPICS; qs += q
keys = [t["key"] for t in topics]
assert len(set(keys)) == len(keys)
out_q = []; counters = collections.Counter(); pos_count = collections.Counter()
multi_count = 0
for i, (tk, q, opts, expl, k) in enumerate(qs):
    assert tk in keys, tk
    assert len(set(opts)) == len(opts), q
    counters[tk] += 1
    qid = f"{tk.lower()}-{counters[tk]:02d}"
    if k > 1:
        # Multiple response: 5 options, k of them correct; deterministic shuffle of all options.
        assert len(opts) == 5 and 1 < k < len(opts), q
        order = sorted(range(len(opts)), key=lambda j: hashlib.sha256((q + "#" + str(j)).encode()).hexdigest())
        final = [opts[j] for j in order]
        answers = sorted(order.index(j) for j in range(k))
        multi_count += 1
        out_q.append(dict(id=qid, topic=tk, question=q, options=final, answer=answers[0], answers=answers, explanation=expl))
        continue
    assert len(opts) == 4, q
    pos = i % 4  # balanced positions
    distractors = opts[1:]
    # deterministic shuffle of distractors
    order = sorted(range(3), key=lambda k: hashlib.sha256((q + str(k)).encode()).hexdigest())
    d = [distractors[k] for k in order]
    final = d[:pos] + [opts[0]] + d[pos:]
    pos_count[pos] += 1
    out_q.append(dict(id=qid, topic=tk, question=q, options=final, answer=pos, explanation=expl))
bank = dict(version=1,
  source="Unofficial study material for the Claude Certified Developer – Foundations exam (CCDV-F), based on the Claude Developer learning path, the official exam guide v1.1 (December 2026) and the public Claude documentation (December 2026).",
  exam=dict(name="Claude Certified Developer – Foundations", questionCount=70, timeLimitMinutes=120, passPercent=72),
  topics=topics, questions=out_q)
w = sum(t["weight"] for t in topics)
print("topics", len(topics), "weight", round(w,2), "questions", len(out_q), "multi", multi_count, "positions", dict(pos_count))
# quota check
n=bank["exam"]["questionCount"]; raw={t["key"]: t["weight"]/w*n for t in topics}
for t in topics: print(f'{t["key"]:6} {t["title"][:40]:40} q={counters[t["key"]]:3} quota~{raw[t["key"]]:.1f}')
# heuristic: correct option much longer than distractors?
import statistics
single = [(tk,q,o,e) for (tk,q,o,e,k) in qs if k == 1]
longest = sum(1 for (tk,q,o,e) in single if len(o[0]) > max(len(x) for x in o[1:]) )
much = [(q[:60], o[0][:50]) for (tk,q,o,e) in single if len(o[0]) > 1.35*statistics.mean(len(x) for x in o[1:])]
print("correct is longest in", longest, "of", len(single), "; clearly longer in", len(much))
for m_ in much: print("  ", m_)
json.dump(bank, open(sys.argv[1], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
