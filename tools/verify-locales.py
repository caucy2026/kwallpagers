import json,re,xml.etree.ElementTree as E
from pathlib import Path
root=Path(__file__).resolve().parents[1]
locales=json.loads((root/'docs/LOCALES.json').read_text())
assert len(locales)==54 and len({x['tag'] for x in locales})==54
reference=E.parse(root/'res/values/strings.xml').getroot()
keys={x.attrib['name'] for x in reference.findall('string')}
for locale in locales:
    xml=E.parse(root/'res'/locale['resource']/'strings.xml').getroot()
    strings={x.attrib['name']:x.text for x in xml.findall('string')}
    assert set(strings)==keys,locale
    assert all(strings.values()),locale
    assert re.findall(r'%[^ ]*',strings['theme_count'])==['%1$d'],locale
    for name in ['theme_titles','theme_stories']:
        items=xml.find("string-array[@name='%s']"%name).findall('item')
        assert len(items)==30 and all(x.text for x in items),(locale,name)
    if locale['tag'] not in ['en','zh-Hans','zh-Hant']:
        assert strings['page_subtitle'] != reference.find("string[@name='page_subtitle']").text,locale
assert 'TITLES[' not in (root/'src/com/kemi/dualwallpaper/SettingsActivity.java').read_text()
print('PASS: 54 complete UI locales, 30 titles per locale, count placeholders intact')
