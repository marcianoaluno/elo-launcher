package marciano.launcher;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;
import android.content.pm.*;
import java.util.*;
import java.util.concurrent.*;
import java.text.Collator;
import java.text.CollationKey;
import java.text.Normalizer;
public final class Apps {
    private Apps(){}

    /** Um aplicativo já pronto para mostrar: nome, busca e ordem pré-calculados. */
    public static final class Entry {
        public final ResolveInfo info;
        public final String pkg;
        public final String name;
        public final String search; // nome sem acento, para a busca
        final CollationKey sortKey;
        Entry(ResolveInfo info,String name,CollationKey sortKey){
            this.info=info; this.pkg=info.activityInfo.packageName;
            this.name=name; this.search=normalize(name); this.sortKey=sortKey;
        }
    }
    public interface Callback { void onApps(List<Entry> apps); }

    private static volatile List<Entry> cache=null;
    private static volatile boolean loading=false;
    private static boolean receiverRegistered=false;
    private static final Map<String,String> labelCache=new ConcurrentHashMap<>();
    private static final ExecutorService EXEC=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final List<Callback> waiting=new ArrayList<>();

    public static String normalize(String s){
        String n=Normalizer.normalize(s.trim(),Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}+","").toLowerCase(new Locale("pt","BR"));
    }
    /** Nome do aplicativo, com cache. */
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
    /** Lista em cache, ou null se ainda não carregou. Nunca trava a tela. */
    public static List<Entry> cached(){ return cache; }
    public static void invalidate(){ cache=null; }

    /**
     * Carrega os aplicativos em segundo plano (a consulta ao sistema é
     * pesada e travava o leitor de tela) e entrega na tela quando pronto.
     * Se já tem cache, entrega na hora.
     */
    public static void loadAsync(Context c,final Callback cb){
        List<Entry> hit=cache;
        if(hit!=null){ cb.onApps(hit); return; }
        registerReceiver(c);
        final Context app=c.getApplicationContext();
        synchronized(waiting){
            waiting.add(cb);
            if(loading) return;
            loading=true;
        }
        EXEC.execute(()->{
            List<Entry> result;
            try{ result=buildAll(app); }catch(Exception e){ result=new ArrayList<>(); }
            cache=result;
            final List<Entry> done=result;
            MAIN.post(()->{
                List<Callback> cbs;
                synchronized(waiting){ cbs=new ArrayList<>(waiting); waiting.clear(); loading=false; }
                for(Callback w:cbs) w.onApps(done);
            });
        });
    }
    /** Se um aplicativo for instalado/desinstalado, o cache cai sozinho. */
    private static synchronized void registerReceiver(Context c){
        if(receiverRegistered) return;
        receiverRegistered=true;
        try{
            IntentFilter f=new IntentFilter();
            f.addAction(Intent.ACTION_PACKAGE_ADDED);
            f.addAction(Intent.ACTION_PACKAGE_REMOVED);
            f.addAction(Intent.ACTION_PACKAGE_REPLACED);
            f.addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED);
            f.addDataScheme("package");
            c.getApplicationContext().registerReceiver(new BroadcastReceiver(){
                public void onReceive(Context ctx,Intent i){ invalidate(); }
            },f);
        }catch(Exception ignored){}
    }
    /** Monta a lista completa. Roda em segundo plano, nunca na tela. */
    private static List<Entry> buildAll(Context c){
        PackageManager pm=c.getPackageManager();
        Map<String,ResolveInfo> byPackage=new LinkedHashMap<>();
        Intent i=new Intent(Intent.ACTION_MAIN,null); i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found=pm.queryIntentActivities(i,0);
        if(found!=null) for(ResolveInfo r:found){
            if(r.activityInfo==null||!r.activityInfo.enabled) continue;
            ResolveInfo old=byPackage.get(r.activityInfo.packageName);
            if(old==null) byPackage.put(r.activityInfo.packageName,r);
            else{
                String appName=String.valueOf(r.activityInfo.applicationInfo.loadLabel(pm)).trim();
                if(label(c,r).equalsIgnoreCase(appName)&&!label(c,old).equalsIgnoreCase(appName))
                    byPackage.put(r.activityInfo.packageName,r);
            }
        }
        // Aplicativos instalados sem ícone na gaveta de outros launchers,
        // mas que abrem (tela principal ou de informações).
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
        // Configurações do celular sempre na lista.
        try{
            ResolveInfo settings=pm.resolveActivity(new Intent(Settings.ACTION_SETTINGS),0);
            if(settings!=null&&settings.activityInfo!=null
                    &&!byPackage.containsKey(settings.activityInfo.packageName))
                byPackage.put(settings.activityInfo.packageName,settings);
        }catch(Exception ignored){}
        // Ordem alfabética em português, com a chave de ordem calculada
        // uma vez por aplicativo (antes o comparador recalculava tudo a
        // cada comparação, pesando na abertura).
        final Collator collator=Collator.getInstance(new Locale("pt","BR"));
        collator.setStrength(Collator.PRIMARY);
        List<Entry> out=new ArrayList<>(byPackage.size());
        for(ResolveInfo r:byPackage.values()){
            String name=label(c,r);
            out.add(new Entry(r,name,collator.getCollationKey(name)));
        }
        Collections.sort(out,(a,b)->{
            int cmp=a.sortKey.compareTo(b.sortKey);
            if(cmp!=0) return cmp;
            cmp=a.name.compareToIgnoreCase(b.name);
            if(cmp!=0) return cmp;
            return a.pkg.compareTo(b.pkg);
        });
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
    /** Tira dos favoritos aplicativos que não estão mais instalados. */
    public static void pruneFavorites(Context c,List<Entry> apps){
        Set<String> f=favorites(c); if(f.isEmpty()||apps==null) return;
        Set<String> installed=new HashSet<>();
        for(Entry e:apps) installed.add(e.pkg);
        Set<String> keep=new HashSet<>(f); keep.retainAll(installed);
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
    /** Abre a confirmação do sistema para desinstalar. */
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
            toast(a,"Não foi possível abrir a desinstalação de "+name+".");
        }
    }
    /**
     * Opções do aplicativo ao tocar e segurar, na tela inicial e na gaveta:
     * Abrir, fixar ou remover dos favoritos, Informações do aplicativo,
     * Desinstalar e Cancelar.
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
                    try{open(a,r);}catch(Exception e){toast(a,"Não foi possível abrir "+name+".");}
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
