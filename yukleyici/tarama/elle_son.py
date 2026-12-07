# Son günü otomatik bulunamayan ilanı, ilan metninden elle okunan son günle yeni.json'a "hazir" olarak ekler.
# Kullanım: python -I elle_son.py <RG adı ör. 20261204-4-17> <GG.AA.YYYY> [--duyuru-kaldir <kariyer-kapisi id>]
import json, os, subprocess, sys, datetime
sys.stdout.reconfigure(encoding='utf-8')
T = os.path.dirname(os.path.abspath(__file__)); Y = os.path.dirname(T); IS = os.path.join(T, 'is')
YENI = os.path.join(T, 'yeni.json')
ad, son = sys.argv[1], sys.argv[2]
y = json.load(open(YENI, encoding='utf-8'))
a = next(x for x in y['bak'] if x['ad'] == ad)
komut = ['node', os.path.join(Y, 'yukle.js'), f"{IS}/pdf/{ad}.pdf", '--kaynak', a['url'], '--son', son]
txt = os.path.join(IS, 'ocr', ad + '_25.txt')
if os.path.exists(txt): komut += ['--metin', txt]
o = subprocess.run(komut, capture_output=True, text=True, encoding='utf-8').stdout
j = json.loads(o[o.index('{'):])
sonT = datetime.datetime.fromisoformat(j['son'].replace('Z', '+00:00')) + datetime.timedelta(hours=3)
r = {k: a[k] for k in ('ad', 'gun', 'url', 'anahtar')}
r.update({'id': j['id'], 'kurum': j['ad'], 'son': sonT.date().isoformat(), 'kadro': j['kadro'], 'eksik': j['eksik'],
          'ocr': os.path.exists(txt), 'uyari': j['uyari'][:4], 'dosya': os.path.join(Y, 'kayitlar', j['id'] + '.json'), 'sbb': 'elle (ilan metni)'})
y['bak'] = [x for x in y['bak'] if x['ad'] != ad]
y['hazir'] = [x for x in y['hazir'] if x['id'] != r['id']] + [r]
if '--duyuru-kaldir' in sys.argv:
    d = sys.argv[sys.argv.index('--duyuru-kaldir') + 1]
    y['hazir'] = [x for x in y['hazir'] if x['id'] != d]
json.dump(y, open(YENI, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print(r['id'], r['kurum'], r['son'], r['kadro'], 'kadro', 'eksik' if r['eksik'] else '')
