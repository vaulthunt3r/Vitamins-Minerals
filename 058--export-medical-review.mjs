import { readFile, writeFile, mkdir } from 'node:fs/promises';
import { createHash } from 'node:crypto';
import { dirname, resolve } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const project = resolve(dirname(fileURLToPath(import.meta.url)), '..');
export const escapeHtml = value => String(value).replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
export const sha256 = value => createHash('sha256').update(value).digest('hex');
const part = value => String(value).replace(/~/g, '~0').replace(/\//g, '~1');
export const nodeId = path => `p-${Buffer.from(path).toString('base64url')}`;
const labels = {
  purpose:'Для чего нужен', intake:'Как правильно принимать', norms:'Нормы потребления', deficiency:'Нехватка: симптомы и последствия',
  foods:'Продукты питания', forms:'Формы и состав препаратов', losses:'Что мешает усвоению и увеличивает потери', synergy:'Сочетания и взаимодействия', facts:'Практические факты',
  text:'Текст', sources:'Источники', reviewedAt:'Дата редакционной проверки источников', checkedAt:'Дата проверки источника', roleStatus:'Статус роли', roles:'Функции',
  id:'Идентификатор', title:'Заголовок', interpretation:'Практическое значение', guide:'Подробные пояснения', rules:'Правила', ageIds:'Возрастные группы',
  type:'Тип нормы', rows:'Значения', note:'Примечание', byAge:'Нормы по возрастам', ageId:'Возрастная группа', context:'Контекст', unit:'Единица измерения',
  tableNote:'Пояснение к таблице', entries:'Пищевые примеры', name:'Название', portion:'Порция', label:'Обозначение', massGrams:'Масса в граммах',
  originalMass:'Масса в исходных единицах', originalMassUnit:'Исходная единица массы', amount:'Количество в порции', min:'Минимум', max:'Максимум', per100g:'На 100 г',
  comparison:'Что известно о различиях', labelCheck:'Что проверить на упаковке', factors:'Факторы', kind:'Тип', mechanism:'Механизм', effect:'Что происходит',
  importance:'Когда и насколько важно', action:'Что можно сделать', combinations:'Сочетания', nutrients:'Вещества', points:'Пояснения', tips:'Факты',
  practice:'На практике', evidenceNote:'Ограничения данных', ageNotes:'Возрастные пояснения', group:'Группа', alternatives:'Другие возможные причины',
  links:'Связи с веществами', nutrientId:'Вещество', explanation:'Пояснение связи', source:'Источник', urgency:'Срочное сообщение', aliases:'Синонимы для поиска',
  hint:'Подсказка', questions:'Уточнения', prompt:'Вопрос', multiple:'Множественный выбор', options:'Варианты', contextSources:'Источники других причин',
  childOnly:'Только детский профиль', market:'Регион и площадка', regions:'Регионы', status:'Статус доступности', compositionSource:'Источник состава',
  composition:'Состав', ageNote:'Возрастные ограничения', company:'Производитель / представитель', route:'Способ применения', evidenceType:'Тип подтверждения',
  marketEvidence:'Основание региональной записи', observedCities:'Города из источника', child:'Детская группа', infant:'Младенческая группа', code:'Обозначение',
  subtitle:'Подзаголовок', summary:'Краткое описание', url:'Ссылка', schemaVersion:'Версия схемы', scope:'Границы справочника'
};

/** All source fields are retained, including legacy summaries and age applicability. */
export function renderReview(catalog, knowledge, snapshot) {
  const leaves = [];
  const sources = knowledge.sources;
  const nutrients = new Map(catalog.items.map(n => [n.id, n.name]));
  const ages = new Map(knowledge.ages.map(a => [a.id, a.name]));
  const regions = new Map(knowledge.regions.map(r => [r.id, r.name]));
  const safeUrl = url => { try { const u=new URL(url); return ['https:','http:'].includes(u.protocol) ? escapeHtml(u.href) : null; } catch { return null; } };
  function scalar(value, path, key) {
    leaves.push({path, value});
    const raw = value === null ? 'null' : String(value);
    const displayed = raw === '' ? '<i>Пустое значение</i>' : escapeHtml(raw);
    let result = `<span data-field="${escapeHtml(path)}" data-value="${escapeHtml(JSON.stringify(value))}">${displayed}</span>`;
    if (['sources','source','compositionSource','contextSources'].includes(key) && typeof value === 'string' && value) {
      if (!sources[value]) throw new Error(`Unknown source at ${path}: ${value}`);
      result += ` — <a href="#${nodeId('knowledge.json#/sources/'+part(value))}">${escapeHtml(sources[value].title)}</a>`;
    }
    if (key === 'url') {
      const url=safeUrl(value);
      if (url) result += ` <a href="${url}" target="_blank" rel="noopener noreferrer">Открыть источник ↗</a>`;
    }
    if (['ageIds','ageId'].includes(key) && ages.has(value)) result += ` — ${escapeHtml(ages.get(value))}`;
    if (key === 'regions' && regions.has(value)) result += ` — ${escapeHtml(regions.get(value))}`;
    if (['nutrients','nutrientId'].includes(key) && nutrients.has(value)) result += ` — <a href="#card-${escapeHtml(value)}">${escapeHtml(nutrients.get(value))}</a>`;
    return `<div class="value" id="${nodeId(path)}">${result}<a class="locator" href="#${nodeId(path)}" title="${escapeHtml(path)}" aria-label="Адрес пункта: ${escapeHtml(path)}">¶</a></div>`;
  }
  function render(value, path, key='') {
    if (value === null || typeof value !== 'object') return scalar(value,path,key);
    if (Array.isArray(value)) {
      if (!value.length) return '<p class="muted">Список пуст.</p>';
      if (key === 'rows') return `<table><caption>Группа и суточное потребление</caption><thead><tr><th>Группа</th><th>Значение</th></tr></thead><tbody>${value.map((row,i)=>`<tr>${row.map((v,j)=>`<td>${render(v,`${path}/${i}/${j}`)}</td>`).join('')}</tr>`).join('')}</tbody></table>`;
      return `<ol class="entries">${value.map((v,i)=>`<li>${render(v,`${path}/${i}`,key)}</li>`).join('')}</ol>`;
    }
    return `<dl>${Object.entries(value).map(([key,v])=>`<div class="field ${['id','checkedAt','reviewedAt'].includes(key)?'meta':''}"><dt>${escapeHtml(labels[key]||key)}</dt><dd>${render(v,`${path}/${part(key)}`,key)}</dd></div>`).join('')}</dl>`;
  }
  function section(title, value, path, open=false) {
    const anchor=nodeId(path)+(value===null||typeof value!=='object'?'-section':'');
    return `<details class="section" id="${anchor}" ${open?'open':''}><summary>${escapeHtml(title)}</summary><p class="address">Адрес раздела: <code>${escapeHtml(path)}</code></p>${render(value,path)}</details>`;
  }
  const cards=catalog.items.map((n,i)=>`<article class="review-item" id="card-${escapeHtml(n.id)}" data-kind="cards" data-name="${escapeHtml(n.name+' '+n.code+' '+n.aliases.join(' '))}"><h2>${escapeHtml(n.name)} <small>${escapeHtml(n.code)}</small></h2>${section('Краткая карточка и поиск',n,`nutrients.json#/items/${i}`)}${Object.entries(knowledge.details[n.id]).map(([key,v])=>section(labels[key]||key,v,`knowledge.json#/details/${part(n.id)}/${part(key)}`)).join('')}</article>`).join('');
  const symptoms=knowledge.symptoms.map((s,i)=>`<article class="review-item" id="symptom-${escapeHtml(s.id)}" data-kind="symptoms" data-name="${escapeHtml(s.name+' '+s.aliases.join(' '))}"><h2>${escapeHtml(s.name)}${s.urgency?' <span class="urgent">Срочный признак</span>':''}</h2>${section('Симптом, уточнения и связи',s,`knowledge.json#/symptoms/${i}`)}</article>`).join('');
  const products=knowledge.products.map((p,i)=>`<article class="review-item" id="product-${escapeHtml(p.id)}" data-kind="products" data-name="${escapeHtml(p.name+' '+p.market)}"><h2>${escapeHtml(p.name)}</h2>${section('Состав, ограничения и региональные основания',p,`knowledge.json#/products/${i}`)}</article>`).join('');
  const sourceList=Object.entries(sources).map(([id,s])=>`<article class="review-item" data-kind="sources" data-name="${escapeHtml(s.title+' '+id)}"><h2>${escapeHtml(s.title)}</h2>${section('Ссылка и дата',s,`knowledge.json#/sources/${part(id)}`)}</article>`).join('');
  const metadata=`<article class="review-item" id="metadata" data-kind="metadata" data-name="Возраст Регионы Границы справочника"><h2>Возраст, регионы и границы базы</h2>${section('Возрастные группы',knowledge.ages,'knowledge.json#/ages')}${section('Регионы',knowledge.regions,'knowledge.json#/regions')}${Object.entries(knowledge).filter(([k])=>!['details','sources','symptoms','products','ages','regions'].includes(k)).map(([k,v])=>section(labels[k]||k,v,`knowledge.json#/${part(k)}`)).join('')}${Object.entries(catalog).filter(([k])=>k!=='items').map(([k,v])=>section('Каталог: '+(labels[k]||k),v,`nutrients.json#/${part(k)}`)).join('')}</article>`;
  const toc=catalog.items.map(n=>`<a href="#card-${escapeHtml(n.id)}">${escapeHtml(n.name)}</a>`).join('');
  const html=`<!doctype html><html lang="ru"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; img-src 'none'; base-uri 'none'; form-action 'none'">
<title>Материалы для медицинской рецензии — ${escapeHtml(snapshot.version)}</title>
<style>
:root{color-scheme:light;font-family:system-ui,sans-serif;color:#23352e;background:#f5f7f3;line-height:1.6}*{box-sizing:border-box}body{margin:0}header,main{max-width:1020px;margin:auto;padding:28px}header{padding-bottom:10px}h1{font-size:30px;line-height:1.2}h2{font-size:24px;line-height:1.35;margin-top:0}h2 small{font-weight:400;color:#596d63}h3{margin-bottom:6px}a{color:#235c4a;overflow-wrap:anywhere}button,input,select{font:inherit;padding:10px 12px;border:1px solid #a9b9ad;border-radius:6px;background:white;color:inherit;max-width:100%}button,summary{cursor:pointer}button:focus-visible,a:focus-visible,summary:focus-visible{outline:3px solid #2e725c;outline-offset:3px}label{display:block;font-weight:600}.controls{display:flex;flex-wrap:wrap;gap:14px;align-items:end;margin:24px 0}.controls input{width:310px}.notice{border-left:4px solid #a36425;background:#fff3df;padding:14px 18px}.toc{display:grid;grid-template-columns:repeat(auto-fit,minmax(155px,1fr));gap:4px 18px}.review-item{background:white;padding:24px;margin-bottom:24px;border:1px solid #d9e1d8;border-radius:8px}.section{border-top:1px solid #d9e1d8;padding:12px 0}.section>summary{font-weight:700;font-size:18px}.section[open]>summary{margin-bottom:16px}.field{margin:12px 0}.field>dt{font-weight:650;font-size:14px;color:#50675b}.field>dd{margin:3px 0 14px 14px}.field dd dl{border-left:2px solid #e4ebe2;padding-left:16px}.entries{padding-left:22px}.entries>li{padding-left:4px;margin-bottom:10px}.entries>li+li{border-top:1px solid #e4ebe2;padding-top:8px}.meta{font-size:13px;color:#596d63}.value{overflow-wrap:anywhere;white-space:pre-wrap}.locator{font-size:13px;color:#66776d;text-decoration:none;margin-left:8px}.address,.muted{font-size:13px;color:#596d63}.address code{overflow-wrap:anywhere}.urgent{display:inline-block;background:#fff0e8;color:#963b25;font-size:13px;padding:3px 8px;border-radius:4px}table{width:100%;border-collapse:collapse;margin:10px 0}caption{text-align:left;font-size:14px}th,td{text-align:left;border:1px solid #ccd9ca;padding:8px;vertical-align:top}th{background:#f2f5ef}.value:target{background:#fff1bc;outline:2px solid #cfab3b;scroll-margin-top:25px}[hidden]{display:none!important}footer{margin-top:24px;font-size:13px;color:#596d63}@media(max-width:600px){header,main{padding:16px}.review-item{padding:14px}h1{font-size:25px}.field>dd{margin-left:4px}.field dd dl{padding-left:8px}.controls>*{width:100%}}@media print{body{background:white}header,main{max-width:none;padding:0}.controls,.toc,.locator,.print-help{display:none}.review-item{break-before:page;border:0;padding:0}summary{font-weight:bold}a{color:inherit}h2,summary,dt{break-after:avoid}table{break-inside:avoid}}
</style></head><body><header><p>Витамины и минералы · версия ${escapeHtml(snapshot.version)}</p><h1>Материалы для медицинской рецензии</h1>
<p class="notice"><strong>Статус: рецензия специалиста ещё не проведена.</strong> Это выгрузка текущей базы для проверки. Даты проверки источников внутри карточек относятся к редакционной работе, а не к медицинскому заключению.</p>
<p>${catalog.items.length} веществ · ${knowledge.symptoms.length} симптомов · ${knowledge.products.length} аптечных примеров · ${Object.keys(sources).length} источников.</p>
<details class="section" open><summary>Как работать с материалами</summary><ol><li>Выберите вещество или тип записей. Раскройте нужный раздел. Поиск ниже ищет по названиям и синонимам; для поиска внутри текста раскройте разделы и используйте Ctrl+F.</li><li>Выгрузка сохраняет все исходные поля: краткие описания, подробности, все возраста и служебные ограничения. Это редакционный документ; экран приложения показывает только подходящие выбранному возрасту пункты.</li><li>Знак ¶ у каждого значения даёт точный адрес. Нажмите его: адрес появится ниже. Скопируйте адрес и заполните <a href="feedback-template.txt">шаблон замечаний</a>. Описание проблемы, предложенный текст и источник позволяют внести проверяемую правку.</li><li>Отдельно укажите проверенные разделы, квалификацию и дату рецензии. Отсутствие замечаний к части текста не означает проверки всей базы.</li><li>Материалы читаются без сети. Интернет нужен только при переходе на внешний источник. Проверяются текст, возрастная применимость, нормы и единицы, условия связей симптомов, срочные сообщения и ограничения препаратов.</li></ol><p class="print-help">Для печати сначала выберите нужные записи и нажмите «Раскрыть показанные разделы». Печатаются только показанные записи.</p></details>
<p id="selected-path" class="address" aria-live="polite">Адрес пункта: ещё не выбран.</p>
<nav class="toc" aria-label="Вещества">${toc}</nav>
<div class="controls"><div><label for="category">Тип записей</label><select id="category"><option value="cards">Вещества</option><option value="symptoms">Симптомы</option><option value="products">Аптечные примеры</option><option value="sources">Источники</option><option value="metadata">Возраст и регионы</option><option value="all">Всё</option></select></div><div><label for="query">Название или синоним</label><input id="query" type="search" placeholder="Например: железо, усталость"></div><button id="expand" type="button">Раскрыть показанные разделы</button><button id="collapse" type="button">Свернуть разделы</button></div><p id="count" role="status"></p><noscript><p>JavaScript отключён: все записи доступны ниже; разделы раскрываются вручную.</p></noscript></header>
<main>${cards}${symptoms}${products}${sourceList}${metadata}<footer>Версия снимка: ${escapeHtml(snapshot.snapshotId)}. Исходные файлы и SHA-256 находятся в manifest.json. Тексты и числовые значения перенесены без редакционных изменений; полная точность чисел сохранена.</footer></main>
<script>
const items=[...document.querySelectorAll('.review-item')], category=document.querySelector('#category'), query=document.querySelector('#query');
const norm=s=>s.toLocaleLowerCase('ru').replace(/ё/g,'е').trim();
function filter(){let count=0;for(const item of items){item.hidden=(category.value!=='all'&&item.dataset.kind!==category.value)||!norm(item.dataset.name).includes(norm(query.value));if(!item.hidden)count++}document.querySelector('#count').textContent='Показано записей: '+count;}
category.addEventListener('change',filter);query.addEventListener('input',filter);
document.querySelector('#expand').addEventListener('click',()=>items.filter(i=>!i.hidden).forEach(i=>i.querySelectorAll('details').forEach(d=>d.open=true)));
document.querySelector('#collapse').addEventListener('click',()=>items.filter(i=>!i.hidden).forEach(i=>i.querySelectorAll('details').forEach(d=>d.open=false)));
function followAnchor(){const target=document.getElementById(location.hash.slice(1));if(!target)return;const article=target.closest('.review-item');if(article){category.value=article.dataset.kind;query.value='';filter()}let parent=target;while(parent){if(parent.tagName==='DETAILS')parent.open=true;parent=parent.parentElement}const field=target.querySelector('[data-field]');if(field)document.querySelector('#selected-path').textContent='Адрес пункта: '+field.dataset.field;requestAnimationFrame(()=>target.scrollIntoView());}
window.addEventListener('hashchange',followAnchor);filter();followAnchor();
document.addEventListener('click',event=>{const link=event.target.closest('a[href^="#"]');if(link&&link.hash===location.hash){event.preventDefault();followAnchor();}});
</script></body></html>`;
  return {html,leaves};
}

export async function exportReview(destination) {
  const [catalogBytes,knowledgeBytes,manifestXml] = await Promise.all([
    readFile(resolve(project,'app/src/main/assets/nutrients.json')),
    readFile(resolve(project,'app/src/main/assets/knowledge.json')),
    readFile(resolve(project,'app/src/main/AndroidManifest.xml'),'utf8')
  ]);
  const version=manifestXml.match(/android:versionName="([^"]+)"/)?.[1];
  if(!version)throw new Error('Missing app version');
  const apkPath=resolve(project,`artifacts/vitamins-minerals-${version}.apk`);
  const apkBytes=await readFile(apkPath);
  const catalog=JSON.parse(catalogBytes),knowledge=JSON.parse(knowledgeBytes);
  const snapshot={version,snapshotId:`${version}-${sha256(Buffer.concat([catalogBytes,knowledgeBytes])).slice(0,16)}`};
  const {html,leaves}=renderReview(catalog,knowledge,snapshot);
  const output=destination?resolve(destination):resolve(project,`artifacts/medical-review-${snapshot.snapshotId}`);
  await mkdir(output,{recursive:true});
  const template=`МЕДИЦИНСКАЯ РЕЦЕНЗИЯ — ${snapshot.snapshotId}\n\nСтатус: не проведена (заполняет рецензент).\nИмя и специализация:\nДата:\nПроверенные разделы / возрастные группы:\nНепроверенные разделы:\n\nДля каждого замечания скопируйте этот блок:\n\nАдрес пункта (знак ¶ в review.html):\nИсходная формулировка или значение:\nЗамечание и его обоснование:\nВозможное влияние ошибки:\nПредлагаемая формулировка / значение:\nИсточник, раздел / страница и дата обращения:\nПрименимость по возрасту и условиям:\n\nИтог по проверенному объёму (заполняет рецензент):\n\nПакет является выгрузкой, а не медицинским заключением. Замечания не применяются автоматически к приложению.\n`;
  // A reviewer may have filled in the template. Never erase their comments on re-export.
  try {
    const existing=await readFile(resolve(output,'feedback-template.txt'),'utf8');
    if(existing!==template)throw new Error('Feedback template was edited; choose a new output folder to preserve reviewer comments.');
  } catch(error) {if(error.code!=='ENOENT')throw error;}
  const outputs={'review.html':html,'feedback-template.txt':template,'nutrients.json':catalogBytes,'knowledge.json':knowledgeBytes};
  const manifest={...snapshot,specialistMedicalReview:false,appApk:{file:`vitamins-minerals-${version}.apk`,sha256:sha256(apkBytes)},counts:{nutrients:catalog.items.length,symptoms:knowledge.symptoms.length,urgentSymptoms:knowledge.symptoms.filter(s=>s.urgency).length,products:knowledge.products.length,sources:Object.keys(knowledge.sources).length,ageGroups:knowledge.ages.length,scalarFields:leaves.length},files:Object.fromEntries(Object.entries(outputs).map(([name,bytes])=>[name,{sha256:sha256(bytes),bytes:Buffer.byteLength(bytes)}]))};
  for(const [name,bytes] of Object.entries(outputs)) await writeFile(resolve(output,name),bytes);
  await writeFile(resolve(output,'manifest.json'),JSON.stringify(manifest,null,2)+'\n');
  return {output,manifest};
}
if(process.argv[1]&&import.meta.url===pathToFileURL(resolve(process.argv[1])).href){
  const result=await exportReview(process.argv[2]);console.log(JSON.stringify({output:result.output,...result.manifest.counts},null,2));
}
