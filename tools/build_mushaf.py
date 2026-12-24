import json,gzip,sys,unicodedata,re,collections
SRC='/home/claude/quran-ws/quran-text/data/mushaf/'
OUT='/home/claude/HijriReminder/app/src/main/assets/mushaf/'
import os; os.makedirs(OUT,exist_ok=True)
AR_DIG='٠١٢٣٤٥٦٧٨٩'
def ar(n): return ''.join(AR_DIG[int(c)] for c in str(n))
report={}
for key in ['hafs','warsh']:
    w=json.load(open(SRC+key+'.json'))
    W=w['words']; N=len(W)
    assert N==w['mushaf']['word_count']
    mt=w['mark_types']
    before=collections.defaultdict(list); after=collections.defaultdict(list)
    for pos,ti in w['marks']:
        (before if mt[ti]['side']=='before' else after)[pos].append(mt[ti]['sign'])
    # ayah end positions -> (sura, aya)
    A=w['ayah_starts']; S=w['surahs']
    ayah_of=[None]*N; endmap={}
    idx=0
    for su in S:
        for a in range(1,su['ayah_count']+1):
            st=A[idx]; en=A[idx+1] if idx+1<len(A) else N
            if idx+1<len(A) and su['number']!=0:
                pass
            # end of ayah: clip at next surah start
            nxt=[x for x in w['surah_starts'] if x>st]
            if nxt: en=min(en,nxt[0])
            for p in range(st,en): ayah_of[p]=(su['number'],a)
            endmap[en-1]=(su['number'],a); idx+=1
    def render(p):
        s=W[p]+''.join(after[p])
        if before[p]: s=' '.join(before[p])+' '+s
        if p in endmap: s+='\u00A0\u06DD'+ar(endmap[p][1])
        return s
    PS=w['page_starts']; LS=w['line_starts']; SS=set(w['surah_starts'])
    sura_at={st:S[i] for i,st in enumerate(w['surah_starts'])}
    BASM=' '.join(W[i]+''.join(after[i]) for i in range(4))
    lines=[]; bad=[]
    li=0
    for pg in range(len(PS)):
        pst=PS[pg]; pen=PS[pg+1] if pg+1<len(PS) else N
        rows=[]
        while li<len(LS) and LS[li]<pen:
            lst=LS[li]; len_=LS[li+1] if li+1<len(LS) else N
            assert lst>=pst
            if lst in SS:
                su=sura_at[lst]; rows.append(('S',str(su['number'])))
                if su['number']!=1 and su['has_basmalah']: rows.append(('B',BASM))
            rows.append(('A',' '.join(render(p) for p in range(lst,len_)), lst, len_))
            li+=1
        if len(rows)!=15 and pg+1>2: bad.append((pg+1,len(rows)))
        for r in rows: lines.append((pg+1,)+r)
    # sura headers at page end? a sura may begin at next page's top while its header sits on previous page: detect
    # verify every word exactly once in order
    seq=[p for l in lines if l[1]=='A' for p in range(l[3],l[4])]
    assert seq==list(range(N)),'word coverage'
    juz={}
    JS=w['juz_starts']
    def juz_of(p):
        j=0
        for i,x in enumerate(JS):
            if x<=p: j=i+1
        return j
    with gzip.open(OUT+key+'.tsv.gz','wt',encoding='utf-8') as f:
        for l in lines:
            if l[1]=='A':
                f.write(f"{l[0]}\tA\t{juz_of(l[3])}\t{ayah_of[l[3]][0] if ayah_of[l[3]] else 1}\t{l[2]}\n")
            elif l[1]=='S': f.write(f"{l[0]}\tS\t\t{l[2]}\t\n")
            else: f.write(f"{l[0]}\tB\t\t\t{l[2]}\n")
    # sura first page
    sp={}
    for l in lines:
        if l[1]=='S' and int(l[2]) not in sp: sp[int(l[2])]=l[0]
    sajda=[ayah_of[pos] for pos,ti in w['marks'] if mt[ti]['kind']=='sajdah']
    report[key]=dict(words=N, ayat=len(A), pages=len(PS), lines=len(lines), bad_pages=bad, sajda=sajda, sura_pages=sp,
        div=sum(1 for _,ti in w['marks'] if mt[ti]['kind']=='division'))
    json.dump({'ayah':{f'{k[0]}:{k[1]}':'' for k in endmap.values()}},open('/dev/null','w'))
    # rebuilt ayah text for cross-check
    at=collections.defaultdict(list)
    for p in range(N):
        if ayah_of[p]: at[ayah_of[p]].append(W[p])
    json.dump({f'{k[0]}:{k[1]}':' '.join(v) for k,v in at.items()},open(f'/tmp/rebuilt_{key}.json','w'),ensure_ascii=False)
# سجدتا الانشقاق والعلق في ورش: صفحتان معروفتان يستعملهما زر 11/13 في التطبيق
wr=[l for l in gzip.open(OUT+'warsh.tsv.gz','rt') if '\u06E9' in l]
pages={int(l.split('\t')[0]):int(l.split('\t')[3]) for l in wr}
assert len(wr)==13 and pages[589]==84 and pages[598]==96 and sum(1 for l in wr if l.startswith(('589\t','598\t')))==2, pages
json.dump(report,open('/tmp/mushaf_report.json','w'),ensure_ascii=False)
for k,v in report.items():
    print(k,{x:v[x] for x in ['words','ayat','pages','lines','bad_pages','div']}); print('  sajda',len(v['sajda']),v['sajda'])
with open(OUT+'suras.tsv','w') as f:
    for s in range(1,115): f.write(f"{s}\t{report['hafs']['sura_pages'][s]}\t{report['warsh']['sura_pages'][s]}\n")
