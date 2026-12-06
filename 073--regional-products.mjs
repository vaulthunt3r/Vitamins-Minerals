// A dated catalogue snapshot, not a stock feed or a prescribing system.
export function addRegionalProducts(products, sources) {
  const checkedAt = '2026-11-23';
  const reference = (id, title, url) => {
    sources[id] = {title, url, checkedAt};
    return id;
  };
  const add = (record, url, compositionRef = '') => {
    const source = reference('regional-' + record.id, record.market + ' · ' + record.name, url);
    products.push({route:'oral', evidenceType:'regional-listing', checkedAt,
      source, compositionSource:compositionRef || source, ...record});
  };
  const medicineAge = 'Возрастные ограничения и способ применения сверяют по инструкции именно этой формы. Состав упаковки не является назначенной дозой.';
  const pharmacyStatus = 'Найдена украинская аптечная карточка с описанием этой упаковки. Остаток в выбранной аптеке не подтверждён.';
  const ua = (id, name, nutrients, path, composition, note, company, ageNote = medicineAge) => add({
    id, name, nutrients, regions:['ua'], kind:'Лекарственное средство', market:'Украина · Бажаємо здоров’я',
    composition, note, company, ageNote, marketEvidence:'pharmacy-card', status:pharmacyStatus
  }, 'https://apteka.net.ua/drugs/' + path);

  ua('magne-b6-ua','Магне B6 · 60 таблеток 48 мг + 5 мг',['magnesium','vitamin-b6'],
    'mahne-v6-no60-tabl',
    'В 1 таблетке: магний 48 мг из 470 мг лактата дигидрата; пиридоксина гидрохлорид 5 мг.',
    'Обычные таблетки в оболочке. У версий Форте, Антистресс и раствора другой состав.',
    'В инструкции: Opella Healthcare Hungary, Венгрия, и Sanofi Winthrop Industrie, Франция; сверить свою упаковку.',
    'Украинская инструкция: от 6 лет, масса тела более 20 кг. Количество таблеток определяют отдельно по показаниям.');
  ua('iodomarin-ua','Йодомарин 200 · 50 таблеток',['iodine'],
    'yodomaryn-tabletky-200-mkh-no50',
    'В таблетке: калия йодид 262 мкг, что соответствует 200 мкг йодида.',
    'Калий и магний в названиях солей и вспомогательных веществ не делают средство добавкой этих минералов.',
    'Berlin-Chemie AG, Германия · данные украинской инструкции.');
  ua('maltofer-drops-ua','Мальтофер · капли 50 мг/мл, 30 мл',['iron'],
    'maltofer-krapli-50-mhml-flakon-30-ml',
    'Железо в полимальтозном комплексе гидроксида железа (III); концентрация капель 50 мг железа в 1 мл.',
    'Именно капли для приёма внутрь. Концентрация не переносится на сироп или жевательные таблетки.',
    'Vifor (International), Швейцария · по украинской аптечной карточке.');
  ua('calcium-d3-ua','Кальций-D3 Никомед · апельсин, 50 жевательных таблеток',['calcium','vitamin-d'],
    'kaltsiy-d3-nikomed-tabletky-dlya-zhuvannya-z-apelsynovym-smakom-no50',
    'В таблетке: кальций 500 мг из 1250 мг карбоната; D3 5 мкг (200 МЕ).',
    'Обычная форма, не Форте. Магния стеарат и компоненты концентрата D3 не включены в список активных нутриентов.',
    'В аптечной карточке указаны Такеда и Норвегия; актуального изготовителя сверяют на упаковке.');
  ua('totema-ua','Тотема · раствор внутрь, 20 ампул по 10 мл',['iron','manganese','copper'],
    'totema-rozchyn-ampuly-10-ml-no20',
    'В ампуле 10 мл: железо 50 мг, марганец 1,33 мг и медь 0,7 мг в форме глюконатов.',
    'Ампула содержит питьевой раствор. Это не инъекционная форма и не универсальный комплекс минералов.',
    'Innothera Chouzy, Франция · по украинской инструкции.');
  ua('aquadetrim-ua','Аквадетрим Витамин D3 · водный раствор, 10 мл',['vitamin-d'],
    'akvadetrym-vitamin-d3-rozchyn-vodnyy-flakon-10-ml',
    'Холекальциферол 15 000 МЕ/мл. Инструкция этой формы указывает приблизительно 500 МЕ в капле.',
    'Количество МЕ в капле относится к этой форме и её капельнице; оно не задаёт суточную дозу.',
    'POLPHARMA S.A., подразделение Medana, Польша · по украинской инструкции.');

  const supplierStatus = 'Подтверждена карточка белорусского поставщика. Наличие в конкретной аптеке не проверено.';
  const by = (id, name, nutrients, path, composition, note, ageNote) => add({
    id, name, nutrients, regions:['by'], kind:'БАД', market:'Беларусь · Olimp / Мостмед',
    composition, note, ageNote, company:'Olimp Laboratories, Польша · белорусский каталог представителя Мостмед',
    marketEvidence:'supplier-card', status:supplierStatus
  }, 'https://olimp-labs.by/' + path);
  by('chela-mag-by','Хела-Маг B6 Форте · 90 капсул',['magnesium','vitamin-b6'],
    'catalog/magnij/tproduct/864623755-307350085352-hela-mag-b6-forte-90-kaps',
    'В капсуле по таблице активных компонентов: магний 250 мг и B6 2 мг. В составе указан бисглицинат магния.',
    'Состав относится к капсулам Форте. На другие продукты Хела-Маг, включая питьевые формы, он не переносится.',
    'Белорусская страница описывает применение для лиц старше 18 лет.');
  by('chela-ferr-by','Хела-ФЕРР Форте · капсулы',['iron','vitamin-c','vitamin-b6','vitamin-b9','vitamin-b12'],
    'chela-ferr-forte',
    'В капсуле: железо 28 мг, C 40 мг, B6 1,4 мг, фолиевая кислота 400 мкг и B12 2,5 мкг. Железо — в форме бисглицината.',
    'БАД с несколькими активными компонентами; магниевые соли жирных кислот — вспомогательный ингредиент.',
    'На странице указано ограничение для лиц моложе 18 лет; особенности беременности и кормления сверяют отдельно.');
  by('chela-zinc-by','Хела-Цинк · капсулы',['zinc'],
    'chela-zinc',
    'В капсуле: цинк 15 мг в форме бисглицината.',
    'Число относится к цинку, а не массе капсулы. Наличие добавки в каталоге не является рекомендацией лечения инфекции.',
    'Страница отдельно называет взрослых и мальчиков старше 11 лет. Это условие не распространяется автоматически на всех детей.');
  by('selenium-by','Olimp Селен 110 мкг · 120 таблеток',['selenium'],
    'selen110mkg',
    'В таблетке: селен 110 мкг; источник — L-селенометионин.',
    'У этой упаковки 110 мкг в таблетке. Содержание селена у других брендов и версий может отличаться.',
    'Белорусская страница описывает применение для лиц старше 18 лет.');
  by('gold-b-by','Голд-Вит B Форте · 60 таблеток',
    ['vitamin-b1','vitamin-b2','vitamin-b3','vitamin-b5','vitamin-b6','vitamin-b7','vitamin-b9','vitamin-b12'],
    'gold-vit-v-forte',
    'В таблетке: B1 2,8 мг; B2 4,2 мг; ниацин 32 мг; B5 12 мг; B6 4,2 мг; биотин 100 мкг; фолиевая кислота 400 мкг; B12 5 мкг.',
    'Кальций, магний, натрий, калий и железо в названиях вспомогательных ингредиентов не добавлены к активному составу.',
    'Возрастное разрешение сверяют по маркировке конкретной упаковки; карточка не подтверждает применимость ребёнку.');
  const maltoferByRef = reference('regional-maltofer-by-composition','iMedica · состав капель Мальтофер',
    'https://imedica.by/enciklopedia/lekarstva/instrukcia_maltofer_2077');
  add({id:'maltofer-drops-by', name:'Мальтофер · капли, 30 мл', kind:'Лекарственное средство',
    market:'Беларусь · iMedica, Минск', nutrients:['iron'], regions:['by'],
    composition:'В описании капель: железо 50 мг/мл в составе полимальтозного комплекса гидроксида железа (III).',
    note:'Форма и упаковка взяты из карточки Минска; состав капель — из отдельного справочного описания. Актуальную инструкцию сверяют при получении упаковки.',
    company:'Вифор, Швейцария · по белорусской карточке.', ageNote:medicineAge,
    marketEvidence:'unavailable', status:'На проверенной странице для Минска указано «нет в продаже». Это не вывод об отсутствии во всей Беларуси.'
  }, 'https://imedica.by/poisk-lekarstv-i-tabletok/maltofer-kapli-30ml-n1-vifor-shvejtsariya_4252_v-minske', maltoferByRef);

}
