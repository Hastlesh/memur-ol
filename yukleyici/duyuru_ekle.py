# Metni kurumun kendi sitesinde bulunamayan (yalnız ilan.gov.tr / İŞKUR'da yayımlanan) ilanı "duyuru" olarak ekler.
# İlanın metni KOPYALANMAZ: sadece kurum, başlık, kadro sayısı, SBB kamu ilan listesindeki son gün ve resmî bağlantı yazılır.
# Uygulama bunu "kontrol et, ilanın aslına bak" diye gösterir. Son gün geçince ilanlar_yap.js kendiliğinden çıkarır.
# Kullanım: python -I yukleyici/duyuru_ekle.py --kurum "..." --baslik "..." --son GG.AA.YYYY --kaynak URL --gun YYYYMMDD [--not "..."]
import json, os, sys, time, hashlib, re, unicodedata
sys.stdout.reconfigure(encoding='utf-8')
Y = os.path.dirname(os.path.abspath(__file__)); DF = os.path.join(Y, 'tarama', 'durum.json')
a = sys.argv[1:]
def al(n, z=True):
    if n in a: return a[a.index(n) + 1]
    if z: sys.exit('eksik: ' + n)
kurum, baslik, son, kaynak, gun, notu = al('--kurum'), al('--baslik'), al('--son'), al('--kaynak'), al('--gun'), al('--not', False)
if not re.fullmatch(r'\d{2}\.\d{2}\.\d{4}', son) or not re.fullmatch(r'\d{8}', gun): sys.exit('tarih biçimi yanlış')
def sade(s):
    s = s.replace('İ', 'i').replace('I', 'ı').lower().replace('ı', 'i')
    s = unicodedata.normalize('NFD', s)
    return re.sub(r'\s+', ' ', re.sub(r'[^a-z0-9 ]', ' ', ''.join(c for c in s if unicodedata.category(c) != 'Mn'))).strip()
ad = f'{kurum}: {baslik}'
kid = 'duyuru-' + sade(ad).replace(' ', '-')[:60] + '-' + hashlib.sha1(ad.encode()).hexdigest()[:8]
metin = (f'{kurum}:\n{baslik}\n\nSon başvuru tarihi: {son}\n\n'
         'Bu ilanın tam metni kurumun kendi sitesinde yayımlanmadı; tarih Strateji ve Bütçe Başkanlığı kamu ilanları listesinden alındı.\n'
         'Şartlar ve kontenjanlar ilanın aslında yazıyor; başvurmadan önce aşağıdaki resmî kaynaktan oku.'
         + (f'\n\n{notu}' if notu else ''))
kayit = {'id': kid, 'eklendi': int(time.time() * 1000), 'ad': ad, 'kaynak': kaynak, 'metin': metin, 'B': None, 'uyari': [], 'eksik': False, 'duyuru': True, 'tur': 'SBB kamu ilanı'}
json.dump({'json': json.dumps(kayit, ensure_ascii=False)}, open(os.path.join(Y, 'kayitlar', kid + '.json'), 'w', encoding='utf-8'), ensure_ascii=False)
durum = json.load(open(DF, encoding='utf-8'))
g, ay, yil = son.split('.')
durum['yuklu'][kid] = {'ad': 'sbb-' + kid, 'gun': gun, 'anahtar': sade(kurum), 'kurum': ad, 'son': f'{yil}-{ay}-{g}', 'url': kaynak}
json.dump(durum, open(DF, 'w', encoding='utf-8'), ensure_ascii=False, indent=0)
print('eklendi:', kid, '|', ad, '| son', son)
