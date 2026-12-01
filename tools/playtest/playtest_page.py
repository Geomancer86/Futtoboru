"""Build an interactive local playtest page from PLAYTEST.md (tables of | # | Do | Pass | Report if |)."""
import html, json, re, sys

src, out = sys.argv[1], sys.argv[2]
lines = open(src, encoding="utf-8").read().splitlines()

sittings, current = [], None
for line in lines:
    m = re.match(r"^## (Sitting \d+.*)$", line)
    if m:
        current = {"title": m.group(1), "steps": []}
        sittings.append(current)
        continue
    if line.startswith("## "):
        current = None
        continue
    if current is not None and line.startswith("| ") and not line.startswith("| #") and not line.startswith("|---"):
        cells = [c.strip() for c in line.strip().strip("|").split("|")]
        if len(cells) >= 4 and re.match(r"^\d+\.\d+$", cells[0]):
            current["steps"].append({"id": cells[0], "do": cells[1], "pass": cells[2], "report": cells[3]})


def md(text):
    t = html.escape(text)
    t = re.sub(r"\*\*(.+?)\*\*", r"<b>\1</b>", t)
    t = re.sub(r"`(.+?)`", r"<code>\1</code>", t)
    return t


jar = sys.argv[3] if len(sys.argv) > 3 else "futtoboru-desktop/target/futtoboru-desktop-<version>-jar-with-dependencies.jar"
parts = []
for s in sittings:
    rows = []
    for st in s["steps"]:
        sid = st["id"]
        rows.append(f"""<div class="step" data-id="{sid}">
  <div class="sid">{sid}</div>
  <div class="body">
    <div class="do">{md(st['do'])}</div>
    <div class="pass"><span class="tag ok">Pass</span> {md(st['pass'])}</div>
    <div class="rep"><span class="tag bad">Report if</span> {md(st['report'])}</div>
    <div class="choice">
      <label><input type="radio" name="r{sid}" value="pass"> Pass</label>
      <label><input type="radio" name="r{sid}" value="fail"> Fail</label>
      <label><input type="radio" name="r{sid}" value="skip"> Skip</label>
      <input class="gdate" type="text" placeholder="Game date (e.g. 15 Sep 1888)">
    </div>
    <textarea placeholder="What you saw / what you expected / anything slow, confusing or dull"></textarea>
  </div>
</div>""")
    parts.append(f"""<section class="sitting"><h2>{html.escape(s['title'])}
  <span class="prog" data-prog="{html.escape(s['title'].split(':')[0])}"></span></h2>{''.join(rows)}</section>""")

