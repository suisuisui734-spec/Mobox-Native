package com.suisuisui.moboxnative;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.net.Uri;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.os.Bundle;
import android.os.StatFs;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LinearLayout content;
    private ContainerConfig pendingLaunchContainer;
    private TextView engineStatusText;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String s,float size,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(0xFFEAF0FF);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private void section(LinearLayout parent,String title,String desc){
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16),dp(14),dp(16),dp(14)); card.setBackgroundColor(0xFF182235);
        card.addView(text(title,17,true)); TextView d=text(desc,13,false); d.setAlpha(.8f);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(6); card.addView(d,p);
        p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(12); parent.addView(card,p);
    }
    private Button button(String label,Runnable action){
        Button b=new Button(this); b.setText(label); b.setOnClickListener(v->action.run()); return b;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state); getWindow().setStatusBarColor(0xFF101827); getWindow().setNavigationBarColor(0xFF101827);
        content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20),dp(28),dp(20),dp(20)); content.setBackgroundColor(0xFF101827);
        content.addView(text("Mobox Native",27,true));
        TextView sub=text("Standalone Windows compatibility shell for Android",13,false); sub.setAlpha(.75f);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2); sp.topMargin=dp(5); sp.bottomMargin=dp(24); content.addView(sub,sp);
        section(content,"Game Library","Game launching will be enabled after the Wine and Box64 engine is integrated.");
        section(content,"Containers","Create isolated container workspaces and configure display preferences.");
        content.addView(button("＋  CREATE CONTAINER",this::createContainer));
        content.addView(button("↻  REFRESH CONTAINERS",this::refreshContainers));
        section(content,"Runtime Manager","Browse the online ARM64 runtime catalog and verify downloads in private app storage.");
        content.addView(button("OPEN RUNTIME MANAGER",this::openRuntimeManager));
        section(content,"Graphics & Input","Mali/Vulkan backend, DXVK/VKD3D, touch controls, keyboard and mouse integration remain engine work.");
        section(content,"Engine readiness","Live diagnostics for the native bridge, Box64, Wine and process launcher. The app will not claim game support until every gate passes.");
        engineStatusText=text("Checking engine components…",12,false);
        content.addView(engineStatusText);
        content.addView(button("REFRESH ENGINE STATUS",this::refreshEngineStatus));
        TextView status=text("DEVELOPMENT BUILD  •  WINE/BOX64 ENGINE NOT INTEGRATED",11,true); status.setGravity(Gravity.CENTER); status.setAlpha(.7f);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2); bp.topMargin=dp(16); content.addView(status,bp);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(content); setContentView(scroll);
        refreshContainers();
        refreshEngineStatus();
    }
        if(BuildConfig.BUNDLED_RUNTIME) installBundledRuntimeOnFirstLaunch();
    }
    private void installBundledRuntimeOnFirstLaunch(){
        final RuntimeCatalog.PackageEntry entry;
        try{entry=RuntimeCatalog.bundledFullRuntime();}
        catch(Exception ex){Toast.makeText(this,"Bundled runtime metadata error: "+ex.getMessage(),Toast.LENGTH_LONG).show();return;}
        ProgressDialog progress=new ProgressDialog(this);
        progress.setTitle("Preparing Mobox Native");
        progress.setMessage("Checking bundled Wine 11 runtime…");
        progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        progress.setMax(1000);
        progress.setIndeterminate(true);
        progress.setCancelable(false);
        progress.setCanceledOnTouchOutside(false);
        progress.show();
        worker.execute(()->{
            try{
                File runtimeRoot=RuntimeInstaller.installBundled(this,entry,getAssets().open("mobox-native-full-arm64-wine11.tar.zst"),
                    (stage,current,total)->runOnUiThread(()->{
                        if(isFinishing() || !progress.isShowing())return;
                        progress.setMessage(stage);
                        if(total>0){
                            progress.setIndeterminate(false);
                            int percent=(int)Math.min(100,Math.max(0,(current*100L)/total));
                            progress.setProgress(percent*10);
                            progress.setMessage(stage+"\n"+formatMegabytes(current)+" / "+formatMegabytes(total)+" MB  •  "+percent+"%");
                        }else progress.setIndeterminate(true);
                    }));
                for(ContainerConfig cfg:ContainerManager.list(this))
                    if(cfg.runtimeId==null || cfg.runtimeId.isEmpty()) ContainerManager.assignFullRuntime(this,cfg);
                runOnUiThread(()->{
                    if(progress.isShowing())progress.dismiss();
                    if(!isFinishing()){
                        Toast.makeText(this,"Wine 11 runtime is ready: "+runtimeRoot.getAbsolutePath(),Toast.LENGTH_LONG).show();
                        refreshContainers();
                        refreshEngineStatus();
                    }
                });
            }catch(Exception ex){
                runOnUiThread(()->{
                    if(progress.isShowing())progress.dismiss();
                    if(!isFinishing())new AlertDialog.Builder(this).setTitle("Bundled runtime setup failed")
                        .setMessage(ex.getMessage()==null?"Unknown runtime setup error":ex.getMessage())
                        .setPositiveButton("OK",null).show();
                });
            }
        });
    }
    private static String formatMegabytes(long bytes){
        return String.format(java.util.Locale.ROOT,"%.1f",bytes/(1024.0*1024.0));
    }
    private void createContainer(){
        EditText input=new EditText(this); input.setSingleLine(true); input.setHint("Container name");
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        new AlertDialog.Builder(this).setTitle("Create container").setMessage("A private workspace and empty Wine-prefix directory will be created.")
            .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{
                String name=input.getText().toString().trim();
                worker.execute(()->{try{ContainerManager.create(this,name); runOnUiThread(()->{Toast.makeText(this,"Container workspace created",Toast.LENGTH_SHORT).show();refreshContainers();});}
                    catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Create failed: "+e.getMessage(),Toast.LENGTH_LONG).show());}});
            }).show();
    }
    private void refreshContainers(){
        worker.execute(()->{try{List<ContainerConfig> list=ContainerManager.list(this); runOnUiThread(()->renderContainers(list));}
            catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Container list error: "+e.getMessage(),Toast.LENGTH_LONG).show());}});
    }
    private void renderContainers(List<ContainerConfig> list){
        if(isFinishing())return;
        // Rebuild only the dynamic container area, leaving static sections intact.
        if(containerArea!=null) content.removeView(containerArea);
        containerArea=new LinearLayout(this); containerArea.setOrientation(LinearLayout.VERTICAL);
        containerArea.addView(text("YOUR CONTAINERS  ("+list.size()+")",14,true));
        if(list.isEmpty()) containerArea.addView(text("No containers yet.",13,false));
        for(ContainerConfig cfg:list){
            Button item=button(cfg.name+"  •  "+cfg.width+"×"+cfg.height,()->showContainer(cfg));
            containerArea.addView(item);
        }
        int insertAt=3;
        content.addView(containerArea,Math.min(insertAt,content.getChildCount()));
    }
    private LinearLayout containerArea;
    private void showContainer(ContainerConfig cfg){
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20),dp(8),dp(20),dp(4));
        TextView details=text("Name: "+cfg.name+"\\nResolution: "+cfg.width+" × "+cfg.height
            +"\\nGraphics: "+cfg.graphicsBackend+"\\nRuntime: "+(cfg.runtimeId.isEmpty()?"Not assigned":cfg.runtimeId)
            +"\\nPrefix: "+(cfg.runtimeId.isEmpty()?"Runtime not assigned":"Check prefix status"),15,false);
        panel.addView(details);
        TextView hint=text("Choose an action below.",13,false);
        hint.setAlpha(.75f);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);
        hp.topMargin=dp(14); hp.bottomMargin=dp(6); panel.addView(hint,hp);

        Button assign=button("ASSIGN FULL RUNTIME",()->worker.execute(()->{
            try{
                ContainerManager.assignFullRuntime(this,cfg);
                runOnUiThread(()->{Toast.makeText(this,"Runtime assigned to "+cfg.name,Toast.LENGTH_SHORT).show();refreshContainers();});
            }catch(Exception ex){
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Runtime assignment failed")
                    .setMessage(ex.getMessage()).setPositiveButton("OK",null).show());
            }
        }));
        panel.addView(assign);
        Button initialize=button("INITIALIZE WINE PREFIX",()->worker.execute(()->{
            try{
                WinePrefixManager.initialize(this,cfg);
                runOnUiThread(()->{Toast.makeText(this,"Wine prefix initialized",Toast.LENGTH_LONG).show();refreshContainers();});
            }catch(Exception ex){
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Wine initialization failed")
                    .setMessage(ex.getMessage()).setPositiveButton("OK",null).show());
            }
        }));
        panel.addView(initialize);
        Button launch=button("SELECT WINDOWS EXE",()->selectWindowsGame(cfg));
        panel.addView(launch);
        Button delete=button("DELETE CONTAINER",()->new AlertDialog.Builder(this).setTitle("Delete "+cfg.name+"?")
            .setMessage("Container metadata and its private files will be permanently deleted.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete",(dd,ww)->worker.execute(()->{
                try{
                    ContainerManager.delete(this,cfg.id);
                    runOnUiThread(()->{Toast.makeText(this,"Container deleted",Toast.LENGTH_SHORT).show();refreshContainers();});
                }catch(Exception ex){
                    runOnUiThread(()->Toast.makeText(this,"Delete failed: "+ex.getMessage(),Toast.LENGTH_LONG).show());
                }
            })).show());
        panel.addView(delete);

        new AlertDialog.Builder(this).setTitle(cfg.name).setView(panel)
            .setNegativeButton("CLOSE",null).show();
    }
    private void selectWindowsGame(ContainerConfig cfg){
        pendingLaunchContainer=cfg;
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("*/*");
        startActivityForResult(pick,4102);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=4102 || resultCode!=RESULT_OK || data==null || data.getData()==null || pendingLaunchContainer==null)return;
        ContainerConfig cfg=pendingLaunchContainer; pendingLaunchContainer=null;
        Uri uri=data.getData();
        worker.execute(()->{
            try{
                String displayName=null;
                try(Cursor cursor=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(cursor!=null && cursor.moveToFirst())
                        displayName=cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME));
                }
                if(displayName==null || !displayName.toLowerCase(java.util.Locale.ROOT).endsWith(".exe"))
                    throw new IllegalArgumentException("The selected document is not a Windows .exe file");
                File dir=new File(new File(new File(getFilesDir(),"containers"),cfg.id),"games");
                if(!dir.isDirectory() && !dir.mkdirs())throw new IllegalStateException("Cannot create game library");
                File exe=new File(dir,"selected-game.exe");
                try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(exe,false)){
                    if(in==null)throw new IllegalStateException("Cannot read selected file");
                    byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                    out.getFD().sync();
                }
                WindowsGameLauncher.LaunchResult launched=WindowsGameLauncher.launch(this,cfg,exe);
                runOnUiThread(()->Toast.makeText(this,"Wine process started. Log: "+launched.logFile.getAbsolutePath(),Toast.LENGTH_LONG).show());
                Thread monitor=new Thread(()->{
                    try{
                        int exitCode=launched.process.waitFor();
                        runOnUiThread(()->Toast.makeText(this,"Windows process ended (exit "+exitCode+"). Log: "+launched.logFile.getAbsolutePath(),Toast.LENGTH_LONG).show());
                    }catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
                },"Mobox-Wine-Process-Monitor");
                monitor.start();
            }catch(Exception ex){
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Windows game launch unavailable")
                    .setMessage(ex.getMessage()).setPositiveButton("OK",null).show());
            }
        });
    }
    private void refreshEngineStatus(){
        worker.execute(()->{
            EngineStatus.Report report=EngineStatus.inspect(this);
            GraphicsCompatibility.Report graphics=GraphicsCompatibility.inspect(this);
            runOnUiThread(()->{
                if(isFinishing() || engineStatusText==null)return;
                engineStatusText.setText((report.ready()?"ENGINE READY":"ENGINE NOT READY")
                    +"\n"+report.detail+"\nGraphics: "+graphics.detail);
            });
        });
    }
    private void openRuntimeManager(){
        AlertDialog loading=new AlertDialog.Builder(this).setTitle("Runtime Manager").setMessage("Loading online catalog…").setNegativeButton("Close",null).create();
        loading.show();
        worker.execute(()->{try{
            List<RuntimeCatalog.PackageEntry> entries=RuntimeRepository.fetch();
            runOnUiThread(()->{if(isFinishing())return;loading.dismiss();
                if(entries.isEmpty()){new AlertDialog.Builder(this).setTitle("Runtime Manager")
                    .setMessage("Catalog connected, but no verified runtime packages are published yet.")
                    .setPositiveButton("OK",null).show();return;}
                String[] names=new String[entries.size()];
                for(int i=0;i<entries.size();i++){RuntimeCatalog.PackageEntry e=entries.get(i);
                    names[i]=e.displayName+" • "+e.version+" • "+(e.sizeBytes/(1024*1024))+" MB"+(RuntimeInstaller.isInstalled(this,e)?" ✓ Installed":"");}
                new AlertDialog.Builder(this).setTitle("Available ARM64 runtimes").setItems(names,(dialog,which)->install(entries.get(which))).setNegativeButton("Close",null).show();
            });
        }catch(Exception ex){runOnUiThread(()->{if(!isFinishing()){loading.dismiss();Toast.makeText(this,"Catalog error: "+ex.getMessage(),Toast.LENGTH_LONG).show();}});}});
    }
    private void install(RuntimeCatalog.PackageEntry entry){
        new AlertDialog.Builder(this).setTitle("Install "+entry.displayName)
            .setMessage("Download "+entry.version+" ("+(entry.sizeBytes/(1024*1024))+" MB), verify SHA-256, and extract the runtime?")
            .setNegativeButton("Cancel",null).setPositiveButton("Download",(d,w)->{
                ProgressDialog progress=new ProgressDialog(this);
                progress.setTitle("Installing "+entry.displayName);
                progress.setMessage("Preparing download…");
                progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
                progress.setMax(1000);
                progress.setProgress(0);
                progress.setIndeterminate(true);
                progress.setCancelable(false);
                progress.setCanceledOnTouchOutside(false);
                progress.show();
                worker.execute(()->{
                    try{
                        File extracted=RuntimeInstaller.install(this,entry,(stage,current,total)->runOnUiThread(()->{
                            if(isFinishing() || !progress.isShowing())return;
                            progress.setMessage(stage);
                            if(total>0){
                                progress.setIndeterminate(false);
                                int percent=(int)Math.min(100,Math.max(0,(current*100L)/total));
                                progress.setProgress(percent*10);
                                progress.setMessage(stage+"\n"+formatMegabytes(current)+" / "+formatMegabytes(total)+" MB  •  "+percent+"%");
                            }else{
                                progress.setIndeterminate(true);
                            }
                        }));
                        runOnUiThread(()->{
                            if(progress.isShowing())progress.dismiss();
                            if(!isFinishing())new AlertDialog.Builder(this).setTitle("Runtime installed")
                                .setMessage("Download, SHA-256 verification, extraction, and runtime validation completed.\n\nLocation:\n"+extracted.getAbsolutePath())
                                .setPositiveButton("OK",null).show();
                        });
                    }catch(Exception ex){
                        runOnUiThread(()->{
                            if(progress.isShowing())progress.dismiss();
                            if(!isFinishing())new AlertDialog.Builder(this).setTitle("Runtime installation failed")
                                .setMessage(ex.getMessage()==null?"Unknown installation error":ex.getMessage())
                                .setPositiveButton("OK",null).show();
                        });
                    }
                });
            }).show();
    }
    private static String formatMegabytes(long bytes){
        return String.format(java.util.Locale.ROOT,"%.1f",bytes/(1024.0*1024.0));
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
