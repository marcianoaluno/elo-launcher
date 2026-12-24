package marciano.launcher;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import android.content.pm.*;
import java.util.*;
import java.text.Collator;
public final class Apps {
    private Apps(){}
    private static List<ResolveInfo> cache=null;
    private static long cacheTime=0;
    private static final Map<String,String> labelCache=new HashMap<>();
    /** Nome do aplicativo, com cache para a lista abrir rapido. */
    public static String label(Context c,ResolveInfo r){
        String key=r.activityInfo.packageName+"/"+r.activityInfo.name;
        String name=labelCache.get(key);
        if(name==null){
            name=String.valueOf(r.loadLabel(c.getPackageManager())).trim();
            if(name.isEmpty()) name=r.activityInfo.packageName;
            labelCache.put(key,name);
        }
        return name;
    }
    /** Todos os aplicativos, de A a Z. Usa cache curto para a tela inicial nao travar. */
    public static List<ResolveInfo> all(Context c){
        if(cache!=null&&System.currentTimeMillis()-cacheTime<60000) return cache;
        return allFresh(c);
    }
    /**
     * Todos os aplicativos instalados que da para abrir, de A a Z, um por
     * aplicativo, sem paginas nem secoes: os da gaveta (MAIN+LAUNCHER), os
     * que so tem tela principal/informacoes e as Configuracoes do celular.
     */
    public static List<ResolveInfo> allFresh(Context c){
        PackageManager pm=c.getPackageManager();
        Map<String,ResolveInfo> byPackage=new LinkedHashMap<>();
        Intent i=new Intent(Intent.ACTION_MAIN,null); i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found=pm.queryIntentActivities(i,0);
        if(found!=null) for(ResolveInfo r:found){
            if(r.activityInfo==null||!r.activityInfo.enabled) continue;
            // Um item por aplicativo: se houver mais de uma tela de entrada,
            // fica a que tem o nome do aplicativo.
            ResolveInfo old=byPackage.get(r.activityInfo.packageName);
            if(old==null) byPackage.put(r.activityInfo.packageName,r);
            else{
                String appName=String.valueOf(r.activityInfo.applicationInfo.loadLabel(pm)).trim();
                if(label(c,r).equalsIgnoreCase(appName)&&!label(c,old).equalsIgnoreCase(appName))
                    byPackage.put(r.activityInfo.packageName,r);
            }
        }
        // Aplicativos instalados sem icone na gaveta de outros launchers,
        // mas que abrem (tela principal ou de informacoes).
        try{
            for(ApplicationInfo ai:pm.getInstalledApplications(0)){
                if(ai==null||!ai.enabled||byPackage.containsKey(ai.packageName)) continue;
                Intent launch=pm.getLaunchIntentForPackage(ai.packageName);
                if(launch==null) continue;
                ResolveInfo r=pm.resolveActivity(launch,0);
                if(r!=null&&r.activityInfo!=null&&ai.packageName.equals(r.activityInfo.packageName))
                    byPackage.put(ai.packageName,r);
            }
        }catch(Exception ignored){}
        // Configuracoes do celular sempre na lista, mesmo se o aparelho
        // esconder o icone dela da gaveta.
        try{
            ResolveInfo settings=pm.resolveActivity(new Intent(Settings.ACTION_SETTINGS),0);
            if(settings!=null&&settings.activityInfo!=null
                    &&!byPackage.containsKey(settings.activityInfo.packageName))
                byPackage.put(settings.activityInfo.packageName,settings);
        }catch(Exception ignored){}
        List<ResolveInfo> out=new ArrayList<>(byPackage.values());
        // Ordem alfabetica de verdade em portugues: acento nao joga o
        // aplicativo para o fim (ex.: "Agua" e "Álbum" ficam no A).
        final Collator collator=Collator.getInstance(new Locale("pt","BR"));
        collator.setStrength(Collator.PRIMARY);
        Collections.sort(out,(a,b)->{
            int cmp=collator.compare(label(c,a),label(c,b));
            if(cmp!=0) return cmp;
            cmp=label(c,a).compareToIgnoreCase(label(c,b));
            if(cmp!=0) return cmp;
            return a.activityInfo.packageName.compareTo(b.activityInfo.packageName);
        });
        cache=out; cacheTime=System.currentTimeMillis();
        return out;
    }
    public static void open(Context c, ResolveInfo r){
        Intent i=new Intent(Intent.ACTION_MAIN); i.addCategory(Intent.CATEGORY_LAUNCHER);
        i.setComponent(new ComponentName(r.activityInfo.packageName,r.activityInfo.name));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        c.startActivity(i);
    }
    public static SharedPreferences prefs(Context c){return c.getSharedPreferences("elo_launcher",Context.MODE_PRIVATE);}
    public static Set<String> favorites(Context c){return new HashSet<>(prefs(c).getStringSet("favoritos",new HashSet<>()));}
    public static boolean toggleFavorite(Context c,String pkg){
        Set<String> f=favorites(c); boolean added;
        if(f.contains(pkg)){f.remove(pkg);added=false;}else{f.add(pkg);added=true;}
        prefs(c).edit().putStringSet("favoritos",f).apply(); return added;
    }

