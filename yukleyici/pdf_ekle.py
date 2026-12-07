# Resmî Gazete'de olmayan, kurumun kendi sitesinde PDF olarak yayımlanan ilanı ekler (tablolar yukle.js ile okunur).
# Kullanım: python -I yukleyici/pdf_ekle.py <ilan.pdf> --kaynak <kurum sayfası> --gun YYYYMMDD [--son GG.AA.YYYY] [--metin ocr.txt]
# Kayıt kayitlar\<id>.json'a yazılır ve tarama\durum.json'da "yüklü" sayılır (ilanlar_yap.js listeye alır).
import json, os, subprocess, sys, datetime, unicodedata, re
sys.stdout.reconfigure(encoding='utf-8')
Y = os.path.dirname(os.path.abspath(__file__)); DF = os.path.join(Y, 'tarama', 'durum.json')
a = sys.argv[1:]
def al(n):
    if n in a: i = a.index(n); v = a[i + 1]; del a[i:i + 2]; return v
kaynak, gun, son, metin = al('--kaynak'), al('--gun'), al('--son'), al('--metin')
if not a or not kaynak or not gun or not re.fullmatch(r'\d{8}', gun): sys.exit(__doc__ or 'Kullanım: pdf_ekle.py ilan.pdf --kaynak URL --gun YYYYMMDD [--son GG.AA.YYYY]')
komut = ['node', os.path.join(Y, 'yukle.js'), a[0], '--kaynak', kaynak] + (['--son', son] if son else []) + (['--metin', metin] if metin else [])
o = subprocess.run(komut, capture_output=True, text=True, encoding='utf-8').stdout
j = json.loads(o[o.index('{'):])
if not j.get('son'): sys.exit('HATA: son başvuru günü bulunamadı; --son ile ver. ' + j['id'])
sonT = (datetime.datetime.fromisoformat(j['son'].replace('Z', '+00:00')) + datetime.timedelta(hours=3)).date().isoformat()
def sade(s):
    s = s.replace('İ', 'i').replace('I', 'ı').lower().replace('ı', 'i')
    s = unicodedata.normalize('NFD', s)
    return re.sub(r'\s+', ' ', re.sub(r'[^a-z0-9 ]', ' ', ''.join(c for c in s if unicodedata.category(c) != 'Mn'))).strip()
# Kayda "kurum sitesinde yayımlandı" uyarısı eklenir
f = os.path.join(Y, 'kayitlar', j['id'] + '.json'); d = json.load(open(f, encoding='utf-8')); k = json.loads(d['json'])
u = "Bu ilan Resmî Gazete'de değil, kurumun kendi sitesinde yayımlandı."
if u not in k.get('uyari', []): k['uyari'] = [u] + k.get('uyari', [])
d['json'] = json.dumps(k, ensure_ascii=False); json.dump(d, open(f, 'w', encoding='utf-8'), ensure_ascii=False)
durum = json.load(open(DF, encoding='utf-8'))
durum['yuklu'][j['id']] = {'ad': 'site-' + j['id'], 'gun': gun, 'anahtar': sade(j['ad'].split(':')[0]), 'kurum': j['ad'], 'son': sonT, 'url': kaynak}
json.dump(durum, open(DF, 'w', encoding='utf-8'), ensure_ascii=False, indent=0)
print('eklendi:', j['id'], '|', j['ad'], '| son', sonT, '|', j['kadro'], 'kadro', '| eksik' if j['eksik'] else '')
