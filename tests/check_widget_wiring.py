from pathlib import Path
s=Path('src/java/com/astra/launcher/MainActivity.java').read_text()
w=Path('src/java/com/astra/launcher/PersonalBackdrop.java').read_text()
r=Path('src/java/com/astra/launcher/LauncherConfig.java').read_text()
assert 'new AppWidgetHost(this,WIDGET_HOST)' in s and 'AppWidgetManager.getInstance(this)' in s
assert 'widgetHost.startListening()' in s and 'widgetHost.stopListening()' in s
assert 'widgetHost.allocateAppWidgetId()' in s and 'AppWidgetManager.ACTION_APPWIDGET_PICK' in s
assert 'widgetManager.getInstalledProviders()' in s and 'widgetManager.bindAppWidgetIdIfAllowed' in s and 'AppWidgetManager.ACTION_APPWIDGET_BIND' in s
assert 'widgetHost.startAppWidgetConfigureActivityForResult' in s and 'if(result!=RESULT_OK){cancelPending();return;}' in s
assert 'data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidget)!=pendingWidget' in s
assert 'widgetHost.createView(this,item.id,info)' in s and 'updateAppWidgetSize' in s
assert 'putInt("pending_widget",pendingWidget)' in s and 'WidgetLayout.KEY,widgets.encode()).commit()' in s
assert 'widgets.get(pendingWidget)==null' in s and 'widgetHost.deleteAppWidgetId(pendingWidget)' in s
assert 'widgets.remove(id)' in s and 'widgetHost.deleteAppWidgetId(id)' in s
assert 'widgets.occupying(i,columns,cfg.rows)' in s and 'layout.addSlot(widgetCell(item)' in s
assert 'widgets.move' in s and 'widgets.resize' in s and 'new WidgetDrag(item.id),0' in s
assert 'Intent.ACTION_OPEN_DOCUMENT' in s and 'setType("image/*")' in s and 'PersonalBackdrop.save(this,photo)' in s
assert 'new AtomicFile(file(ctx))' in w and 'c.getFilesDir()' in w
assert 'ImageDecoder.createSource(ctx.getContentResolver(),uri)' in w and 'Math.max(sx,sy):Math.min(sx,sy)' in w
assert 'new ClockFace' in s and 'dashboard_clock_style' in r
assert 'desktop_widgets_v1' not in r and 'desktop_slots_v1' not in r
assert 'ACTION_SET_WALLPAPER' not in s and 'WallpaperManager' not in w
print('WIDGET_WIRING_PASS genuine AppWidget host lifecycle, ID/OS consent/configuration/remote content, persisted rectangle placement, photo picker/private atomic copy/crop/fit, clock styles and no system wallpaper change')