    public static boolean isFavorite(Context c,String pkg){return favorites(c).contains(pkg);}
    public static void removeFavorite(Context c,String pkg){
        Set<String> f=favorites(c); f.remove(pkg);
        prefs(c).edit().putStringSet("favoritos",f).apply();
    }
    public static void addFavorite(Context c,String pkg){
        Set<String> f=favorites(c); f.add(pkg);
        prefs(c).edit().putStringSet("favoritos",f).apply();
    }
    /** Tira dos favoritos aplicativos que não estao mais instalados. */
    public static void pruneFavorites(Context c){
        Set<String> f=favorites(c); if(f.isEmpty()) return;
        PackageManager pm=c.getPackageManager(); Set<String> keep=new HashSet<>();
        for(String pkg:f){ try{pm.getPackageInfo(pkg,0);keep.add(pkg);}catch(Exception ignored){} }
        if(keep.size()!=f.size()) prefs(c).edit().putStringSet("favoritos",keep).apply();
    }
    public static boolean isSystemApp(Context c,String pkg){
        try{
            ApplicationInfo ai=c.getPackageManager().getApplicationInfo(pkg,0);
            return (ai.flags&ApplicationInfo.FLAG_SYSTEM)!=0
                && (ai.flags&ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)==0;
        }catch(Exception e){return false;}
    }
    /** Abre as informações do aplicativo nas configurações do Android. */
    public static void appInfo(Activity a,String pkg,String name){
        try{
            Intent i=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:"+pkg));
            a.startActivity(i);
        }catch(Exception e){
            toast(a,"Não foi possível abrir as informações de "+name+".");
        }
    }
    /** Abre a confirmacao do sistema para desinstalar. */
    public static void uninstall(Activity a,String pkg,String name){
        if(a.getPackageName().equals(pkg)){
            toast(a,"O Elo Launcher não pode desinstalar ele mesmo."); return;
        }
        if(isSystemApp(a,pkg)){
            toast(a,name+" é aplicativo do sistema e não pode ser desinstalado. Abrindo as informações dele.");
            appInfo(a,pkg,name);
            return;
        }
        try{
            Intent i=new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+pkg));
            a.startActivity(i);
            toast(a,"Confirme na tela do sistema para desinstalar "+name+".");
        }catch(Exception e){
            toast(a,"Não foi possivel abrir a desinstalação de "+name+".");
        }
    }
    /**
     * Opções do aplicativo ao tocar e segurar, na tela inicial e na gaveta:
     * Abrir, fixar ou remover dos favoritos, Informações do aplicativo,
     * Desinstalar e Cancelar.
     * refresh roda depois de mexer nos favoritos, para a lista atualizar.
     */
    public static void showOptions(final Activity a,final ResolveInfo r,final Runnable refresh){
        final String pkg=r.activityInfo.packageName;
        final String name=label(a,r);
        final boolean fav=isFavorite(a,pkg);
        String[] items={
            "Abrir "+name,
            fav?"Remover "+name+" dos favoritos":"Fixar "+name+" nos favoritos",
            "Informações do aplicativo",
            "Desinstalar "+name,
            "Cancelar"
        };
        new AlertDialog.Builder(a)
            .setTitle("Opções de "+name)
            .setItems(items,(d,which)->{
                if(which==0){
                    try{open(a,r);}catch(Exception e){toast(a,"Não foi possivel abrir "+name+".");}
                }else if(which==1){
                    if(fav){removeFavorite(a,pkg);toast(a,name+" removido dos favoritos.");}
                    else{addFavorite(a,pkg);toast(a,name+" fixado nos favoritos.");}
                    if(refresh!=null) refresh.run();
                }else if(which==2){
                    appInfo(a,pkg,name);
                }else if(which==3){
                    uninstall(a,pkg,name);
                }
            })
            .show();
    }
    private static void toast(Context c,String m){Toast.makeText(c,m,Toast.LENGTH_LONG).show();}
}
