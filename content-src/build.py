import json, hashlib, importlib.util, sys, collections
import os
src = os.path.dirname(os.path.abspath(__file__))
topics, qs = [], []
def load(name):
    spec = importlib.util.spec_from_file_location(name, f"{src}/{name}.py"); m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m); return m
for name in ["d1","d2","d34","d5","d6","d7","d8"]:
    m = load(name); o = load("o" + name[1:]).O
    q = list(m.Q)
    for i, opts in o.items():
        tk, text, old, expl = q[i]
        assert len(opts) == 4, (name, i)
        q[i] = (tk, text, opts, expl)
    topics += m.TOPICS; qs += q
keys = [t["key"] for t in topics]
assert len(set(keys)) == len(keys)
out_q = []; counters = collections.Counter(); pos_count = collections.Counter()
for i, (tk, q, opts, expl) in enumerate(qs):
    assert tk in keys, tk
    assert len(opts) == 4, q
    assert len(set(opts)) == 4, q
    counters[tk] += 1
    h = int(hashlib.sha256(q.encode()).hexdigest(), 16)
    pos = i % 4  # balanced positions
    distractors = opts[1:]
    # deterministic shuffle of distractors
    order = sorted(range(3), key=lambda k: hashlib.sha256((q + str(k)).encode()).hexdigest())
    d = [distractors[k] for k in order]
    final = d[:pos] + [opts[0]] + d[pos:]
    pos_count[pos] += 1
    out_q.append(dict(id=f"{tk.lower()}-{counters[tk]:02d}", topic=tk, question=q, options=final, answer=pos, explanation=expl))
bank = dict(version=1,
  source="Unofficial study material for the Claude Certified Developer – Foundations exam (CCDV-F), based on the Claude Developer learning path, the official exam guide v1.0 (July 2026) and the public Claude documentation (December 2026).",
  exam=dict(name="Claude Certified Developer – Foundations", questionCount=53, timeLimitMinutes=120, passPercent=72),
  topics=topics, questions=out_q)
w = sum(t["weight"] for t in topics)
print("topics", len(topics), "weight", round(w,2), "questions", len(out_q), "positions", dict(pos_count))
# quota check
n=53; raw={t["key"]: t["weight"]/w*n for t in topics}
for t in topics: print(f'{t["key"]:6} {t["title"][:40]:40} q={counters[t["key"]]:3} quota~{raw[t["key"]]:.1f}')
# heuristic: correct option much longer than distractors?
import statistics
longest = sum(1 for (tk,q,o,e) in qs if len(o[0]) > max(len(x) for x in o[1:]) )
much = [(q[:60], o[0][:50]) for (tk,q,o,e) in qs if len(o[0]) > 1.35*statistics.mean(len(x) for x in o[1:])]
print("correct is longest in", longest, "of", len(qs), "; clearly longer in", len(much))
for m_ in much: print("  ", m_)
json.dump(bank, open(sys.argv[1], "w"), ensure_ascii=False, indent=1)
