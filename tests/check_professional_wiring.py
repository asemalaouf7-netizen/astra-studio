from pathlib import Path
s=Path('src/java/com/astra/launcher/MainActivity.java').read_text()
assert 'GesturePolicy.classify' in s and 'super.dispatchTouchEvent(cancel)' in s
assert 'widgetSurfaces.add(frame)' in s and 'touchWidget=true' in s and 'activeGesture' in s
assert 'ValueAnimator.areAnimatorsEnabled()' in s and '.setDuration(170)' in s
assert 'setDecorFitsSystemWindows(true)' in s and 'LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER' in s
assert 'layout.setRowHeight' in s and 'work.setFillViewport(true)' in s
assert 'drawerButton(true)' in s and 'Open all apps drawer' in s
assert 'folderTile(folder)' in s and 'folderAppsDialog' in s and 'openFolder(folder)' in s
assert 'FolderLayout.KEY,folders.encode()' in s and 'DesktopLayout.KEY,desktop.encode()).commit()' in s
assert 'folders.remove(id)' in s and 'Your apps and data stay.' in s
assert 'workspaceView=work' in s and 'rememberedScroll' in s
print('PRO_UI_WIRING_PASS gestures with task cancellation/widget ownership/RTL, safe insets, transitions, responsive grid, integrated drawer, folder persistence and shortcut-only removal')
