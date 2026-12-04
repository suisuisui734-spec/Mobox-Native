package com.suisuisui.moboxnative;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.net.Uri;
import android.app.AlertDialog;
import android.os.Bundle;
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
    private TextView systemCoreStatusText;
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
        section(content,"System Initialization","The APK contains the Mobox System Core. First launch extracts and validates PRoot, Linux userspace and Box64.");
        systemCoreStatusText=text("Checking bundled System Core…",12,false);
        content.addView(systemCoreStatusText);
        content.addView(button("INITIALIZE / REPAIR SYSTEM",this::refreshSystemCore));
        section(content,"Game Library","Windows game launching stays locked until the real Wine and Box64 process chain passes validation.");
        section(content,"Containers","Create isolated container workspaces and configure display preferences.");
        content.addView(button("＋  CREATE CONTAINER",this::createContainer));
        content.addView(button("↻  REFRESH CONTAINERS",this::refreshContainers));
        section(content,"Runtime Manager","Download Wine 11 and other verified runtimes separately from the APK System Core.");
        content.addView(button("OPEN RUNTIME MANAGER",this::openRuntimeManager));
        content.addView(button("OPEN COMPONENT MANAGER",this::openComponentManager));
        section(content,"Graphics & Input","Mali/Vulkan backend, DXVK/VKD3D, touch controls, keyboard and mouse integration remain engine work.");
        section(content,"Engine readiness","Live diagnostics for the native bridge, Box64, Wine and process launcher. The app will not claim game support until every gate passes.");
        engineStatusText=text("Checking engine components…",12,false);
        content.addView(engineStatusText);
        content.addView(button("REFRESH ENGINE STATUS",this::refreshEngineStatus));
        TextView status=text("DEVELOPMENT BUILD  •  WINE/BOX64 ENGINE NOT INTEGRATED",11,true); status.setGravity(Gravity.CENTER); status.setAlpha(.7f);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2); bp.topMargin=dp(16); content.addView(status,bp);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(content); setContentView(scroll);
        refreshSystemCore();
        refreshContainers();
        refreshEngineStatus();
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
        String details="Name: "+cfg.name+"\nResolution: "+cfg.width+" × "+cfg.height
            +"\nGraphics: "+cfg.graphicsBackend+"\nRuntime: "+(cfg.runtimeId.isEmpty()?"Not assigned":cfg.runtimeId)
            +"\nPrefix: private directory created; Wine initialization pending.\n\nWindows launching remains locked until Wine prefix initialization and process-supervision tests pass.";
        new AlertDialog.Builder(this).setTitle(cfg.name).setMessage(details)
            .setNegativeButton("Assign Wine 11 runtime",(d,w)->worker.execute(()->{
                try{ContainerManager.assignWineRuntime(this,cfg);
                    runOnUiThread(()->{Toast.makeText(this,"Runtime assigned",Toast.LENGTH_SHORT).show();refreshContainers();});}
                catch(Exception ex){runOnUiThread(()->Toast.makeText(this,"Runtime assignment unavailable: "+ex.getMessage(),Toast.LENGTH_LONG).show());}
            }))
            .setNeutralButton("Delete",(d,w)->new AlertDialog.Builder(this).setTitle("Delete "+cfg.name+"?")
                .setMessage("Container metadata and its private files will be permanently deleted.")
                .setNegativeButton("Cancel",null).setPositiveButton("Delete",(dd,ww)->worker.execute(()->{
                    try{ContainerManager.delete(this,cfg.id);runOnUiThread(()->{Toast.makeText(this,"Container deleted",Toast.LENGTH_SHORT).show();refreshContainers();});}
                    catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Delete failed: "+e.getMessage(),Toast.LENGTH_LONG).show());}
                })).show()).setPositiveButton("Select Windows EXE",(d,w)->selectWindowsGame(cfg)).show();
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
                WindowsGameLauncher.validateLaunch(this,cfg,exe);
            }catch(Exception ex){
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Windows game launch unavailable")
                    .setMessage(ex.getMessage()).setPositiveButton("OK",null).show());
            }
        });
    }
    private void refreshSystemCore(){
        if(systemCoreStatusText!=null) systemCoreStatusText.setText("Initializing and validating System Core…");
        worker.execute(()->{
            SystemCoreManager.Report report=SystemCoreManager.initialize(this);
            runOnUiThread(()->{
                if(isFinishing() || systemCoreStatusText==null)return;
                systemCoreStatusText.setText((report.ready?"SYSTEM CORE READY":"SYSTEM CORE NOT READY")+"\\n"+report.detail);
            });
        });
    }
    private void openComponentManager(){
        SystemCoreManager.Report core=SystemCoreManager.inspect(this);
        GraphicsCompatibility.Report graphics=GraphicsCompatibility.inspect(this);
        boolean wineInstalled=WineRuntimeManager.wine64(this)!=null;
        String details="SYSTEM CORE (APK)\\n"
            +"PRoot: "+(core.ready?"Bundled and validated":"Not ready")+"\\n"
            +"ARM64 glibc RootFS: "+(core.ready?"Bundled and validated":"Not ready")+"\\n"
            +"Box64: "+(core.ready?"Bundled default and validated":"Not ready")+"\\n\\n"
            +"WINDOWS RUNTIMES\\nWine 11: "+(wineInstalled?"Installed":"Download separately from Runtime Manager")+"\\n"
            +"Proton: No verified compatible ARM64 package published yet.\\n\\n"
            +"GRAPHICS COMPONENTS\\nAndroid Vulkan: "+graphics.detail+"\\n"
            +"DXVK / VKD3D: No verified downloadable alternatives published yet.\\n\\n"
            +"System Core: "+core.detail
            +"\\n\\nOnly components with verified source, ABI, license, layout, size and SHA-256 will be offered.";
        new AlertDialog.Builder(this).setTitle("Component Manager").setMessage(details)
            .setPositiveButton("Open Runtime Manager",(d,w)->openRuntimeManager())
            .setNegativeButton("Close",null).show();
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
        AlertDialog loading=new AlertDialog.Builder(this).setTitle("Wine / Proton Runtime Manager").setMessage("Loading verified runtime catalog…").setNegativeButton("Close",null).create();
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
                new AlertDialog.Builder(this).setTitle("Available Wine / Proton runtimes").setItems(names,(dialog,which)->install(entries.get(which))).setNegativeButton("Close",null).show();
            });
        }catch(Exception ex){runOnUiThread(()->{if(!isFinishing()){loading.dismiss();Toast.makeText(this,"Catalog error: "+ex.getMessage(),Toast.LENGTH_LONG).show();}});}});
    }
    private void install(RuntimeCatalog.PackageEntry entry){
        new AlertDialog.Builder(this).setTitle("Install "+entry.displayName)
            .setMessage("Download "+entry.version+" ("+(entry.sizeBytes/(1024*1024))+" MB) and verify SHA-256?")
            .setNegativeButton("Cancel",null).setPositiveButton("Download",(d,w)->{
                Toast.makeText(this,"Downloading and verifying…",Toast.LENGTH_SHORT).show();
                worker.execute(()->{try{File extracted=RuntimeInstaller.install(this,entry);
                    runOnUiThread(()->Toast.makeText(this,"Verified and extracted: "+extracted.getAbsolutePath(),Toast.LENGTH_LONG).show());}
                    catch(Exception ex){runOnUiThread(()->Toast.makeText(this,"Install failed: "+ex.getMessage(),Toast.LENGTH_LONG).show());}});
            }).show();
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
