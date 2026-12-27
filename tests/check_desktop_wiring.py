from pathlib import Path
s=Path('src/java/com/astra/launcher/MainActivity.java').read_text()
a=s[s.index('private void buildHome()'):s.index('private void pageBar(')]
d=s[s.index('private void buildDrawer()'):s.index('private void filter(')]
assert 'desktopCell(i)' in a and 'desktop.get(i)' in a and 'new GridView' not in a
assert 'new GridView' in d and 'visible.get(i)' in d
assert 'drawerButton(false)' in a and 'openDrawer(-1,false)' in s and 'Return to desktop' in d
assert 'v.startDragAndDrop' in s and 'new DragToken(slot),0' in s
assert 'desktop.move(token.slot,slot)' in s and 'saveDesktop();handler.post' in s
assert 'desktop.remove(slot);saveDesktop();render()' in s
assert 'desktop.encode()' in s and 'prefs.getString(DesktopLayout.KEY' in s
assert 'desktop.add(app.id,safe,page*capacity())' in s and 'widgets.occupying(slot,columns,cfg.rows)==null' in s
assert 'Intent.ACTION_DELETE' not in s and 'PackageInstaller' not in s
assert 'show on desktop' in s.lower() and 'add to desktop' in s.lower()
print('DESKTOP_WIRING_PASS isolated Home and drawer, visible drawer button, native local drag/drop, persisted slots, add/remove shortcut without uninstall')
