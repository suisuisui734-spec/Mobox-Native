package com.suisuisui.moboxnative;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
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
    @Override protected void onCreate(Bundle state){
        super.onCreate(state); getWindow().setStatusBarColor(0xFF101827); getWindow().setNavigationBarColor(0xFF101827);
        LinearLayout content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20),dp(28),dp(20),dp(20)); content.setBackgroundColor(0xFF101827);
        content.addView(text("Mobox Native",27,true));
        TextView sub=text("Standalone Windows compatibility shell for Android",13,false); sub.setAlpha(.75f);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2); sp.topMargin=dp(5); sp.bottomMargin=dp(24); content.addView(sub,sp);
        section(content,"Game Library","Game launching will be enabled after the Wine and Box64 engine is integrated.");
        section(content,"Containers","Container/prefix creation and execution are not available in this build.");
        section(content,"Runtime Manager","Browse the online ARM64 runtime catalog and verify downloads in private app storage.");
        Button runtimes=new Button(this); runtimes.setText("OPEN RUNTIME MANAGER"); runtimes.setOnClickListener(v->openRuntimeManager());
        content.addView(runtimes);
        section(content,"Graphics & Input","Mali/Vulkan backend, DXVK/VKD3D, resolution, touch controls, keyboard and mouse integration remain future engine work.");
        TextView status=text("DEVELOPMENT BUILD  •  GAME ENGINE NOT INTEGRATED",11,true); status.setGravity(Gravity.CENTER); status.setAlpha(.7f);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2); bp.topMargin=dp(16); content.addView(status,bp);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(content); setContentView(scroll);
    }
    private void openRuntimeManager(){
        AlertDialog loading=new AlertDialog.Builder(this).setTitle("Runtime Manager").setMessage("Loading online catalog…").setNegativeButton("Close",null).create();
        loading.show();
        worker.execute(()->{
            try {
                List<RuntimeCatalog.PackageEntry> entries=RuntimeRepository.fetch();
                runOnUiThread(()->{
                    if(isFinishing())return; loading.dismiss();
                    if(entries.isEmpty()){new AlertDialog.Builder(this).setTitle("Runtime Manager")
                        .setMessage("Catalog berhasil terhubung, tetapi belum ada paket runtime yang dipublikasikan. Wine/Box64 belum disediakan oleh repository.")
                        .setPositiveButton("OK",null).show(); return;}
                    String[] names=new String[entries.size()];
                    for(int i=0;i<entries.size();i++){
                        RuntimeCatalog.PackageEntry e=entries.get(i);
                        names[i]=e.displayName+"  •  "+e.version+"  •  "+(e.sizeBytes/(1024*1024))+" MB"+(RuntimeManager.isInstalled(this,e)?"  ✓ Installed":"");
                    }
                    new AlertDialog.Builder(this).setTitle("Available ARM64 runtimes").setItems(names,(dialog,which)->install(entries.get(which))).setNegativeButton("Close",null).show();
                });
            } catch(Exception ex){runOnUiThread(()->{if(!isFinishing()){loading.dismiss(); Toast.makeText(this,"Catalog error: "+ex.getMessage(),Toast.LENGTH_LONG).show();}});}
        });
    }
    private void install(RuntimeCatalog.PackageEntry entry){
        new AlertDialog.Builder(this).setTitle("Install "+entry.displayName)
            .setMessage("Download "+entry.version+" ("+(entry.sizeBytes/(1024*1024))+" MB) and verify SHA-256 before saving?")
            .setNegativeButton("Cancel",null).setPositiveButton("Download", (d,w)->{
                Toast.makeText(this,"Downloading and verifying…",Toast.LENGTH_SHORT).show();
                worker.execute(()->{
                    try{
                        File f=RuntimeManager.downloadAndVerify(this,entry);
                        File extracted=RuntimeManager.extractVerifiedZip(this,entry);
                        runOnUiThread(()->Toast.makeText(this,"Verified and extracted: "+extracted.getAbsolutePath(),Toast.LENGTH_LONG).show());
                    }catch(Exception ex){runOnUiThread(()->Toast.makeText(this,"Install failed: "+ex.getMessage(),Toast.LENGTH_LONG).show());}
                });
            }).show();
    }
    @Override protected void onDestroy(){worker.shutdownNow(); super.onDestroy();}
}
