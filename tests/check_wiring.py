from pathlib import Path
import re,xml.etree.ElementTree as E
a=Path('src/java/com/astra/launcher/LauncherConfig.java').read_text()
b=Path('src/java/com/astra/launcher/MainActivity.java').read_text()
c=Path('src/java/com/astra/launcher/SettingsActivity.java').read_text()
keys=re.findall(r'(\w+)=(?:num|bool)\(p,"([^"]+)"',a)
assert len(keys)==34,len(keys)
for field,key in keys:
 if field not in ('accentIndex','theme','arabic','wallpaper','wallpaperFit','wallpaperDim'):assert re.search(r'\bcfg\.'+field+r'\b',b),field
 assert ('"'+key+'"') in c,key
reset=re.search(r'APPEARANCE_KEYS=\{([^}]+)\}',a).group(1)
assert set(re.findall(r'"([^"]+)"',reset))=={k for _,k in keys}
assert all(re.search(r'getSharedPreferences\(\s*"astra_local_preferences"\s*,\s*MODE_PRIVATE\s*\)',x) for x in (b,c))
assert 'putString("pins"' in b and 'putString("pins"' in c
assert 'e.remove(k);e.apply()' in c and 'Reset' in c
assert 'SettingsActivity.class' in b
m=E.parse('src/AndroidManifest.xml').getroot()
N='{http://schemas.android.com/apk/res/android}'
assert m.get('package')=='com.astra.studio'
assert m.get(N+'versionCode')=='7'
assert [v.get(N+'name') for v in m.findall('uses-permission')]==['android.permission.BIND_APPWIDGET']
assert set(x.get(N+'name') for x in m.findall('.//activity/intent-filter/category'))=={'android.intent.category.LAUNCHER','android.intent.category.HOME','android.intent.category.DEFAULT'}
settings=[x for x in m.findall('application/activity') if x.get(N+'name')=='com.astra.launcher.SettingsActivity'][0]
assert settings.get(N+'exported')=='false'
print(f'PREFERENCE_WIRING_PASS {len(keys)} keys; settings entry point, reset, separate preview identity, permissions and manifest checks passed')

assert "Created by Asem Alaouf | عاصم العوف" in c
assert "تطوير عاصم العوف | Asem Alaouf" in c
print("CREATOR_CREDIT_WIRING_PASS localized About credit")
