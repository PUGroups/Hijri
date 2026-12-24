import json,gzip,re,unicodedata,difflib,collections
R='/home/claude/HijriReminder/app/src/main/assets/'
def sk(w):
    w=unicodedata.normalize('NFD',w)
    w=re.sub(r'[\u0870-\u089F]','ا',w)
    w=''.join(c for c in w if unicodedata.category(c) not in('Mn','Lm','Nd','Me') and c not in '\u0640\u06DD۞۩\u00A0')
    return w.translate(str.maketrans({'ٱ':'ا','أ':'ا','إ':'ا','آ':'ا','ؤ':'و','ئ':'ى','ي':'ى','ۦ':'','ۥ':'','ء':'','ے':'ى','ۑ':'ى'}))
WAQF=('\u06D6','\u08CC')
def seq_from_texts(items):  # items: list of (sura, aya, text)
    by=collections.defaultdict(list)
    for s,a,t in items:
        for w in t.split():
            if re.fullmatch(r'[\u0660-\u0669\u06DD\u00A0۞]+',w): continue
            w=w.split('\u00A0')[0]
            by[int(s)].append((sk(w),any(x in w for x in WAQF),int(a)))
    return by
# v3 (app)
items=[];cur=[]
w=json.load(open('/home/claude/quran-ws/quran-text/data/mushaf/warsh.json'))
mt=w['mark_types']; wq={p for p,t in w['marks'] if mt[t]['kind']=='sah'}
A=w['ayah_starts']; S=w['surahs']; idx=0; v3=collections.defaultdict(list)
for su in S:
    for a in range(1,su['ayah_count']+1):
        st=A[idx]; en=A[idx+1] if idx+1<len(A) else len(w['words'])
        nx=[x for x in w['surah_starts'] if x>st]; en=min(en,nx[0]) if nx else en
        for p in range(st,en): v3[su['number']].append((sk(w['words'][p]),p in wq,a))
        idx+=1
v10=seq_from_texts([(r.split('\t')[2],r.split('\t')[3],r.split('\t')[4]) for r in gzip.open(R+'quran/warsh.tsv.gz','rt')])
qp=json.load(open('/home/claude/risan/quran-json/data/quranpedia/warsh.json'))
qpd=seq_from_texts([(v['chapter'],v['verse'],v['text']) for s in qp.values() for v in s])
fz=json.load(open('/home/claude/fawazahmed0/quran-api/editions/ara-quranwarsh.json'))['quran']
fzd=seq_from_texts([(v['chapter'],v['verse'],v['text']) for v in fz])
srcs={'v10':v10,'quranpedia':qpd,'fawaz_v8':fzd}
def align(base,other):
    m={}
    sm=difflib.SequenceMatcher(None,[x[0] for x in base],[x[0] for x in other],autojunk=False)
    for blk in sm.get_matching_blocks():
        for i in range(blk.size): m[blk.a+i]=other[blk.b+i][1]
    return m
res=collections.defaultdict(dict); stats={}
for name,src in srcs.items():
    dis=0; tot=0; un=0
    for s in range(1,115):
        m=align(v3[s],src[s])
        for i,(wd,f,a) in enumerate(v3[s]):
            if i not in m: un+=1; continue
            tot+=1
            if m[i]!=f: dis+=1; res[(s,a,i)][name]=m[i]
    stats[name]=(tot,dis,un)
    print(name,'aligned words',tot,'waqf disagreements with app',dis,'unaligned',un, 'source waqf total',sum(x[1] for s in src.values() for x in s))
json.dump({'stats':stats,'res':[[k[0],k[1],k[2],v3[k[0]][k[2]][0],v3[k[0]][k[2]][1],d] for k,d in sorted(res.items())]},open('/tmp/waqf_vote.json','w'),ensure_ascii=False)
# per-ayah counts to catch differences on words that could not be aligned
def cnt(src): 
    c=collections.Counter()
    for s,l in src.items():
        for wd,f,a in l: c[(s,a)]+=f
    return c
c3=cnt(v3); c10=cnt(v10)
known={(s,a) for s,a,*_ in [(k[0],k[1]) for k in res]}
extra=[(k,c10[k],c3[k]) for k in set(c3)|set(c10) if c3[k]!=c10[k]]
print('ayat with different waqf count v10 vs app:',sorted(extra))
print('v3 flags',sum(x[1] for l in v3.values() for x in l),'v10 flags',sum(x[1] for l in v10.values() for x in l))
print('v10 standalone-sign tokens',[(s,a) for s,l in v10.items() for (wd,f,a) in l if wd=='' ])
