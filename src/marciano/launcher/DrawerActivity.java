package marciano.launcher;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.*;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import java.util.*;
public class DrawerActivity extends Activity {
    private List<Apps.Entry> all=new ArrayList<>();
    private List<Apps.Entry> shown=new ArrayList<>();
    private Set<String> favs=new HashSet<>();
    private TextView title;
    private EditText search;
    private QuietListView list;
    private AppAdapter adapter;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private Runnable pendingSearch;

    /**
     * Lista virtualizada (só cria as linhas visíveis e reaproveita as que
     * saem da tela), mas sem anunciar "lista" nem posição para o leitor
     * de tela: desliza direto de um aplicativo para o outro, de A a Z.
     * Antes todos os botões eram criados de uma vez numa rolagem só, e
     * com muitos aplicativos o leitor ficava lento/travando ao passar.
     */
    static final class QuietListView extends ListView {
        QuietListView(Context c){ super(c); }
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);
            info.setCollectionInfo(null);
            info.setClassName("android.widget.ScrollView");
        }
        @Override public void onInitializeAccessibilityNodeInfoForItem(
                View view,int position,AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfoForItem(view,position,info);
            info.setCollectionItemInfo(null);
            info.setClassName("android.widget.Button");
        }
    }

    private final class AppAdapter extends BaseAdapter {
        public int getCount(){ return shown.size(); }
        public Object getItem(int pos){ return shown.get(pos); }
        public long getItemId(int pos){ return shown.get(pos).pkg.hashCode(); }
        public boolean hasStableIds(){ return true; }
        public View getView(int pos,View convert,ViewGroup parent){
            TextView t;
            if(convert instanceof TextView){ t=(TextView)convert; }
            else{
                t=new TextView(DrawerActivity.this);
                t.setTextSize(24f);
                t.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
                int p=Ui.dp(DrawerActivity.this,20);
                t.setPadding(p,0,p,0);
                t.setMinHeight(Ui.dp(DrawerActivity.this,72));
                t.setTextColor(Ui.fg(DrawerActivity.this));
                // Sem sombra/animação por linha: desenho leve ao rolar.
                t.setStateListAnimator(null);
            }
            Apps.Entry e=shown.get(pos);
            t.setText(e.name);
            t.setContentDescription(e.name+(favs.contains(e.pkg)?". Favorito":""));
            return t;
        }
    }

    protected void onCreate(Bundle s){
        super.onCreate(s);
        LinearLayout root=Ui.root(this);
        title=Ui.title(this,"Todos os aplicativos",28f);
        root.addView(title);
        search=new EditText(this);
        search.setHint("Buscar aplicativo"); search.setTextSize(22f); search.setTextColor(Ui.fg(this));
        search.setContentDescription("Buscar aplicativo"); search.setMinHeight(Ui.dp(this,64));
        root.addView(search);
        list=new QuietListView(this);
        list.setDivider(null);
        list.setDividerHeight(Ui.dp(this,8));
        list.setCacheColorHint(Color.TRANSPARENT);
        list.setScrollingCacheEnabled(false);
        list.setFastScrollEnabled(false);
        adapter=new AppAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent,view,pos,id)->{
            Apps.Entry e=shown.get(pos);
            try{Apps.open(this,e.info);}catch(Exception ex){toast("Não foi possível abrir "+e.name+".");}
        });
        list.setOnItemLongClickListener((parent,view,pos,id)->{
            Apps.Entry e=shown.get(pos);
            Apps.showOptions(this,e.info,this::refreshFavorites);
            return true;
        });
        root.addView(list,new LinearLayout.LayoutParams(-1,0,1f));
        setContentView(root);
        favs=Apps.favorites(this);
        // Cache entrega na hora; sem cache, carrega em segundo plano sem
        // travar a tela nem o leitor de tela.
        Apps.loadAsync(this,apps->{
            all=apps;
            title.setContentDescription("Todos os aplicativos. "+all.size()+" aplicativos, de A a Z.");
            applyFilter(search.getText().toString());
        });
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence c,int a,int b,int d){}
            public void onTextChanged(CharSequence c,int a,int b,int d){
                // Espera a digitação parar um instante, sem refiltrar a
                // cada tecla.
                if(pendingSearch!=null) handler.removeCallbacks(pendingSearch);
                final String q=c.toString();
                pendingSearch=()->applyFilter(q);
                handler.postDelayed(pendingSearch,150);
            }
            public void afterTextChanged(Editable e){}
        });
    }
    protected void onResume(){
        super.onResume();
        // Só relê os favoritos (barato). A lista de aplicativos vem do
        // cache e só recarrega se algo foi instalado/desinstalado.
        refreshFavorites();
        if(Apps.cached()==null&&!all.isEmpty()){
            Apps.loadAsync(this,apps->{
                all=apps;
                title.setContentDescription("Todos os aplicativos. "+all.size()+" aplicativos, de A a Z.");
                applyFilter(search.getText().toString());
            });
        }
    }
    private void refreshFavorites(){
        favs=Apps.favorites(this);
        if(adapter!=null) adapter.notifyDataSetChanged();
    }
    private void applyFilter(String q){
        String f=Apps.normalize(q);
        if(f.isEmpty()) shown=all;
        else{
            List<Apps.Entry> out=new ArrayList<>();
            for(Apps.Entry e:all) if(e.search.contains(f)) out.add(e);
            shown=out;
        }
        adapter.notifyDataSetChanged();
        if(shown.isEmpty()&&!all.isEmpty())
            title.setContentDescription("Todos os aplicativos. Nenhum aplicativo encontrado.");
        else
            title.setContentDescription("Todos os aplicativos. "+all.size()+" aplicativos, de A a Z.");
    }
    private void toast(String m){Toast.makeText(this,m,Toast.LENGTH_LONG).show();}
}