page = f"""<!doctype html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Futtoboru playtest 1888-89</title>
<style>
:root {{ --bg:#f6f4ef; --card:#fff; --ink:#1d1b18; --muted:#6b665d; --line:#e2ddd2; --accent:#7a2e1d; --ok:#2f6b3a; --bad:#a3271b; --pick:#f3e7d3; }}
@media (prefers-color-scheme: dark) {{ :root {{ --bg:#15140f; --card:#1f1d18; --ink:#ece7dc; --muted:#a39d90; --line:#36322a; --accent:#e0866c; --ok:#7fc48c; --bad:#ef7d6f; --pick:#3a2f20; }} }}
* {{ box-sizing:border-box; }} body {{ margin:0; background:var(--bg); color:var(--ink); font:15px/1.5 Georgia, serif; }}
header, main {{ max-width:1000px; margin:0 auto; padding:16px 22px; }} main {{ padding-bottom:260px; }}
h1 {{ font-size:24px; margin:8px 0 4px; }} h2 {{ font-size:18px; color:var(--accent); margin:26px 0 8px; }}
.prog {{ font:13px system-ui, sans-serif; color:var(--muted); margin-left:8px; }}
.meta {{ display:grid; grid-template-columns:repeat(4,1fr); gap:8px; margin:10px 0; }}
.meta input, .gdate {{ padding:7px; border:1px solid var(--line); border-radius:7px; background:var(--card); color:var(--ink); font:14px system-ui, sans-serif; }}
.howto {{ background:var(--card); border:1px solid var(--line); border-radius:10px; padding:12px 16px; font-size:14px; }}
code {{ font:12.5px ui-monospace, Consolas, monospace; background:var(--pick); padding:1px 4px; border-radius:4px; }}
.step {{ display:flex; gap:12px; background:var(--card); border:1px solid var(--line); border-left:5px solid var(--line); border-radius:9px; padding:12px 14px; margin:8px 0; }}
.step.pass {{ border-left-color:var(--ok); }} .step.fail {{ border-left-color:var(--bad); }} .step.skip {{ border-left-color:var(--muted); opacity:.8; }}
.sid {{ font:bold 15px system-ui, sans-serif; color:var(--accent); min-width:34px; }} .body {{ flex:1; }}
.do {{ font-weight:bold; margin-bottom:4px; }} .pass, .rep {{ font-size:14px; color:var(--muted); margin:2px 0; }}
.tag {{ font:bold 11px system-ui, sans-serif; text-transform:uppercase; letter-spacing:.05em; margin-right:4px; }} .tag.ok {{ color:var(--ok); }} .tag.bad {{ color:var(--bad); }}
.choice {{ display:flex; gap:14px; align-items:center; margin:8px 0 4px; font:14px system-ui, sans-serif; flex-wrap:wrap; }}
.choice input[type=radio] {{ accent-color:var(--accent); }} .gdate {{ width:200px; }}
textarea {{ width:100%; min-height:40px; padding:7px; border:1px solid var(--line); border-radius:7px; background:var(--bg); color:var(--ink); font:14px/1.4 system-ui, sans-serif; }}
footer {{ position:fixed; left:0; right:0; bottom:0; background:var(--card); border-top:2px solid var(--accent); padding:10px 22px; }}
footer .wrap {{ max-width:1000px; margin:0 auto; display:grid; grid-template-columns:1fr auto; gap:10px; }}
#out {{ width:100%; height:150px; font:12.5px/1.4 ui-monospace, Consolas, monospace; }}
button {{ font:bold 14px system-ui, sans-serif; padding:9px 14px; border-radius:8px; border:0; background:var(--accent); color:#fff; cursor:pointer; display:block; width:100%; margin-bottom:6px; }}
button.sec {{ background:transparent; color:var(--accent); border:1px solid var(--accent); }}
#sum {{ font:13px system-ui, sans-serif; color:var(--muted); }}
</style></head><body>
<header>
<h1>Futtoboru playtest: 1888-89 in four sittings</h1>
<div class="meta">
  <input id="tester" placeholder="Tester name"><input id="seed" placeholder="Seed" value="1888">
  <input id="jar" placeholder="Build" value="playtest_1888-89_20261128 (0.6.2-SNAPSHOT)"><input id="day" placeholder="Date played">
</div>
<div class="howto"><b>Start:</b> from <code>C:\\git\\futtoboru</code> run
<code>java -Dfuttoboru.seed=1888 -jar {html.escape(jar)}</code>.
Main menu should show New Game, Load Game, Settings, Quit. Save by hand at the end of each sitting
(<code>sitting1</code>, <code>sitting2</code>, ...) and load it at the start of the next.
Mark every step <b>Pass / Fail / Skip</b>; on a Fail write what you saw, what you expected and the game date.
Your answers are kept in this browser; press <b>Copy report</b> and paste it in the chat.</div>
</header>
<main>{''.join(parts)}</main>
<footer><div class="wrap"><textarea id="out" readonly></textarea>
<div><button id="copy">Copy report</button><button class="sec" id="clear">Clear all</button><div id="sum"></div></div></div></footer>
<script>
const KEY = "futtoboru-playtest-1888-89-v1";
const state = JSON.parse(localStorage.getItem(KEY) || "{{}}");
const steps = [...document.querySelectorAll('.step')];
const meta = ['tester','seed','jar','day'];
function load() {{
  meta.forEach(m => {{ if (state['meta:'+m] !== undefined) document.getElementById(m).value = state['meta:'+m]; }});
  steps.forEach(s => {{
    const id = s.dataset.id, st = state[id] || {{}};
    if (st.r) s.querySelector(`input[value="${{st.r}}"]`).checked = true;
    s.querySelector('textarea').value = st.n || ''; s.querySelector('.gdate').value = st.d || '';
  }});
}}
function save() {{
  meta.forEach(m => state['meta:'+m] = document.getElementById(m).value);
  steps.forEach(s => {{
    const id = s.dataset.id, r = s.querySelector('input[type=radio]:checked');
    state[id] = {{ r: r ? r.value : '', n: s.querySelector('textarea').value, d: s.querySelector('.gdate').value }};
    s.className = 'step ' + (r ? r.value : '');
  }});
  localStorage.setItem(KEY, JSON.stringify(state)); build();
}}
function build() {{
  const lines = [`Futtoboru playtest 1888-89 | tester: ${{state['meta:tester']||'-'}} | seed: ${{state['meta:seed']||'-'}} | build: ${{state['meta:jar']||'-'}} | played: ${{state['meta:day']||'-'}}`];
  let p=0,f=0,k=0,t=steps.length;
  document.querySelectorAll('.sitting').forEach(sec => {{
    const ss = [...sec.querySelectorAll('.step')]; let sp=0, sf=[], sk=0, open=0;
    ss.forEach(s => {{ const st = state[s.dataset.id]||{{}}; if (st.r==='pass') sp++; else if (st.r==='fail') sf.push(s.dataset.id); else if (st.r==='skip') sk++; else open++; }});
    p+=sp; f+=sf.length; k+=sk;
    sec.querySelector('.prog').textContent = `${{sp}} pass, ${{sf.length}} fail, ${{sk}} skip, ${{open}} open`;
    lines.push(`${{sec.querySelector('h2').firstChild.textContent.trim()}}: ${{sp}}/${{ss.length}} pass` + (sf.length ? `, FAIL ${{sf.join(', ')}}` : '') + (open ? `, ${{open}} not done` : ''));
  }});
  steps.forEach(s => {{
    const st = state[s.dataset.id]||{{}};
    if (st.r==='fail' || (st.n && st.n.trim())) lines.push(`- ${{s.dataset.id}} ${{(st.r||'open').toUpperCase()}}${{st.d ? ' ['+st.d+']' : ''}}: ${{(st.n||'').replace(/\\s+/g,' ').trim() || '(no note)'}}`);
  }});
  document.getElementById('out').value = lines.join('\\n');
  document.getElementById('sum').textContent = `${{p}} pass, ${{f}} fail, ${{k}} skip of ${{t}} steps`;
}}
document.addEventListener('input', save); document.addEventListener('change', save);
document.getElementById('copy').onclick = async () => {{
  const t = document.getElementById('out'); t.select();
  try {{ await navigator.clipboard.writeText(t.value); }} catch (e) {{ document.execCommand('copy'); }}
  const b = document.getElementById('copy'); b.textContent = 'Copied'; setTimeout(() => b.textContent = 'Copy report', 1500);
}};
document.getElementById('clear').onclick = () => {{ if (confirm('Clear all answers?')) {{ localStorage.removeItem(KEY); location.reload(); }} }};
load(); save();
</script></body></html>"""
open(out, "w", encoding="utf-8").write(page)
print(sum(len(s["steps"]) for s in sittings), "steps in", len(sittings), "sittings ->", out)
