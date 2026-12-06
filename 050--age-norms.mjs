// Values transcribed from the cited NIH/NASEM tables. These are food-intake
// references, never supplement doses. Arrays are male, female, pregnancy, lactation.
export const ages = ['0–6 месяцев','7–12 месяцев','1–3 года','4–8 лет','9–13 лет','14–18 лет','19–30 лет','31–50 лет','51–70 лет','71 год и старше']
  .map((name,index)=>({id:String(index),name,child:index<6,infant:index<2}));
export function addAgeNorms(details,sources,reviewedAt) {
  const rows = {};
  const put=(id,unit,child,teen,adult,pregnant,lactating,older=adult,oldest=older,type='RDA')=>{
    rows[id]={unit,values:[...child,teen,[...pair(adult),pregnant,lactating],[...pair(adult),pregnant,lactating],older,oldest],type};
  };
  const pair=x=>Array.isArray(x)?x:[x,x];
  put('vitamin-a','мкг RAE',[400,500,300,400,600],[900,700,750,1200],[900,700],770,1300);
  put('vitamin-b1','мг',[.2,.3,.5,.6,.9],[1.2,1,1.4,1.4],[1.2,1.1],1.4,1.4);
  put('vitamin-b2','мг',[.3,.4,.5,.6,.9],[1.3,1,1.4,1.6],[1.3,1.1],1.4,1.6);
  put('vitamin-b3','мг NE',[2,4,6,8,12],[16,14,18,17],[16,14],18,17);
  put('vitamin-b5','мг',[1.7,1.8,2,3,4],[5,5,6,7],5,6,7,5,5,'AI');
  put('vitamin-b6','мг',[.1,.3,.5,.6,1],[1.3,1.2,1.9,2],1.3,1.9,2,[1.7,1.5]);
  put('vitamin-b7','мкг',[5,6,8,12,20],[25,25,30,35],30,30,35,30,30,'AI');
  put('vitamin-b9','мкг DFE',[65,80,150,200,300],[400,400,600,500],400,600,500);
  put('vitamin-b12','мкг',[.4,.5,.9,1.2,1.8],[2.4,2.4,2.6,2.8],2.4,2.6,2.8);
  put('vitamin-c','мг',[40,50,15,25,45],[75,65,80,115],[90,75],85,120);
  put('vitamin-d','мкг',[10,10,15,15,15],[15,15,15,15],15,15,15,15,20);
  put('vitamin-e','мг α-токоферола',[4,5,6,7,11],[15,15,15,19],15,15,19);
  put('vitamin-k','мкг',[2,2.5,30,55,60],[75,75,75,75],[120,90],90,90,[120,90],[120,90],'AI');
  put('calcium','мг',[200,260,700,1000,1300],[1300,1300,1300,1300],1000,1000,1000,[1000,1200],1200);
  put('magnesium','мг',[30,75,80,130,240],[410,360,400,360],[400,310],350,310,[420,320]);
  rows.magnesium.values[7]=[420,320,360,320];
  put('phosphorus','мг',[100,275,460,500,1250],[1250,1250,1250,1250],700,700,700);
  put('potassium','мг',[400,860,2000,2300,[2500,2300]],[3000,2300,2600,2500],[3400,2600],2900,2800,[3400,2600],[3400,2600],'AI');
  put('sodium','мг',[110,370,800,1000,1200],[1500,1500,1500,1500],1500,1500,1500,1500,1500,'AI');
  put('chloride','г',[.18,.57,1.5,1.9,2.3],[2.3,2.3,2.3,2.3],2.3,2.3,2.3,2,1.8,'AI');
  put('iron','мг',[.27,11,7,10,8],[11,15,27,10],[8,18],27,9,8);
  put('zinc','мг',[2,3,3,5,8],[11,9,12,13],[11,8],11,12);
  put('copper','мкг',[200,220,340,440,700],[890,890,1000,1300],900,1000,1300);
  put('iodine','мкг',[110,130,90,90,120],[150,150,220,290],150,220,290);
  put('selenium','мкг',[15,20,20,30,40],[55,55,60,70],55,60,70);
  put('manganese','мг',[.003,.6,1.2,1.5,[1.9,1.6]],[2.2,1.6,2,2.6],[2.3,1.8],2,2.6,[2.3,1.8],[2.3,1.8],'AI');
  put('molybdenum','мкг',[2,3,17,22,34],[43,43,50,50],45,50,50);
  put('fluoride','мг',[.01,.5,.7,1,2],[3,3,3,3],[4,3],3,3,[4,3],[4,3],'AI');
  put('chromium','мкг',[.2,5.5,11,15,[25,21]],[35,24,29,44],[35,25],30,45,[30,20],[30,20],'Исторический AI');
  const profNames={'vitamin-a':'VitaminA','vitamin-b1':'Thiamin','vitamin-b2':'Riboflavin','vitamin-b3':'Niacin','vitamin-b5':'PantothenicAcid','vitamin-b6':'VitaminB6','vitamin-b7':'Biotin','vitamin-b9':'Folate','vitamin-b12':'VitaminB12','vitamin-c':'VitaminC','vitamin-d':'VitaminD','vitamin-k':'VitaminK','potassium':'Potassium','iron':'Iron','zinc':'Zinc','copper':'Copper','selenium':'Selenium','manganese':'Manganese','molybdenum':'Molybdenum','fluoride':'Fluoride','chromium':'Chromium'};
  const sodiumUrl='https://www.nationalacademies.org/news/sodium-and-potassium-dietary-reference-intake-values-updated-in-new-report';
  sources['sodium-nasem']={title:'NASEM · Sodium DRIs 2019',url:sodiumUrl,checkedAt:reviewedAt};
  const fmt=(v,u)=>String(v).replace('.',',')+' '+u;
  for(const [id,data] of Object.entries(rows)) {
    const ref=profNames[id]?'norms-'+id:id;
    if(profNames[id]) sources[ref]={title:'NIH ODS · Возрастные нормы '+profNames[id],url:'https://ods.od.nih.gov/factsheets/'+profNames[id]+'-HealthProfessional/',checkedAt:reviewedAt};
    const norms=details[id].norms;
    norms.sources=[id==='sodium'?'sodium-nasem':ref];
    norms.byAge=data.values.map((value,index)=>{
      const values=pair(value), unit=id==='vitamin-b3'&&index===0?'мг':data.unit;
      const type=index===0||(index===1&&!['iron','zinc'].includes(id)) ? (id==='chromium'?data.type:'AI') : data.type;
      const result={ageId:String(index),type,rows:[]};
      if(values[0]===values[1]) result.rows.push(['Для обоих полов',fmt(values[0],unit)]);
      else result.rows.push(['Мужской пол',fmt(values[0],unit)],['Женский пол',fmt(values[1],unit)]);
      if(values.length===4) result.rows.push(['Беременность',fmt(values[2],unit)],['Кормление грудью',fmt(values[3],unit)]);
      return result;
    });
    norms.note='Потребление за сутки из всех источников, не доза препарата. RDA — рекомендуемое, AI — адекватное потребление. NIH/NASEM (США); нормы стран могут различаться. Младенческие нормы не являются схемой добавления веществ к грудному молоку или смеси. Для недоношенных детей и при заболеваниях требуются индивидуальные рекомендации.';
    if(id==='sodium') norms.note+=' Здесь AI NASEM. WHO отдельно рекомендует взрослым менее 2000 мг натрия (5 г соли) в сутки; это ограничение, а не доза добавки.';
    if(id==='chromium') norms.note='Исторические AI NASEM 2001. Незаменимость хрома для здоровых людей не подтверждена; таблица не обосновывает назначение добавки детям или взрослым.';
    if(id==='vitamin-d') norms.note+=' 1 мкг D = 40 МЕ. Местные схемы профилактики могут отличаться от пищевой нормы.';
    if(id==='vitamin-c') norms.note+=' Курящим взрослым NIH указывает дополнительно 35 мг/сутки.';
  }
  details.sulfur.norms.byAge=ages.map(age=>({ageId:age.id,type:'Не установлена',rows:[['Пищевая сера','Отдельная норма не установлена']]}));
  details.sulfur.norms.note='Потребность в серосодержащих аминокислотах рассматривают в составе белкового питания; эта карточка не задаёт дозу серной добавки.';
}
